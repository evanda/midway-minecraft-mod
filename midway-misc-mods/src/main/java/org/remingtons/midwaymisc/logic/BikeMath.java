package org.remingtons.midwaymisc.logic;

/**
 * Dirt bike numbers: the model's lean and the jump strength of the horse plain games ride. Pure, so it is unit tested
 * without the game. A rider's own game drives the bike, so there is no speed or steering model here.
 */
public final class BikeMath {
	public static final double TICKS = 20.0;

	private BikeMath() {
	}

	public static double perTick(double bps) {
		return bps / TICKS;
	}

	/** Lean angle for the model, degrees, from this tick's turn (degrees) and speed: up to 15. */
	public static double lean(double turnDegrees, double speed, double topBps) {
		double frac = Math.min(1.0, Math.abs(speed) * TICKS / Math.max(1e-6, topBps));
		return Math.max(-15.0, Math.min(15.0, turnDegrees * 2.5 * frac));
	}

	/**
	 * The horse jump strength that clears about {@code blocks} high on a full jump bar, from the fitted curve for
	 * horses (height = -0.1817585 j^3 + 3.6897140 j^2 + 2.1285991 j - 0.3439304). Solved by bisection.
	 */
	public static double horseJumpStrength(double blocks) {
		double lo = 0.0;
		double hi = 1.2;
		for (int i = 0; i < 50; i++) {
			double mid = (lo + hi) / 2;
			if (horseJumpHeight(mid) < blocks) {
				lo = mid;
			} else {
				hi = mid;
			}
		}
		return (lo + hi) / 2;
	}

	public static double horseJumpHeight(double j) {
		return -0.1817585 * j * j * j + 3.6897140 * j * j + 2.1285991 * j - 0.3439304;
	}
}
