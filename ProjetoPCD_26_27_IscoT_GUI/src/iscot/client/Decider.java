package iscot.client;

import java.awt.BorderLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;

import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import iscot.client.gui.HistoryPanel;
import iscot.client.net.ServerConnection;
import iscot.enums.Areas;
import iscot.enums.ConfirmationStatus;
import iscot.enums.Type;
import iscot.events.Event;
import iscot.events.HighLevelOrderEvent;
import iscot.events.ReceptionConfirmationMessage;
import iscot.events.SensorEvent;

/**
 * Código comum aos decisores.
 *
 * Liga-se ao servidor como DECIDER e subscreve, na sua área, as leituras de
 * um tipo de sensor. Para cada leitura:
 *   1. aplica a regra (decidir) e, se a decisão mudou, publica a ordem;
 *   2. confirma ao servidor que consumiu a leitura (ReceptionConfirmationMessage).
 * Recebe também, reencaminhadas pelo servidor, as confirmações dos atuadores
 * que executaram as suas ordens, e mostra-as no registo.
 */
public abstract class Decider {

	protected final Areas area;
	private final HistoryPanel registo = new HistoryPanel("Registo do decisor", 12, 30);
	private ServerConnection ligacao;

	/** Última ordem enviada (só acedida pela thread de receção). */
	private String ultimaOrdem = null;

	protected Decider(Areas area) {
		this.area = area;
	}

	/** Nome para o título da janela, p.ex. "Decisor de iluminação". */
	protected abstract String nome();

	/** Descrição da regra, mostrada na janela. */
	protected abstract String regra();

	/** Classe de leituras que este decisor consome. */
	protected abstract Class<? extends SensorEvent> sensorDeInteresse();

	/** Aplica a regra a uma leitura e devolve a ordem a dar (ou null). */
	protected abstract HighLevelOrderEvent decidir(SensorEvent leitura);

	private void receber(Event evento) {
		if (evento instanceof SensorEvent) {
			tratarLeitura((SensorEvent) evento);
		} else if (evento instanceof ReceptionConfirmationMessage) {
			ReceptionConfirmationMessage c = (ReceptionConfirmationMessage) evento;
			registo.adicionar("Atuador #" + c.getDeviceId() + " confirmou ordem #"
					+ c.getEvent().getId() + ": " + c.getStatus()
					+ (c.getDetalhe() != null ? " (" + c.getDetalhe() + ")" : ""));
		}
	}

	private void tratarLeitura(SensorEvent leitura) {
		registo.adicionar("Leitura de #" + leitura.getOrigem() + ": " + leitura.getValor());
		HighLevelOrderEvent ordem = decidir(leitura);
		if (ordem != null && !ordem.toString().equals(ultimaOrdem)) {
			try {
				ligacao.enviar(ordem);
				ultimaOrdem = ordem.toString();
				registo.adicionar("Ordem enviada: " + ordem);
			} catch (IOException e) {
				registo.adicionar("Erro a enviar ordem");
			}
		}
		// regista no servidor o consumo da leitura (countdown do latch)
		try {
			ligacao.enviar(new ReceptionConfirmationMessage(leitura, ligacao.getDeviceId(), area,
					ConfirmationStatus.OK, null));
		} catch (IOException e) {
			registo.adicionar("Erro a confirmar leitura");
		}
	}

	private void ligar(String ip, int porto) throws IOException {
		List<Class<? extends Event>> interesses = Arrays.asList(sensorDeInteresse());
		ligacao = new ServerConnection(ip, porto, Type.DECIDER, area, interesses);
		int id = ligacao.getDeviceId();

		SwingUtilities.invokeLater(() -> {
			JFrame janela = new JFrame(nome() + " em " + area + " (#" + id + ")");
			janela.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
			janela.addWindowListener(new WindowAdapter() {
				@Override
				public void windowClosed(WindowEvent e) {
					ligacao.fechar();
				}
			});
			JLabel descricao = new JLabel("Regra: " + regra());
			descricao.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
			JPanel painel = new JPanel(new BorderLayout());
			painel.add(descricao, BorderLayout.NORTH);
			painel.add(registo, BorderLayout.CENTER);
			janela.setContentPane(painel);
			janela.pack();
			janela.setLocation(SensorClient.posicao(id));
			janela.setVisible(true);
		});

		ligacao.iniciarRececao(this::receber,
				() -> registo.adicionar("Ligação ao servidor perdida"));
	}

	/** Usado no main de cada decisor. */
	static void arrancar(String[] args, Function<Areas, Decider> fabrica) {
		if (args.length != 3) {
			System.err.println("Uso: IP PORTO Area");
			return;
		}
		int porto = Utils.lerPorto(args[1]);
		Areas area = Utils.lerArea(args[2]);
		if (porto < 0 || area == null) return;

		Decider decisor = fabrica.apply(area);
		try {
			decisor.ligar(args[0], porto);
		} catch (IOException e) {
			System.err.println("Não foi possível ligar ao servidor: " + e.getMessage());
		}
	}
}
