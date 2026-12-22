package org.remingtons.midwaymisc.logic;

/** Speed rules for carts. Blocks per second (bps) at the edges, blocks per tick inside Minecraft. */
public final class SpeedMath {
	public static final double VANILLA_MAX_BPS = 8.0;
	public static final double MIN_MULT = 1.0;
	public static final double MAX_MULT = 5.0;
	public static final double TICKS_PER_SECOND = 20.0;

	private SpeedMath() {
	}

	public static double clampMultiplier(double mult) {
		return Math.max(MIN_MULT, Math.min(MAX_MULT, mult));
	}

	/** Top speed per tick for a cart, halved in water. */
	public static double maxSpeedPerTick(double mult, boolean inWater) {
		double bps = VANILLA_MAX_BPS * clampMultiplier(mult);
		return (inWater ? bps * 0.5 : bps) / TICKS_PER_SECOND;
	}

	/** Speed cap on curved rails, never above the straight top speed. */
	public static double curveCapPerTick(double curveMult, double mult, boolean inWater) {
		double capMult = Math.min(clampMultiplier(curveMult), clampMultiplier(mult));
		return maxSpeedPerTick(capMult, inWater);
	}

	/** Top speed for the rail the cart is on. */
	public static double limitFor(boolean onCurve, double mult, double curveMult, boolean inWater) {
		return onCurve ? curveCapPerTick(curveMult, mult, inWater) : maxSpeedPerTick(mult, inWater);
	}

	public static double toBps(double perTick) {
		return perTick * TICKS_PER_SECOND;
	}

	public static double toPerTick(double bps) {
		return bps / TICKS_PER_SECOND;
	}
}
