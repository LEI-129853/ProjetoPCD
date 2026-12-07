package iscot.sync;

import java.util.LinkedList;

/**
 * Fila FIFO limitada e thread-safe, implementada só com synchronized,
 * wait() e notifyAll() (sem BlockingQueue), como a "mesa com vários
 * elementos" das aulas de Coordenação: coordenação no recurso partilhado,
 * wait() sempre num while e sempre notifyAll().
 *
 * Cada tópico do servidor tem uma fila destas:
 *  - as threads dos clientes publicadores fazem put();
 *  - o distribuidor do tópico faz head() para obter o evento à cabeça
 *    (sem o retirar) e só faz removeHead() depois de o evento ser
 *    considerado consumido.
 */
public class EventQueue<E> {

	private final LinkedList<E> fila = new LinkedList<>();
	private final int capacidade;

	public EventQueue(int capacidade) {
		if (capacidade <= 0) {
			throw new IllegalArgumentException("A capacidade tem de ser positiva.");
		}
		this.capacidade = capacidade;
	}

	/** Acrescenta no fim; se a fila estiver cheia, espera que haja espaço. */
	public synchronized void put(E elemento) throws InterruptedException {
		while (fila.size() >= capacidade) {
			wait();
		}
		fila.addLast(elemento);
		notifyAll(); // acorda quem está à espera de um elemento
	}

	/** Devolve o elemento à cabeça sem o retirar; se estiver vazia, espera. */
	public synchronized E head() throws InterruptedException {
		while (fila.isEmpty()) {
			wait();
		}
		return fila.getFirst();
	}

	/** Retira o elemento à cabeça (chamar só depois de head()). */
	public synchronized E removeHead() {
		E e = fila.removeFirst();
		notifyAll(); // acorda produtores à espera de espaço
		return e;
	}

	public synchronized int size() {
		return fila.size();
	}
}
