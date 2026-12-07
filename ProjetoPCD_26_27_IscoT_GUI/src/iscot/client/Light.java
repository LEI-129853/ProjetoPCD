package iscot.client;

import java.util.Arrays;
import java.util.List;

import javax.swing.JComponent;

import iscot.client.gui.LightIcon;
import iscot.enums.Areas;
import iscot.events.AreaLightingOrderEvent;
import iscot.events.Event;
import iscot.events.HighLevelOrderEvent;

/**
 * Atuador de iluminação: executa AreaLightingOrderEvent da sua área.
 * Execução: java iscot.client.Light IP PORTO Area
 */
public class Light extends Actuator {

	private final LightIcon luz = new LightIcon();

	public Light(Areas area) {
		super(area);
	}

	@Override
	protected String nome() { return "Luz"; }

	@Override
	protected JComponent componente() { return luz; }

	@Override
	protected List<Class<? extends Event>> ordensDeInteresse() {
		return Arrays.asList(AreaLightingOrderEvent.class);
	}

	@Override
	protected String executar(HighLevelOrderEvent ordem) {
		if (!(ordem instanceof AreaLightingOrderEvent)) {
			return "ordem não suportada pela luz";
		}
		AreaLightingOrderEvent o = (AreaLightingOrderEvent) ordem;
		luz.setLigada(o.isLigar());
		historico.adicionar(o.isLigar() ? "Lâmpada ligada" : "Lâmpada desligada");
		return null;
	}

	public static void main(String[] args) {
		arrancar(args, Light::new);
	}
}
