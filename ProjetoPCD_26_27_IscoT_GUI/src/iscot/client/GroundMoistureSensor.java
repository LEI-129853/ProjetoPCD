package iscot.client;

import iscot.events.GroundMoistureSensorEvent;

public class GroundMoistureSensor {

	public static void main(String[] args) {
		SensorClient.executar(args, "Sensor de humidade do solo", "🌱", "Humidade do solo", "%", 0, 100, 1, 50,
				(area, valor) -> new GroundMoistureSensorEvent(area, valor));
	}
}
