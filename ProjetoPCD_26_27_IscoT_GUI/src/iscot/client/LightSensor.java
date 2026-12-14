package iscot.client;

import iscot.events.LightSensorEvent;

public class LightSensor {

	public static void main(String[] args) {
		SensorClient.executar(args, "Sensor de luz", "☀", "Luz", "lux", 0, 1000, 10, 500,
				(area, valor) -> new LightSensorEvent(area, valor));
	}
}
