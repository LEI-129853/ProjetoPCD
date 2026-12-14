package iscot.sync;

public class ModifiedCountDownLatch {

	private int count;

	public ModifiedCountDownLatch(int count) {
		if (count < 0) {
			throw new IllegalArgumentException("O contador não pode ser negativo.");
		}
		this.count = count;
	}

	public synchronized void countdown() {
		if (count > 0) {
			count--;
			if (count == 0) {
				notifyAll();
			}
		}
	}

	public synchronized void await(int waitPeriod) throws InterruptedException {
		long limite = System.currentTimeMillis() + waitPeriod;
		while (count > 0) {
			long restante = limite - System.currentTimeMillis();
			if (restante <= 0) {
				return;
			}
			wait(restante);
		}
	}

	public synchronized int getCount() {
		return count;
	}
}
