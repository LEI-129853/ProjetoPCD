package iscot.client;

import java.awt.BorderLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;

import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import iscot.client.gui.SensorControl;
import iscot.client.net.ServerConnection;
import iscot.enums.Areas;
import iscot.enums.Type;
import iscot.events.SensorEvent;

/**
 * Código comum aos quatro sensores: liga-se ao servidor como SENSOR,
 * mostra o slider e publica um SensorEvent sempre que o valor muda
 * (e uma vez no arranque, com o valor inicial).
 */
public class SensorClient {

	/** Cria o evento concreto (LightSensorEvent, ...) a partir da área e do valor. */
	public interface FabricaEvento {
		SensorEvent criar(Areas area, double valor);
	}

	public static void executar(String[] args, String titulo, String icone, String nome,
			String unidade, double minimo, double maximo, double passo, double inicial,
			FabricaEvento fabrica) {
		if (args.length != 3) {
			System.err.println("Uso: IP PORTO Area");
			return;
		}
		int porto = Utils.lerPorto(args[1]);
		Areas area = Utils.lerArea(args[2]);
		if (porto < 0 || area == null) return;

		ServerConnection ligacao;
		try {
			ligacao = new ServerConnection(args[0], porto, Type.SENSOR, area, null);
		} catch (IOException e) {
			System.err.println("Não foi possível ligar ao servidor: " + e.getMessage());
			return;
		}
		int id = ligacao.getDeviceId();
		System.out.println(titulo + " registado com o ID #" + id);
		ligacao.iniciarRececao(evento -> { }, () -> System.err.println("Ligação ao servidor perdida."));

		SwingUtilities.invokeLater(() -> {
			JFrame janela = new JFrame(titulo + " em " + area + " (#" + id + ")");
			janela.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
			janela.addWindowListener(new WindowAdapter() {
				@Override
				public void windowClosed(WindowEvent e) {
					ligacao.fechar();
				}
			});

			JPanel painel = new JPanel(new BorderLayout());
			SensorControl controlo = new SensorControl(icone, nome + " - " + area, unidade,
					minimo, maximo, passo, inicial,
					valor -> publicar(ligacao, fabrica.criar(area, valor)));
			painel.add(controlo, BorderLayout.CENTER);

			janela.setContentPane(painel);
			janela.pack();
			janela.setLocation(posicao(id));
			janela.setVisible(true);

			// leitura inicial, para os decisores conhecerem logo o estado
			publicar(ligacao, fabrica.criar(area, controlo.getValor()));
		});
	}

	private static void publicar(ServerConnection ligacao, SensorEvent evento) {
		try {
			ligacao.enviar(evento);
			System.out.println("Publicado: " + evento);
		} catch (IOException e) {
			System.err.println("Erro a publicar " + evento + ": " + e.getMessage());
		}
	}

	/** Espalha as janelas pelo ecrã conforme o ID do dispositivo. */
	static java.awt.Point posicao(int id) {
		int i = (id - 1) % 12;
		return new java.awt.Point(10 + (i % 4) * 430, 10 + (i / 4) * 330);
	}
}
