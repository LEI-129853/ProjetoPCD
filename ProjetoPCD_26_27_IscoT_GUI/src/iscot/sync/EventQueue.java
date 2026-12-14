package iscot.sync;

import java.util.LinkedList;

public class EventQueue<E> {

	private final LinkedList<E> fila = new LinkedList<>();
	private final int capacidade;

	public EventQueue(int capacidade) {
		if (capacidade <= 0) {
			throw new IllegalArgumentException("A capacidade tem de ser positiva.");
		}
		this.capacidade = capacidade;
	}

	public synchronized void put(E elemento) throws InterruptedException {
		while (fila.size() >= capacidade) {
			wait();
		}
		fila.addLast(elemento);
		notifyAll();
	}

	public synchronized E head() throws InterruptedException {
		while (fila.isEmpty()) {
			wait();
		}
		return fila.getFirst();
	}

	public synchronized E removeHead() {
		E e = fila.removeFirst();
		notifyAll();
		return e;
	}

	public synchronized int size() {
		return fila.size();
	}
}
