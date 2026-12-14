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
		} catch (IOException e) {
		} catch (ClassNotFoundException e) {
			server.log("Objeto desconhecido recebido de #" + deviceId + ": " + e.getMessage());
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		} finally {
			terminar(subscrito);
		}
	}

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
			server.log("Evento ignorado de #" + deviceId + " (registado em " + area + ", evento para "
					+ ((Event) recebido).getArea() + "): " + recebido);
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
		server.log("Confirmação de #" + deviceId + " (" + tipo + ") para evento #" + confirmacao.getEvent().getId()
				+ ": " + confirmacao.getStatus()
				+ (confirmacao.getDetalhe() != null ? " - " + confirmacao.getDetalhe() : ""));
		if (tipo == Type.ACTUATOR) {
			server.reencaminharParaOrigem(confirmacao);
		}
	}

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

	void esquecer(long idEvento) {
		synchronized (pendentes) {
			pendentes.remove(idEvento);
		}
	}

	void enviar(Object objeto) throws IOException {
		synchronized (cadeadoSaida) {
			out.writeObject(objeto);
			out.reset();
			out.flush();
		}
	}

	int getDeviceId() {
		return deviceId;
	}

	Type getTipo() {
		return tipo;
	}

	Areas getArea() {
		return area;
	}

	private void terminar(Topic subscrito) {
		try {
			socket.close();
		} catch (IOException e) {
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
			if (i > 0)
				sb.append(", ");
			sb.append(interesses.get(i).getSimpleName());
		}
		return sb.append("]").toString();
	}
}