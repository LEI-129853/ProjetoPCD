package iscot.client;

import java.util.Arrays;
import java.util.List;

import javax.swing.JComponent;

import iscot.client.gui.VentilatorIcon;
import iscot.enums.Areas;
import iscot.events.AreaVentilationOrderEvent;
import iscot.events.Event;
import iscot.events.HighLevelOrderEvent;

/**
 * Atuador de ventilação: executa AreaVentilationOrderEvent da sua área.
 * Execução: java iscot.client.Ventilator IP PORTO Area
 */
public class Ventilator extends Actuator {

	private final VentilatorIcon ventilador = new VentilatorIcon();

	public Ventilator(Areas area) {
		super(area);
	}

	@Override
	protected String nome() { return "Ventilador"; }

	@Override
	protected JComponent componente() { return ventilador; }

	@Override
	protected List<Class<? extends Event>> ordensDeInteresse() {
		return Arrays.asList(AreaVentilationOrderEvent.class);
	}

	@Override
	protected String executar(HighLevelOrderEvent ordem) {
		if (!(ordem instanceof AreaVentilationOrderEvent)) {
			return "ordem não suportada pelo ventilador";
		}
		AreaVentilationOrderEvent o = (AreaVentilationOrderEvent) ordem;
		ventilador.setLigado(o.isLigar());
		historico.adicionar(o.isLigar() ? "Ventilação ligada" : "Ventilação desligada");
		return null;
	}

	public static void main(String[] args) {
		arrancar(args, Ventilator::new);
	}
}
