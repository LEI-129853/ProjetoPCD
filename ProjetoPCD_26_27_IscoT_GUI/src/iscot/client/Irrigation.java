package iscot.client;

import java.util.Arrays;
import java.util.List;

import javax.swing.JComponent;

import iscot.client.gui.IrrigationIcon;
import iscot.enums.Areas;
import iscot.events.AreaIrrigationOrderEvent;
import iscot.events.Event;
import iscot.events.HighLevelOrderEvent;

/**
 * Atuador de rega: executa AreaIrrigationOrderEvent da sua área (normalmente Garden).
 * Execução: java iscot.client.Irrigation IP PORTO Area
 */
public class Irrigation extends Actuator {

	private final IrrigationIcon rega = new IrrigationIcon();

	public Irrigation(Areas area) {
		super(area);
	}

	@Override
	protected String nome() { return "Rega"; }

	@Override
	protected JComponent componente() { return rega; }

	@Override
	protected List<Class<? extends Event>> ordensDeInteresse() {
		return Arrays.asList(AreaIrrigationOrderEvent.class);
	}

	@Override
	protected String executar(HighLevelOrderEvent ordem) {
		if (!(ordem instanceof AreaIrrigationOrderEvent)) {
			return "ordem não suportada pela rega";
		}
		AreaIrrigationOrderEvent o = (AreaIrrigationOrderEvent) ordem;
		rega.setAtiva(o.isLigar());
		historico.adicionar(o.isLigar() ? "Rega ligada" : "Rega desligada");
		return null;
	}

	public static void main(String[] args) {
		arrancar(args, Irrigation::new);
	}
}
