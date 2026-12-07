package iscot;

import java.util.Arrays;

import iscot.client.AirConditioner;
import iscot.client.GroundMoistureSensor;
import iscot.client.HumiditySensor;
import iscot.client.Irrigation;
import iscot.client.IrrigationDecider;
import iscot.client.Light;
import iscot.client.LightSensor;
import iscot.client.LightingDecider;
import iscot.client.TemperatureDecider;
import iscot.client.TemperatureSensor;
import iscot.client.VentilationDecider;
import iscot.client.Ventilator;

/**
 * Ponto de entrada único, como no enunciado:
 *   java iscot.Launcher IP PORTO AreaDispositivo TipoDispositivo
 *
 * TipoDispositivo: LightSensor, HumiditySensor, TemperatureSensor,
 * GroundMoistureSensor, LightingDecider, VentilationDecider, IrrigationDecider,
 * TemperatureDecider, Light, Ventilator, Irrigation, AirConditioner.
 */
public class Launcher {

	public static void main(String[] args) {
		if (args.length != 4) {
			System.err.println("Uso: java iscot.Launcher IP PORTO Area Dispositivo");
			return;
		}
		String[] resto = Arrays.copyOf(args, 3);
		switch (args[3].toLowerCase()) {
		case "lightsensor":          LightSensor.main(resto); break;
		case "humiditysensor":       HumiditySensor.main(resto); break;
		case "temperaturesensor":    TemperatureSensor.main(resto); break;
		case "groundmoisturesensor": GroundMoistureSensor.main(resto); break;
		case "lightingdecider":      LightingDecider.main(resto); break;
		case "ventilationdecider":   VentilationDecider.main(resto); break;
		case "irrigationdecider":    IrrigationDecider.main(resto); break;
		case "temperaturedecider":   TemperatureDecider.main(resto); break;
		case "light":                Light.main(resto); break;
		case "ventilator":           Ventilator.main(resto); break;
		case "irrigation":           Irrigation.main(resto); break;
		case "airconditioner":       AirConditioner.main(resto); break;
		default:
			System.err.println("Dispositivo desconhecido: " + args[3]);
		}
	}
}
