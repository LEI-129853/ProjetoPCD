package iscot.client;

import iscot.enums.Areas;
import iscot.events.AreaVentilationOrderEvent;
import iscot.events.HighLevelOrderEvent;
import iscot.events.HumiditySensorEvent;
import iscot.events.SensorEvent;

/**
 * Decisor de ventilação: com o ar húmido (acima de 70%) manda ligar a
 * ventilação; caso contrário manda desligá-la. Os atuadores de AC só
 * cumprem se não estiverem a aquecer ou a arrefecer.
 * Execução: java iscot.client.VentilationDecider IP PORTO Area
 */
public class VentilationDecider extends Decider {

	public static final double LIMITE_HUMIDADE = 70;

	public VentilationDecider(Areas area) {
		super(area);
	}

	@Override
	protected String nome() { return "Decisor de ventilação"; }

	@Override
	protected String regra() { return "humidade > " + LIMITE_HUMIDADE + "% → ventilar; senão parar"; }

	@Override
	protected Class<? extends SensorEvent> sensorDeInteresse() { return HumiditySensorEvent.class; }

	@Override
	protected HighLevelOrderEvent decidir(SensorEvent leitura) {
		return new AreaVentilationOrderEvent(area, leitura.getValor() > LIMITE_HUMIDADE);
	}

	public static void main(String[] args) {
		arrancar(args, VentilationDecider::new);
	}
}
