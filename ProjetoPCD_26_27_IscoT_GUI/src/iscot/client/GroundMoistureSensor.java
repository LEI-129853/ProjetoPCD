package iscot.client;

import iscot.events.GroundMoistureSensorEvent;

/**
 * Sensor: publica GroundMoistureSensorEvent no tópico SENSOR sempre que o slider muda.
 * Execução: java iscot.client.GroundMoistureSensor IP PORTO Area
 */
public class GroundMoistureSensor {

	public static void main(String[] args) {
		SensorClient.executar(args, "Sensor de humidade do solo", "🌱", "Humidade do solo", "%",
				0, 100, 1, 50,
				(area, valor) -> new GroundMoistureSensorEvent(area, valor));
	}
}
