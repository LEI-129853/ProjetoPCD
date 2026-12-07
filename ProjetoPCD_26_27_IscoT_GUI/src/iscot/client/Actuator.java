package iscot.client;

import java.awt.BorderLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.util.List;
import java.util.function.Function;

import javax.swing.JComponent;
import javax.swing.JFrame;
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

/**
 * Código comum aos atuadores (Light, Ventilator, Irrigation, AirConditioner).
 *
 * Liga-se ao servidor como ACTUATOR, subscrevendo as ordens da sua área.
 * Cada ordem recebida é aplicada com aplicarOrdem() e, no fim, o atuador
 * envia uma ReceptionConfirmationMessage (OK se executou, NOK se não).
 * Cada ação fica no histórico com a hora.
 */
public abstract class Actuator {

	protected final Areas area;
	protected final HistoryPanel historico = new HistoryPanel();
	private ServerConnection ligacao;

	protected Actuator(Areas area) {
		this.area = area;
	}

	/** Nome do dispositivo para o título da janela, p.ex. "Luz". */
	protected abstract String nome();

	/** Componente gráfico que mostra o estado do dispositivo. */
	protected abstract JComponent componente();

	/** Classes de ordens que este atuador sabe executar. */
	protected abstract List<Class<? extends Event>> ordensDeInteresse();

	/**
	 * Executa uma ordem da área deste atuador.
	 * @return null se foi executada (OK) ou o motivo pelo qual não foi (NOK)
	 */
	protected abstract String executar(HighLevelOrderEvent ordem);

	/** Filtra pela área e executa. Devolve null (OK) ou o motivo (NOK). */
	public String aplicarOrdem(HighLevelOrderEvent ordem) {
		if (ordem.getArea() != area) {
			return "ordem para outra área (" + ordem.getArea() + ")";
		}
		return executar(ordem);
	}

	/** Chamado pela thread de receção para cada evento vindo do servidor. */
	private void receber(Event evento) {
		if (!(evento instanceof HighLevelOrderEvent)) {
			return;
		}
		HighLevelOrderEvent ordem = (HighLevelOrderEvent) evento;
		String motivo = aplicarOrdem(ordem);
		ConfirmationStatus estado = (motivo == null) ? ConfirmationStatus.OK : ConfirmationStatus.NOK;
		try {
			ligacao.enviar(new ReceptionConfirmationMessage(ordem, ligacao.getDeviceId(), area,
					estado, motivo));
		} catch (IOException e) {
			historico.adicionar("Erro a confirmar ordem");
		}
	}

	private void ligar(String ip, int porto) throws IOException {
		ligacao = new ServerConnection(ip, porto, Type.ACTUATOR, area, ordensDeInteresse());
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
			JPanel painel = new JPanel(new BorderLayout());
			painel.add(componente(), BorderLayout.CENTER);
			painel.add(historico, BorderLayout.SOUTH);
			janela.setContentPane(painel);
			janela.pack();
			janela.setLocation(SensorClient.posicao(id));
			janela.setVisible(true);
		});

		ligacao.iniciarRececao(this::receber,
				() -> historico.adicionar("Ligação ao servidor perdida"));
	}

	/** Usado no main de cada atuador: valida os argumentos, cria-o e liga-o. */
	static void arrancar(String[] args, Function<Areas, Actuator> fabrica) {
		if (args.length != 3) {
			System.err.println("Uso: IP PORTO Area");
			return;
		}
		int porto = Utils.lerPorto(args[1]);
		Areas area = Utils.lerArea(args[2]);
		if (porto < 0 || area == null) return;

		Actuator atuador = fabrica.apply(area);
		try {
			atuador.ligar(args[0], porto);
		} catch (IOException e) {
			System.err.println("Não foi possível ligar ao servidor: " + e.getMessage());
		}
	}
}
