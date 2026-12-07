package iscot.server;

import java.util.ArrayList;
import java.util.List;

import iscot.enums.Type;
import iscot.events.Event;
import iscot.sync.EventQueue;

/**
 * Tópico do message broker: uma fila FIFO de eventos e a lista de clientes
 * subscritos. Tem uma thread distribuidora que trata um evento de cada vez:
 *
 *  1. espera que haja um evento à cabeça da fila (se vazia, fica em wait);
 *  2. entrega-o a todos os subscritores interessados (mesma área e classe);
 *  3. espera com o ModifiedCountDownLatch que todos confirmem o consumo,
 *     ou até passar Server.TEMPO_ESPERA_MS;
 *  4. só então retira o evento da fila e passa ao seguinte.
 */
public class Topic {

	private final Type tipo;
	private final Server server;
	private final EventQueue<Event> fila = new EventQueue<>(Server.CAPACIDADE_FILA);
	private final List<ClientHandler> subscritores = new ArrayList<>();

	public Topic(Type tipo, Server server) {
		this.tipo = tipo;
		this.server = server;
	}

	public void publicar(Event evento) throws InterruptedException {
		fila.put(evento);
	}

	public synchronized void subscrever(ClientHandler cliente) {
		subscritores.add(cliente);
	}

	public synchronized void cancelarSubscricao(ClientHandler cliente) {
		subscritores.remove(cliente);
	}

	/** Cópia da lista de subscritores interessados, para usar fora do cadeado. */
	private synchronized List<ClientHandler> interessadosEm(Event evento) {
		List<ClientHandler> lista = new ArrayList<>();
		for (ClientHandler c : subscritores) {
			if (c.interessadoEm(evento)) {
				lista.add(c);
			}
		}
		return lista;
	}

	public void iniciarDistribuidor() {
		Thread distribuidor = new Thread(this::distribuir, "Distribuidor-" + tipo);
		distribuidor.setDaemon(true);
		distribuidor.start();
	}

	private void distribuir() {
		try {
			while (true) {
				Event evento = fila.head(); // bloqueia enquanto a fila estiver vazia
				List<ClientHandler> destinos = interessadosEm(evento);

				if (destinos.isEmpty()) {
					server.log("[" + tipo + "] evento #" + evento.getId()
							+ " sem subscritores em " + evento.getArea() + " - descartado");
					fila.removeHead();
					continue;
				}

				Delivery entrega = new Delivery(evento, destinos.size());
				for (ClientHandler c : destinos) {
					c.entregar(evento, entrega);
				}
				server.log("[" + tipo + "] evento #" + evento.getId() + " entregue a "
						+ destinos.size() + " cliente(s); à espera das confirmações...");

				entrega.aguardar(Server.TEMPO_ESPERA_MS);

				if (entrega.getEmFalta() == 0 && entrega.getNok() == 0) {
					server.log("[" + tipo + "] evento #" + evento.getId() + " consumido por todos ("
							+ entrega.getOk() + " OK) - pleno sucesso");
				} else {
					server.log("[" + tipo + "] evento #" + evento.getId() + ": "
							+ entrega.getOk() + " OK, " + entrega.getNok() + " NOK, "
							+ entrega.getEmFalta() + " sem resposta (tempo esgotado: "
							+ (entrega.getEmFalta() > 0) + ")");
				}
				for (ClientHandler c : destinos) {
					c.esquecer(evento.getId());
				}
				fila.removeHead(); // próximo evento do tópico
			}
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
	}
}
