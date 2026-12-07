package iscot.client;

import iscot.enums.Areas;
import iscot.events.AreaIrrigationOrderEvent;
import iscot.events.GroundMoistureSensorEvent;
import iscot.events.HighLevelOrderEvent;
import iscot.events.SensorEvent;

/**
 * Decisor de rega: com o solo seco (abaixo de 30%) manda ligar a rega;
 * caso contrário manda desligá-la.
 * Execução: java iscot.client.IrrigationDecider IP PORTO Area
 */
public class IrrigationDecider extends Decider {

	public static final double LIMITE_SOLO_SECO = 30;

	public IrrigationDecider(Areas area) {
		super(area);
	}

	@Override
	protected String nome() { return "Decisor de rega"; }

	@Override
	protected String regra() { return "humidade do solo < " + LIMITE_SOLO_SECO + "% → regar; senão parar"; }

	@Override
	protected Class<? extends SensorEvent> sensorDeInteresse() { return GroundMoistureSensorEvent.class; }

	@Override
	protected HighLevelOrderEvent decidir(SensorEvent leitura) {
		return new AreaIrrigationOrderEvent(area, leitura.getValor() < LIMITE_SOLO_SECO);
	}

	public static void main(String[] args) {
		arrancar(args, IrrigationDecider::new);
	}
}
