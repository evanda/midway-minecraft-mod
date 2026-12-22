package org.remingtons.midwaymisc.logic;

/** Horizontal compass direction. Minecraft axes: east is +x, south is +z. */
public enum Dir {
	NORTH(0, -1), SOUTH(0, 1), EAST(1, 0), WEST(-1, 0);

	public final int dx;
	public final int dz;

	Dir(int dx, int dz) {
		this.dx = dx;
		this.dz = dz;
	}

	public Dir opposite() {
		return switch (this) {
			case NORTH -> SOUTH;
			case SOUTH -> NORTH;
			case EAST -> WEST;
			case WEST -> EAST;
		};
	}

	/** The direction closest to a horizontal vector, or null when the vector is (almost) zero. */
	public static Dir fromVector(double x, double z) {
		if (x * x + z * z < 1.0e-12) {
			return null;
		}
		if (Math.abs(x) >= Math.abs(z)) {
			return x > 0 ? EAST : WEST;
		}
		return z > 0 ? SOUTH : NORTH;
	}
}
