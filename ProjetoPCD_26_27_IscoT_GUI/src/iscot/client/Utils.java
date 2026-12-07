package iscot.client;

import java.util.Arrays;

import iscot.enums.Areas;

public class Utils {

	/**
	 * Converte o argumento da área num valor do enum Areas. Aceita o nome do
	 * enum (sem ligar a maiúsculas) e os nomes em português do enunciado:
	 * sala, quarto, cozinha, wc e jardim.
	 */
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

	/** Converte o porto; devolve -1 (e mostra o erro) se não for um número válido. */
	public static int lerPorto(String s) {
		try {
			int p = Integer.parseInt(s);
			if (p > 0 && p <= 65535) {
				return p;
			}
		} catch (NumberFormatException e) {
			// tratado abaixo
		}
		System.err.println("Porto inválido: " + s);
		return -1;
	}
}
