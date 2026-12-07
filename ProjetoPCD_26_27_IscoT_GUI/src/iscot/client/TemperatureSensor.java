package iscot.client;

import iscot.events.TemperatureSensorEvent;

/**
 * Sensor: publica TemperatureSensorEvent no tópico SENSOR sempre que o slider muda.
 * Execução: java iscot.client.TemperatureSensor IP PORTO Area
 */
public class TemperatureSensor {

	public static void main(String[] args) {
		SensorClient.executar(args, "Termómetro", "🌡", "Temperatura", "°C",
				-10, 50, 0.5, 20,
				(area, valor) -> new TemperatureSensorEvent(area, valor));
	}
}
