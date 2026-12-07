package iscot.server;

import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

/**
 * Registo do servidor: escreve sempre na consola e, se houver ambiente
 * gráfico, também numa janela simples de monitorização (opcional no
 * enunciado/slides). Pode ser chamado de qualquer thread.
 */
public class ServerLog {

	private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm:ss");

	private JTextArea texto;
	private JLabel estado;

	public ServerLog(int porto, boolean comJanela) {
		if (comJanela && !GraphicsEnvironment.isHeadless()) {
			SwingUtilities.invokeLater(() -> criarJanela(porto));
		}
	}

	private void criarJanela(int porto) {
		JFrame janela = new JFrame("Servidor IscoT - porto " + porto);
		janela.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		texto = new JTextArea(25, 90);
		texto.setEditable(false);
		texto.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
		estado = new JLabel("Clientes ligados: 0");
		estado.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
		janela.add(estado, BorderLayout.NORTH);
		janela.add(new JScrollPane(texto), BorderLayout.CENTER);
		janela.pack();
		janela.setLocation(200, 700);
		janela.setVisible(true);
	}

	public void log(String mensagem) {
		String linha = LocalTime.now().format(HORA) + "  " + mensagem;
		System.out.println(linha);
		SwingUtilities.invokeLater(() -> {
			if (texto != null) {
				texto.append(linha + "\n");
				texto.setCaretPosition(texto.getDocument().getLength());
			}
		});
	}

	public void atualizarEstado(String resumo) {
		SwingUtilities.invokeLater(() -> {
			if (estado != null) {
				estado.setText(resumo);
			}
		});
	}
}
