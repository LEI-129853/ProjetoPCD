package iscot.client;

import java.util.Arrays;
import java.util.List;

import javax.swing.JComponent;

import iscot.client.gui.ACIcon;
import iscot.enums.AirConditioningMode;
import iscot.enums.Areas;
import iscot.events.AreaTemperatureOrderEvent;
import iscot.events.AreaVentilationOrderEvent;
import iscot.events.Event;
import iscot.events.HighLevelOrderEvent;

/**
 * Ar condicionado. Executa:
 *  - AreaTemperatureOrderEvent: muda para o modo pedido (Frio, Aquecimento, Desligado...);
 *  - AreaVentilationOrderEvent: passa a modo Ventilação, mas APENAS se não estiver
 *    a aquecer ou a arrefecer (enunciado, 1.2). Se estiver, responde NOK.
 * Execução: java iscot.client.AirConditioner IP PORTO Area
 */
public class AirConditioner extends Actuator {

	private final ACIcon ac = new ACIcon();

	public AirConditioner(Areas area) {
		super(area);
	}

	@Override
	protected String nome() { return "Ar condicionado"; }

	@Override
	protected JComponent componente() { return ac; }

	@Override
	protected List<Class<? extends Event>> ordensDeInteresse() {
		return Arrays.asList(AreaTemperatureOrderEvent.class, AreaVentilationOrderEvent.class);
	}

	@Override
	protected String executar(HighLevelOrderEvent ordem) {
		if (ordem instanceof AreaTemperatureOrderEvent) {
			AirConditioningMode modo = ((AreaTemperatureOrderEvent) ordem).getModo();
			mudarModo(modo);
			return null;
		}
		if (ordem instanceof AreaVentilationOrderEvent) {
			boolean ligar = ((AreaVentilationOrderEvent) ordem).isLigar();
			AirConditioningMode atual = ac.getModo();
			if (ligar) {
				if (atual == AirConditioningMode.Frio || atual == AirConditioningMode.Aquecimento) {
					historico.adicionar("Ventilação recusada (AC em " + atual + ")");
					return "AC em modo " + atual + ", ventilação não aplicada";
				}
				mudarModo(AirConditioningMode.Ventilação);
			} else if (atual == AirConditioningMode.Ventilação) {
				mudarModo(AirConditioningMode.Desligado);
			}
			return null;
		}
		return "ordem não suportada pelo ar condicionado";
	}

	private void mudarModo(AirConditioningMode modo) {
		if (ac.getModo() == modo) {
			return; // já está nesse modo
		}
		ac.setModo(modo);
		historico.adicionar(modo == AirConditioningMode.Desligado ? "AC desligado" : "AC em modo " + modo);
	}

	public static void main(String[] args) {
		arrancar(args, AirConditioner::new);
	}
}
