package iscot.server;

import iscot.events.Event;
import iscot.sync.ModifiedCountDownLatch;

public class Delivery {

	private final Event evento;
	private final int destinatarios;
	private final ModifiedCountDownLatch latch;
	private int ok = 0;
	private int nok = 0;

	public Delivery(Event evento, int destinatarios) {
		this.evento = evento;
		this.destinatarios = destinatarios;
		this.latch = new ModifiedCountDownLatch(destinatarios);
	}

	public synchronized void confirmar(boolean sucesso) {
		if (sucesso) {
			ok++;
		} else {
			nok++;
		}
		latch.countdown();
	}

	public void aguardar(int tempoMs) throws InterruptedException {
		latch.await(tempoMs);
	}

	public Event getEvento() {
		return evento;
	}

	public int getDestinatarios() {
		return destinatarios;
	}

	public synchronized int getOk() {
		return ok;
	}

	public synchronized int getNok() {
		return nok;
	}

	public int getEmFalta() {
		return latch.getCount();
	}
}
