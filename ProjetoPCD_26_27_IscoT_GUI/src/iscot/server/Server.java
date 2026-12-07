package iscot.server;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

import iscot.enums.Type;
import iscot.events.Event;
import iscot.events.ReceptionConfirmationMessage;

/**
 * Servidor central do IscoT (message broker).
 *
 * - Aceita ligações num ServerSocket e cria uma thread dedicada
 *   (ClientHandler) para cada cliente.
 * - Mantém um tópico por tipo de publicador:
 *     SENSOR  -> eventos dos sensores, consumidos pelos decisores;
 *     DECIDER -> ordens de alto nível, consumidas pelos atuadores.
 * - Atribui IDs únicos a dispositivos e a eventos.
 *
 * Execução: java iscot.server.Server [PORTO] [--nogui]
 */
public class Server {

	public static final int PORTO_POR_OMISSAO = 8080;
	/** Tempo máximo (ms) que um evento fica à cabeça à espera das confirmações. */
	public static final int TEMPO_ESPERA_MS = 5000;
	/** Capacidade de cada fila de tópico. */
	public static final int CAPACIDADE_FILA = 100;

	private final int porto;
	private final ServerLog log;
	private final Map<Type, Topic> topicos = new EnumMap<>(Type.class);
	private final Map<Integer, ClientHandler> clientes = new HashMap<>();

	private int proximoIdDispositivo = 1;
	private long proximoIdEvento = 1;

	public Server(int porto, boolean comJanela) {
		this.porto = porto;
		this.log = new ServerLog(porto, comJanela);
		// Os tópicos são criados aqui e nunca mais mudam: o mapa só é lido depois.
		topicos.put(Type.SENSOR, new Topic(Type.SENSOR, this));
		topicos.put(Type.DECIDER, new Topic(Type.DECIDER, this));
	}

	public void iniciar() throws IOException {
		for (Topic t : topicos.values()) {
			t.iniciarDistribuidor();
		}
		try (ServerSocket serverSocket = new ServerSocket(porto)) {
			log("Servidor à escuta no porto " + porto);
			while (true) {
				Socket socket = serverSocket.accept();
				new ClientHandler(socket, this).start();
			}
		}
	}

	// ---------------- identificadores únicos ----------------

	synchronized int novoIdDispositivo() {
		return proximoIdDispositivo++;
	}

	synchronized long novoIdEvento() {
		return proximoIdEvento++;
	}

	// ---------------- gestão de clientes ----------------

	void adicionarCliente(ClientHandler c) {
		int total;
		synchronized (clientes) {
			clientes.put(c.getDeviceId(), c);
			total = clientes.size();
		}
		log.atualizarEstado("Clientes ligados: " + total);
	}

	void removerCliente(ClientHandler c) {
		int total;
		synchronized (clientes) {
			clientes.remove(c.getDeviceId());
			total = clientes.size();
		}
		log.atualizarEstado("Clientes ligados: " + total);
	}

	ClientHandler procurarCliente(int deviceId) {
		synchronized (clientes) {
			return clientes.get(deviceId);
		}
	}


	// ---------------- tópicos ----------------

	/** Tópico onde são publicados os eventos de um tipo de cliente (ou null). */
	Topic topicoDoPublicador(Type tipo) {
		return topicos.get(tipo);
	}

	/** Tópico que um consumidor deve subscrever (ou null se não consome). */
	Topic topicoDoConsumidor(Type tipo) {
		switch (tipo) {
		case DECIDER:
			return topicos.get(Type.SENSOR);
		case ACTUATOR:
			return topicos.get(Type.DECIDER);
		default:
			return null;
		}
	}

	/** Publica um evento recebido de um cliente no tópico correspondente. */
	void publicar(Event evento, Type tipoPublicador, int origem) throws InterruptedException {
		Topic topico = topicoDoPublicador(tipoPublicador);
		evento.setId(novoIdEvento());
		evento.setOrigem(origem);
		log("Publicado em " + tipoPublicador + ": " + evento + " #" + evento.getId()
				+ " (de #" + origem + ")");
		topico.publicar(evento);
	}

	/**
	 * Reencaminha a confirmação de um atuador para o decisor que publicou a
	 * ordem, para que este saiba que o atuador a cumpriu.
	 */
	void reencaminharParaOrigem(ReceptionConfirmationMessage confirmacao) {
		int origem = confirmacao.getEvent().getOrigem();
		ClientHandler decisor = procurarCliente(origem);
		if (decisor != null) {
			try {
				decisor.enviar(confirmacao);
			} catch (IOException e) {
				log("Não foi possível reencaminhar a confirmação para #" + origem);
			}
		}
	}

	void log(String mensagem) {
		log.log(mensagem);
	}

	public static void main(String[] args) {
		int porto = PORTO_POR_OMISSAO;
		boolean comJanela = true;
		for (String a : args) {
			if (a.equalsIgnoreCase("--nogui")) {
				comJanela = false;
			} else {
				try {
					porto = Integer.parseInt(a);
				} catch (NumberFormatException e) {
					System.err.println("Uso: java iscot.server.Server [PORTO] [--nogui]");
					return;
				}
			}
		}
		try {
			new Server(porto, comJanela).iniciar();
		} catch (IOException e) {
			System.err.println("Erro no servidor: " + e.getMessage());
		}
	}
}
