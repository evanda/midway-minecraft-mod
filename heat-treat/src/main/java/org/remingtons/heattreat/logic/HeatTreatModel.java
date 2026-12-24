package org.remingtons.heattreat.logic;

/** Steel heat treatment: pure functions over the numbers in steel.json. No Minecraft classes, so it's unit tested. */
public final class HeatTreatModel {
	public enum Carbon {
		LOW, MEDIUM, HIGH;

		public String key() {
			return name().toLowerCase();
		}

		public static Carbon of(String s) {
			return switch (s) {
				case "low" -> LOW;
				case "high" -> HIGH;
				default -> MEDIUM;
			};
		}
	}

	public enum State {
		AS_FORGED, QUENCHED, TEMPERED, ANNEALED;

		public String key() {
			return name().toLowerCase();
		}

		public static State of(String s) {
			return switch (s) {
				case "quenched" -> QUENCHED;
				case "tempered" -> TEMPERED;
				case "annealed" -> ANNEALED;
				default -> AS_FORGED;
			};
		}
	}

	public enum Temper {
		NONE, STRAW, BRONZE, PURPLE, BLUE;

		public String key() {
			return name().toLowerCase();
		}

		public static Temper of(String s) {
			for (Temper t : values()) {
				if (t.key().equals(s)) {
					return t;
				}
			}
			return NONE;
		}
	}

	public enum Medium {
		WATER, OIL;

		public String key() {
			return name().toLowerCase();
		}
	}

	public record Props(int hardness, int toughness) {
	}

	private HeatTreatModel() {
	}

	public static Props props(SteelData d, Carbon c, State s, Temper t) {
		String key = c.key() + ":" + (s == State.TEMPERED ? t.key() : s.key());
		int[] v = d.properties.get(key);
		if (v == null) {
			v = d.properties.get(c.key() + ":as_forged");
		}
		return new Props(v[0], v[1]);
	}

	/** The temper color a quenched piece gets from the hottest it reached while reheating, or NONE if it never got warm enough. */
	public static Temper temperFor(SteelData d, double peak) {
		if (peak < d.temperStraw) {
			return Temper.NONE;
		}
		if (peak < d.temperBronze) {
			return Temper.STRAW;
		}
		if (peak < d.temperPurple) {
			return Temper.BRONZE;
		}
		if (peak < d.temperBlue) {
			return Temper.PURPLE;
		}
		return Temper.BLUE;
	}

	/** Past the top of the temper range a hardened tool is over-tempered: it cools soft, like annealed steel. */
	public static boolean overTempered(SteelData d, double peak) {
		return peak > d.temperMax;
	}

	/** Quenched or tempered and not heated back up to hardening: the steel that tempering acts on. */
	public static boolean hardened(State s, boolean austenite) {
		return !austenite && (s == State.QUENCHED || s == State.TEMPERED);
	}

	/**
	 * The forge's heating time constant. A hardened tool warms slowly until it passes the temper range, so each temper
	 * colour lasts long enough to catch; anything else heats at the forge's normal rate.
	 */
	public static int heatTau(SteelData d, State s, boolean austenite, double t) {
		return hardened(s, austenite) && t < d.temperMax ? d.temperHeatTicks : d.forgeHeatTicks;
	}

	/** True while a hardened tool is near or inside the temper bands, when the forge reports its colour often. */
	public static boolean temperWatch(SteelData d, State s, boolean austenite, double t) {
		return hardened(s, austenite) && t >= d.temperStraw - 20 && t <= d.temperMax + 20;
	}

	/** Mining speed multiplier: up to plus or minus 30 percent around hardness 50. */
	public static double speedMultiplier(int hardness) {
		return 1.0 + Math.max(-0.3, Math.min(0.3, 0.3 * (hardness - 50) / 50.0));
	}

	/** Extra attack damage, 0 to 1. */
	public static double attackBonus(int hardness) {
		return Math.max(0.0, Math.min(1.0, (hardness - 50) / 35.0));
	}

	/** Durability multiplier, 0.6x at toughness 0 to 1.5x at 100. */
	public static double durabilityMultiplier(int toughness) {
		return 0.6 + 0.9 * Math.max(0, Math.min(100, toughness)) / 100.0;
	}

	public static double chipChance(SteelData d, Carbon c, State s, Temper t) {
		String key = c.key() + ":" + (s == State.TEMPERED ? t.key() : s.key());
		return d.chip.getOrDefault(key, 0.0);
	}

	public static double crackChance(SteelData d, Carbon c, Medium m) {
		return d.crack.getOrDefault(c.key() + ":" + m.key(), 0.0);
	}

	/** Air or slow forge cooling toward room temperature: Newton's law with time constant tau ticks. */
	public static double cool(double t0, long ticks, int tau) {
		return 20.0 + (t0 - 20.0) * Math.exp(-ticks / (double) tau);
	}

	/** Heating in a lit forge toward its top temperature. */
	public static double heat(double t0, long ticks, int tau, int max) {
		return max - (max - t0) * Math.exp(-ticks / (double) tau);
	}

	/** Where each glow starts, in degrees C. Must match GLOWS in tools/gen_heat_treat.py (the item models' thresholds). */
	public static final int[] GLOW_STARTS = {475, 650, 780, 900};
	private static final String[] GLOWS = {"dull_red", "cherry_red", "orange", "yellow"};

	/** The glow name for a temperature: none, dull red, cherry red, orange or yellow. */
	public static String glow(double t) {
		for (int i = GLOW_STARTS.length - 1; i >= 0; i--) {
			if (t >= GLOW_STARTS[i]) {
				return GLOWS[i];
			}
		}
		return "none";
	}

	/** The temperature where the current glow starts (0 for none): what the item model's range dispatch reads. */
	public static int glowStart(double t) {
		for (int i = GLOW_STARTS.length - 1; i >= 0; i--) {
			if (t >= GLOW_STARTS[i]) {
				return GLOW_STARTS[i];
			}
		}
		return 0;
	}

	/** What the steel is made of, by state: the tooltip's microstructure line. */
	public static String microstructure(State s) {
		return switch (s) {
			case QUENCHED -> "martensite";
			case TEMPERED -> "tempered_martensite";
			default -> "ferrite_pearlite";
		};
	}
}
