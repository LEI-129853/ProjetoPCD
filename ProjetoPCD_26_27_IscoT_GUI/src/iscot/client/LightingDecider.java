package iscot.client;

import iscot.enums.Areas;
import iscot.events.AreaLightingOrderEvent;
import iscot.events.HighLevelOrderEvent;
import iscot.events.LightSensorEvent;
import iscot.events.SensorEvent;

/**
 * Decisor de iluminação: com pouca luz (abaixo de 500 lux, como nos slides do
 * projeto) manda acender as luzes da área; caso contrário manda apagá-las.
 * Execução: java iscot.client.LightingDecider IP PORTO Area
 */
public class LightingDecider extends Decider {

	public static final double LIMITE_LUX = 500;

	public LightingDecider(Areas area) {
		super(area);
	}

	@Override
	protected String nome() { return "Decisor de iluminação"; }

	@Override
	protected String regra() { return "luz < " + LIMITE_LUX + " lux → acender; senão apagar"; }

	@Override
	protected Class<? extends SensorEvent> sensorDeInteresse() { return LightSensorEvent.class; }

	@Override
	protected HighLevelOrderEvent decidir(SensorEvent leitura) {
		return new AreaLightingOrderEvent(area, leitura.getValor() < LIMITE_LUX);
	}

	public static void main(String[] args) {
		arrancar(args, LightingDecider::new);
	}
}
