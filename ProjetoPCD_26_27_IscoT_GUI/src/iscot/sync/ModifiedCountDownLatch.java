package iscot.sync;

/**
 * CountDownLatch implementado pelo grupo (o enunciado proíbe usar o da
 * biblioteca java.util.concurrent). Segue a implementação de uso único da
 * aula de Coordenação II, acrescentando o tempo máximo de espera.
 *
 * O servidor cria um latch por cada evento que está à cabeça de um tópico,
 * com contador igual ao número de subscritores a quem o evento foi entregue.
 * Cada confirmação de consumo faz countdown(). O distribuidor do tópico fica
 * em await(waitPeriod) até todos confirmarem OU até passar o tempo máximo.
 */
public class ModifiedCountDownLatch {

	private int count;

	public ModifiedCountDownLatch(int count) {
		if (count < 0) {
			throw new IllegalArgumentException("O contador não pode ser negativo.");
		}
		this.count = count;
	}

	/** Decrementa o contador; ao chegar a zero acorda quem estiver em await. */
	public synchronized void countdown() {
		if (count > 0) {
			count--;
			if (count == 0) {
				notifyAll();
			}
		}
	}

	/**
	 * Espera até o contador chegar a zero ou até passarem waitPeriod
	 * milissegundos, o que acontecer primeiro.
	 *
	 * O wait() está dentro de um while porque a thread pode acordar sem o
	 * contador ter chegado a zero (spurious wakeup); por isso o tempo que falta
	 * é recalculado em cada volta.
	 */
	public synchronized void await(int waitPeriod) throws InterruptedException {
		long limite = System.currentTimeMillis() + waitPeriod;
		while (count > 0) {
			long restante = limite - System.currentTimeMillis();
			if (restante <= 0) {
				return; // tempo esgotado
			}
			wait(restante);
		}
	}

	/** Quantas confirmações ainda faltam (0 = todas recebidas). */
	public synchronized int getCount() {
		return count;
	}
}
