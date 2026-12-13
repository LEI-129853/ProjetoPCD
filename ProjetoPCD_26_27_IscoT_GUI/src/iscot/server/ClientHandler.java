package iscot.server;

import java.io.EOFException;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import iscot.enums.Areas;
import iscot.enums.ConfirmationStatus;
import iscot.enums.Type;
import iscot.events.Event;
import iscot.events.HighLevelOrderEvent;
import iscot.events.ReceptionConfirmationMessage;
import iscot.events.RegistrationEvent;
import iscot.events.SensorEvent;

/**
 * Thread dedicada a um cliente (enunciado, secção 1.1).
 *
 * Trata o registo inicial e depois fica num ciclo a ler eventos do cliente:
 *  - SensorEvent (de um sensor)        -> publica no tópico SENSOR;
 *  - HighLevelOrderEvent (de um decisor) -> publica no tópico DECIDER;
 *  - ReceptionConfirmationMessage      -> regista o consumo (countdown do latch).
 *
 * O envio de eventos para o cliente é feito pelo distribuidor do tópico através
 * de enviar(), protegido por um cadeado próprio do canal de saída para que
 * dois envios nunca se misturem no mesmo ObjectOutputStream.
 */
public class ClientHandler extends Thread {

	private final Socket socket;
	private final Server server;
	private final Object cadeadoSaida = new Object();

	private ObjectOutputStream out;
	private ObjectInputStream in;

	private int deviceId = -1;
	private Type tipo;
	private Areas area;
	private List<Class<? extends Event>> interesses = new ArrayList<>();

	/** Eventos entregues a este cliente que ainda não foram confirmados. */
	private final Map<Long, Delivery> pendentes = new HashMap<>();

	public ClientHandler(Socket socket, Server server) {
		this.socket = socket;
		this.server = server;
		setName("ClientHandler-" + socket.getRemoteSocketAddress());
	}

	@Override
	public void run() {
		Topic subscrito = null;
		try {
			// Canais criados por ordem inversa à do cliente (aula de Programação em
			// Rede): o servidor cria primeiro o de saída e faz flush, porque o
			// construtor do ObjectInputStream do cliente bloqueia até ler o cabeçalho.
			out = new ObjectOutputStream(socket.getOutputStream());
			out.flush();
			in = new ObjectInputStream(socket.getInputStream());

			if (!registar()) {
				return;
			}
			subscrito = server.topicoDoConsumidor(tipo);
			if (subscrito != null) {
				subscrito.subscrever(this);
			}

			while (!isInterrupted()) {
				Object recebido = in.readObject();
				tratar(recebido);
			}
		} catch (EOFException e) {
			// o cliente fechou a ligação
		} catch (IOException e) {
			// ligação perdida
		} catch (ClassNotFoundException e) {
			server.log("Objeto desconhecido recebido de #" + deviceId + ": " + e.getMessage());
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		} finally {
			terminar(subscrito);
		}
	}

	/** Lê o RegistrationEvent, valida o tipo e responde com o ID (ou recusa). */
	private boolean registar() throws IOException, ClassNotFoundException {
		Object primeiro = in.readObject();
		if (!(primeiro instanceof RegistrationEvent)) {
			server.log("Ligação recusada: o primeiro evento não foi um registo.");
			return false;
		}
		RegistrationEvent registo = (RegistrationEvent) primeiro;
		Type t = registo.getType();
		boolean tipoValido = t == Type.SENSOR || t == Type.DECIDER || t == Type.ACTUATOR;
		if (!tipoValido || registo.getArea() == null) {
			registo.setDeviceId(-1);
			enviar(registo);
			server.log("Registo RECUSADO (tipo " + t + ", área " + registo.getArea() + ")");
			return false;
		}
		tipo = t;
		area = registo.getArea();
		interesses = registo.getInteresses();
		deviceId = server.novoIdDispositivo();
		registo.setDeviceId(deviceId);
		enviar(registo);
		server.adicionarCliente(this);
		setName("ClientHandler-" + tipo + "#" + deviceId);
		server.log("Registado #" + deviceId + " " + tipo + " em " + area + nomesInteresses());
		return true;
	}

	private void tratar(Object recebido) throws InterruptedException {
		if (recebido instanceof ReceptionConfirmationMessage) {
			tratarConfirmacao((ReceptionConfirmationMessage) recebido);
		} else if (recebido instanceof Event && ((Event) recebido).getArea() != area) {
			// um cliente só publica eventos da área com que se registou
			server.log("Evento ignorado de #" + deviceId + " (registado em " + area
					+ ", evento para " + ((Event) recebido).getArea() + "): " + recebido);
		} else if (tipo == Type.SENSOR && recebido instanceof SensorEvent) {
			server.publicar((Event) recebido, Type.SENSOR, deviceId);
		} else if (tipo == Type.DECIDER && recebido instanceof HighLevelOrderEvent) {
			server.publicar((Event) recebido, Type.DECIDER, deviceId);
		} else {
			server.log("Evento ignorado de #" + deviceId + " (" + tipo + "): " + recebido);
		}
	}

	private void tratarConfirmacao(ReceptionConfirmationMessage confirmacao) {
		Delivery entrega;
		synchronized (pendentes) {
			entrega = pendentes.remove(confirmacao.getEvent().getId());
		}
		if (entrega == null) {
			server.log("Confirmação tardia/ignorada de #" + deviceId + ": " + confirmacao);
			return;
		}
		entrega.confirmar(confirmacao.getStatus() == ConfirmationStatus.OK);
		server.log("Confirmação de #" + deviceId + " (" + tipo + ") para evento #"
				+ confirmacao.getEvent().getId() + ": " + confirmacao.getStatus()
				+ (confirmacao.getDetalhe() != null ? " - " + confirmacao.getDetalhe() : ""));
		if (tipo == Type.ACTUATOR) {
			server.reencaminharParaOrigem(confirmacao);
		}
	}

	// ---------------- usado pelo distribuidor do tópico ----------------

	/** Este cliente quer receber o evento? (mesma área e classe de interesse) */
	boolean interessadoEm(Event evento) {
		if (evento.getArea() != area) {
			return false;
		}
		if (interesses.isEmpty()) {
			return true;
		}
		for (Class<? extends Event> c : interesses) {
			if (c.isInstance(evento)) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Regista o evento como pendente e envia-o ao cliente. Se o envio falhar,
	 * conta como não consumido (para o latch não ficar à espera em vão).
	 */
	void entregar(Event evento, Delivery entrega) {
		synchronized (pendentes) {
			pendentes.put(evento.getId(), entrega);
		}
		try {
			enviar(evento);
		} catch (IOException e) {
			Delivery d;
			synchronized (pendentes) {
				d = pendentes.remove(evento.getId());
			}
			if (d != null) {
				d.confirmar(false);
			}
		}
	}

	/** Esquece um evento pendente (já considerado consumido ou expirado). */
	void esquecer(long idEvento) {
		synchronized (pendentes) {
			pendentes.remove(idEvento);
		}
	}

	/** Envia um objeto ao cliente; seguro para ser chamado por várias threads. */
	void enviar(Object objeto) throws IOException {
		synchronized (cadeadoSaida) {
			out.writeObject(objeto);
			out.reset(); // evita que o stream reutilize referências antigas em cache
			out.flush();
		}
	}

	int getDeviceId() { return deviceId; }
	Type getTipo() { return tipo; }
	Areas getArea() { return area; }

	/** Fecha a ligação e garante que nenhum latch fica à espera deste cliente. */
	private void terminar(Topic subscrito) {
		try {
			socket.close();
		} catch (IOException e) {
			// já fechado
		}
		if (subscrito != null) {
			subscrito.cancelarSubscricao(this);
		}
		List<Delivery> porConfirmar;
		synchronized (pendentes) {
			porConfirmar = new ArrayList<>(pendentes.values());
			pendentes.clear();
		}
		for (Delivery d : porConfirmar) {
			d.confirmar(false);
		}
		if (deviceId > 0) {
			server.removerCliente(this);
			server.log("Desligado #" + deviceId + " " + tipo + " em " + area);
		}
	}

	private String nomesInteresses() {
		if (interesses.isEmpty()) {
			return "";
		}
		StringBuilder sb = new StringBuilder(" interesses=[");
		for (int i = 0; i < interesses.size(); i++) {
			if (i > 0) sb.append(", ");
			sb.append(interesses.get(i).getSimpleName());
		}
		return sb.append("]").toString();
	}
}
