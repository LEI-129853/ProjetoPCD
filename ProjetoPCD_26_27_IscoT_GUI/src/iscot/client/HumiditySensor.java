package iscot.client;

import iscot.events.HumiditySensorEvent;

/**
 * Sensor: publica HumiditySensorEvent no tópico SENSOR sempre que o slider muda.
 * Execução: java iscot.client.HumiditySensor IP PORTO Area
 */
public class HumiditySensor {

	public static void main(String[] args) {
		SensorClient.executar(args, "Sensor de humidade", "💧", "Humidade", "%",
				0, 100, 1, 50,
				(area, valor) -> new HumiditySensorEvent(area, valor));
	}
}
