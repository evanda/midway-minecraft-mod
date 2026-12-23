package org.remingtons.midwaymisc.logic;

/**
 * Dirt bike movement, in blocks per tick and degrees per tick. Pure, so it is unit tested without the game.
 * Speeds are signed along the bike's heading: negative is reverse.
 */
public final class BikeMath {
	public static final double TICKS = 20.0;
	/** Vanilla living-entity gravity and vertical drag. */
	public static final double GRAVITY = 0.08;
	public static final double VERTICAL_DRAG = 0.98;
	public static final double REVERSE_MAX_BPS = 3.0;
	public static final double WATER_MAX_BPS = 2.0;
	public static final double WALK_BPS = 4.3;
	public static final double TURN_AT_WALK = 12.0;
	public static final double TURN_AT_TOP = 5.0;
	/** Seconds from standstill to top speed on flat ground. */
	public static final double SECONDS_TO_TOP = 2.0;
	/** Fraction of speed kept per second with no throttle. */
	public static final double COAST_KEEP_PER_SECOND = 0.75;
	/** Seconds to brake from top speed to a stop. */
	public static final double SECONDS_TO_STOP = 1.0;

	private BikeMath() {
	}

	public static double perTick(double bps) {
		return bps / TICKS;
	}

	/**
	 * One tick of speed change. {@code throttle} is the rider's forward input: above 0 is W, below 0 is S.
	 * In deep water the speed is capped at {@link #WATER_MAX_BPS}.
	 */
	public static double nextSpeed(double speed, double throttle, double topBps, boolean deepWater) {
		double top = perTick(topBps);
		double accel = top / (SECONDS_TO_TOP * TICKS);
		double brake = top / (SECONDS_TO_STOP * TICKS);
		double reverseMax = perTick(REVERSE_MAX_BPS);
		double next;
		if (throttle > 0) {
			next = speed < 0 ? Math.min(0, speed + brake) : Math.min(top, speed + accel * throttle);
		} else if (throttle < 0) {
			if (speed > 0) {
				next = Math.max(0, speed - brake);
			} else {
				next = Math.max(-reverseMax, speed - accel * -throttle);
			}
		} else {
			next = speed * Math.pow(COAST_KEEP_PER_SECOND, 1.0 / TICKS);
			if (Math.abs(next) < 0.002) {
				next = 0;
			}
		}
		if (deepWater) {
			double cap = perTick(WATER_MAX_BPS);
			next = Math.max(-cap, Math.min(cap, next));
		}
		return next;
	}

	/** Most the bike can turn this tick, in degrees, at this speed (blocks/tick, either sign). */
	public static double turnRate(double speed, double topBps) {
		double bps = Math.abs(speed) * TICKS;
		if (bps <= WALK_BPS) {
			return TURN_AT_WALK;
		}
		double span = Math.max(1e-6, topBps - WALK_BPS);
		double t = Math.min(1.0, (bps - WALK_BPS) / span);
		return TURN_AT_WALK + (TURN_AT_TOP - TURN_AT_WALK) * t;
	}

	/** Smallest signed difference between two yaws, in -180..180. */
	public static double yawDelta(double from, double to) {
		double d = (to - from) % 360.0;
		if (d > 180) {
			d -= 360;
		} else if (d < -180) {
			d += 360;
		}
		return d;
	}

	/**
	 * New heading. The bike turns toward where the rider looks, plus A/D ({@code strafe}: positive is A, left),
	 * at most {@link #turnRate} degrees. Airborne bikes don't steer. Minecraft yaw: left turns lower the yaw.
	 */
	public static double steer(double yaw, double lookYaw, double strafe, double speed, double topBps, boolean onGround) {
		if (!onGround) {
			return yaw;
		}
		double rate = turnRate(speed, topBps);
		double target = lookYaw - strafe * 45.0;
		double d = yawDelta(yaw, target);
		return yaw + Math.max(-rate, Math.min(rate, d));
	}

	/** Upward speed (blocks/tick) that peaks at {@code height} blocks with vanilla gravity and drag. */
	public static double hopVelocity(double height) {
		double lo = 0, hi = 2;
		for (int i = 0; i < 50; i++) {
			double mid = (lo + hi) / 2;
			if (peakHeight(mid) < height) {
				lo = mid;
			} else {
				hi = mid;
			}
		}
		return hi;
	}

	/** Highest point reached from upward speed {@code vy}, stepping like vanilla (move, then gravity, then drag). */
	public static double peakHeight(double vy) {
		double y = 0, peak = 0;
		for (int i = 0; i < 200 && vy > 0; i++) {
			y += vy;
			peak = Math.max(peak, y);
			vy = (vy - GRAVITY) * VERTICAL_DRAG;
		}
		return peak;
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
