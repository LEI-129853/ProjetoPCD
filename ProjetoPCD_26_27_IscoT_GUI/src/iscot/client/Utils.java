package iscot.client;

import java.util.Arrays;

import iscot.enums.Areas;

public class Utils {


	public static Areas lerArea(String s) {
		for (Areas a : Areas.values()) {
			if (a.name().equalsIgnoreCase(s)) {
				return a;
			}
		}
		switch (s.toLowerCase()) {
		case "sala":
			return Areas.LivingRoom;
		case "quarto":
			return Areas.BedRoom;
		case "cozinha":
			return Areas.Kitchen;
		case "jardim":
			return Areas.Garden;
		default:
			System.err.println("Área inválida. Válidas: " + Arrays.toString(Areas.values())
					+ " ou sala, quarto, cozinha, wc, jardim");
			return null;
		}
	}
	
	public static int lerPorto(String s) {
		try {
			int p = Integer.parseInt(s);
			if (p > 0 && p <= 65535) {
				return p;
			}
		} catch (NumberFormatException e) {
		}
		System.err.println("Porto inválido: " + s);
		return -1;
	}
}
