package org.remingtons.midwaymisc.logic;

/**
 * Which way the roadster's nose points: the way it moves, held while stopped. Shared by the server (seat placement)
 * and the client (model), so both agree.
 */
public final class Facing {
	/** Below this speed (blocks per tick) the last front is kept. */
	public static final double HOLD_SPEED = 0.01;

	private Facing() {
	}

	/** Unit front vector as {x, z}. */
	public static double[] resolve(double vx, double vz, double[] lastFront, double lookX, double lookZ) {
		double speedSq = vx * vx + vz * vz;
		if (speedSq > HOLD_SPEED * HOLD_SPEED) {
			double len = Math.sqrt(speedSq);
			return new double[] {vx / len, vz / len};
		}
		if (lastFront != null) {
			return lastFront;
		}
		double lookLen = Math.sqrt(lookX * lookX + lookZ * lookZ);
		if (lookLen < 1.0e-9) {
			return new double[] {0.0, 1.0};
		}
		return new double[] {lookX / lookLen, lookZ / lookLen};
	}

	/**
	 * The rail direction (one of {@code dirs}) closest to a look vector, as a unit {x, z}. A stopped car with no
	 * remembered front points along its rail this way, never across it. With no look, the first direction wins.
	 * Returns the look unchanged when there is no rail.
	 */
	public static double[] alongRail(Iterable<Dir> dirs, double lookX, double lookZ) {
		Dir best = null;
		double bestDot = Double.NEGATIVE_INFINITY;
		for (Dir d : dirs) {
			double dot = d.dx * lookX + d.dz * lookZ;
			if (best == null || dot > bestDot + 1.0e-9) {
				best = d;
				bestDot = dot;
			}
		}
		return best == null ? new double[] {lookX, lookZ} : new double[] {best.dx, best.dz};
	}

	/** Unit vector to the left of a front vector (east is +x, south is +z). */
	public static double[] left(double[] front) {
		return new double[] {front[1], -front[0]};
	}

	/**
	 * Horizontal seat offset {x, z}: seat 0 (driver) sits {@code spacing} to the left of the front, seat 1 to the
	 * right. A single rider sits in the middle.
	 */
	public static double[] seatOffset(double[] front, int seat, int riders, double spacing) {
		if (riders < 2) {
			return new double[] {0.0, 0.0};
		}
		double[] l = left(front);
		double side = seat == 0 ? spacing : -spacing;
		return new double[] {l[0] * side, l[1] * side};
	}

	/** Yaw in Minecraft degrees for a front vector (0 = south, 90 = west). */
	public static float yawOf(double[] front) {
		return (float) Math.toDegrees(Math.atan2(-front[0], front[1]));
	}
}
