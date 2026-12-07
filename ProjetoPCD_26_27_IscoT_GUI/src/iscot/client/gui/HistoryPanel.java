package iscot.client.gui;

import java.awt.BorderLayout;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import javax.swing.*;

/**
 * Lista de ações com hora, no formato "Lâmpada desligada - HH:MM:SS".
 * adicionar() pode ser chamado de qualquer thread (usa invokeLater).
 */
public class HistoryPanel extends JPanel {

	private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm:ss");
	private final JTextArea area;

	public HistoryPanel() {
		this("Histórico", 6, 25);
	}

	public HistoryPanel(String titulo, int linhas, int colunas) {
		super(new BorderLayout());
		area = new JTextArea(linhas, colunas);
		area.setEditable(false);
		setBorder(BorderFactory.createTitledBorder(titulo));
		add(new JScrollPane(area), BorderLayout.CENTER);
	}

	public void adicionar(String acao) {
		String linha = acao + " - " + LocalTime.now().format(HORA) + "\n";
		SwingUtilities.invokeLater(() -> {
			area.append(linha);
			area.setCaretPosition(area.getDocument().getLength());
		});
	}
}
