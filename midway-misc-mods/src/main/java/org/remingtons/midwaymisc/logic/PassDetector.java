package org.remingtons.midwaymisc.logic;

import java.util.HashMap;
import java.util.Map;

/**
 * Detects two carts passing each other (head-on, crossing, or one driving past a parked one), for the headlight greeting. Stateful per world: it
 * remembers each nearby pair's closing state and the cooldowns.
 */
public final class PassDetector {
	public record Params(double radius, double maxDy, double minSpeedBps, long pairCooldownTicks, long cartCooldownTicks) {
		public static Params defaults() {
			return new Params(3.0, 2.0, 4.0, 200, 60);
		}
	}

	/** One cart at one tick. Velocities in blocks per tick. */
	public record Sample(int id, double x, double y, double z, double vx, double vz) {
	}

	private record PairState(double lastClosing, long lastSeenTick) {
	}

	private final Params params;
	private final Map<Long, PairState> pairs = new HashMap<>();
	private final Map<Long, Long> pairCooldownUntil = new HashMap<>();
	private final Map<Integer, Long> cartCooldownUntil = new HashMap<>();

	public PassDetector(Params params) {
		this.params = params;
	}

	public Params params() {
		return params;
	}

	static long key(int a, int b) {
		int lo = Math.min(a, b);
		int hi = Math.max(a, b);
		return ((long) lo << 32) | (hi & 0xffffffffL);
	}

	/** Feed one nearby pair for this tick. Returns true exactly once per pass. */
	public boolean observe(Sample a, Sample b, long tick) {
		double minSpeed = params.minSpeedBps() / SpeedMath.TICKS_PER_SECOND;
		double sa = Math.hypot(a.vx(), a.vz());
		double sb = Math.hypot(b.vx(), b.vz());
		long k = key(a.id(), b.id());
		double rx = b.x() - a.x();
		double rz = b.z() - a.z();
		double dist = Math.hypot(rx, rz);
		boolean aMoving = sa >= minSpeed;
		boolean bMoving = sb >= minSpeed;
		if (!(aMoving || bMoving) || dist > params.radius() || Math.abs(b.y() - a.y()) > params.maxDy()) {
			pairs.remove(k);
			return false;
		}
		// a car driving past a parked one counts too, so one rider can trigger the greeting
		boolean bothMoving = aMoving && bMoving;
		double dot = bothMoving ? (a.vx() * b.vx() + a.vz() * b.vz()) / (sa * sb) : -1.0;
		boolean opposite = dot <= -0.5;
		boolean crossing = Math.abs(dot) < 0.5;
		// relative velocity of b seen from a, dotted with relative position: negative while closing
		double closing = (b.vx() - a.vx()) * rx + (b.vz() - a.vz()) * rz;
		PairState prev = pairs.get(k);
		pairs.put(k, new PairState(closing, tick));
		if (!(opposite || crossing) || prev == null || prev.lastSeenTick() != tick - 1) {
			return false;
		}
		boolean justPassed = prev.lastClosing() < 0 && closing >= 0;
		if (!justPassed) {
			return false;
		}
		if (pairCooldownUntil.getOrDefault(k, Long.MIN_VALUE) > tick
				|| cartCooldownUntil.getOrDefault(a.id(), Long.MIN_VALUE) > tick
				|| cartCooldownUntil.getOrDefault(b.id(), Long.MIN_VALUE) > tick) {
			return false;
		}
		pairCooldownUntil.put(k, tick + params.pairCooldownTicks());
		cartCooldownUntil.put(a.id(), tick + params.cartCooldownTicks());
		cartCooldownUntil.put(b.id(), tick + params.cartCooldownTicks());
		return true;
	}

	/** Drop stale memory. Call once per tick after observing. */
	public void prune(long tick) {
		pairs.values().removeIf(s -> s.lastSeenTick() < tick - 1);
		pairCooldownUntil.values().removeIf(until -> until <= tick);
		cartCooldownUntil.values().removeIf(until -> until <= tick);
	}
}
