package iscot.client;

import iscot.enums.AirConditioningMode;
import iscot.enums.Areas;
import iscot.events.AreaTemperatureOrderEvent;
import iscot.events.HighLevelOrderEvent;
import iscot.events.SensorEvent;
import iscot.events.TemperatureSensorEvent;

/**
 * Decisor de temperatura: abaixo de 18 °C manda aquecer, acima de 25 °C
 * manda arrefecer, entre os dois desliga o ar condicionado.
 * Execução: java iscot.client.TemperatureDecider IP PORTO Area
 */
public class TemperatureDecider extends Decider {

	public static final double MINIMO = 18;
	public static final double MAXIMO = 25;

	public TemperatureDecider(Areas area) {
		super(area);
	}

	@Override
	protected String nome() { return "Decisor de temperatura"; }

	@Override
	protected String regra() {
		return "< " + MINIMO + " °C → aquecer; > " + MAXIMO + " °C → arrefecer; senão desligar";
	}

	@Override
	protected Class<? extends SensorEvent> sensorDeInteresse() { return TemperatureSensorEvent.class; }

	@Override
	protected HighLevelOrderEvent decidir(SensorEvent leitura) {
		double t = leitura.getValor();
		AirConditioningMode modo;
		if (t < MINIMO) {
			modo = AirConditioningMode.Aquecimento;
		} else if (t > MAXIMO) {
			modo = AirConditioningMode.Frio;
		} else {
			modo = AirConditioningMode.Desligado;
		}
		return new AreaTemperatureOrderEvent(area, modo);
	}

	public static void main(String[] args) {
		arrancar(args, TemperatureDecider::new);
	}
}
