package iscot.client;

import iscot.events.TemperatureSensorEvent;


public class TemperatureSensor {

	public static void main(String[] args) {
		SensorClient.executar(args, "Termómetro", "🌡", "Temperatura", "°C",
				-10, 50, 0.5, 20,
				(area, valor) -> new TemperatureSensorEvent(area, valor));
	}
}
