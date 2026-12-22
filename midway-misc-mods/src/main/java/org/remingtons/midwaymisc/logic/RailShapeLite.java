package org.remingtons.midwaymisc.logic;

import java.util.EnumSet;
import java.util.Set;

/** Mirror of vanilla's RailShape, so the gap logic can be tested without Minecraft. */
public enum RailShapeLite {
	NORTH_SOUTH(Dir.NORTH, Dir.SOUTH, null),
	EAST_WEST(Dir.EAST, Dir.WEST, null),
	ASCENDING_EAST(Dir.EAST, Dir.WEST, Dir.EAST),
	ASCENDING_WEST(Dir.EAST, Dir.WEST, Dir.WEST),
	ASCENDING_NORTH(Dir.NORTH, Dir.SOUTH, Dir.NORTH),
	ASCENDING_SOUTH(Dir.NORTH, Dir.SOUTH, Dir.SOUTH),
	SOUTH_EAST(Dir.SOUTH, Dir.EAST, null),
	SOUTH_WEST(Dir.SOUTH, Dir.WEST, null),
	NORTH_WEST(Dir.NORTH, Dir.WEST, null),
	NORTH_EAST(Dir.NORTH, Dir.EAST, null);

	private final Set<Dir> connections;
	private final Dir risesToward;

	RailShapeLite(Dir a, Dir b, Dir risesToward) {
		this.connections = EnumSet.of(a, b);
		this.risesToward = risesToward;
	}

	public Set<Dir> connections() {
		return connections;
	}

	public boolean connects(Dir dir) {
		return connections.contains(dir);
	}

	public boolean isCurve() {
		return this == SOUTH_EAST || this == SOUTH_WEST || this == NORTH_WEST || this == NORTH_EAST;
	}

	public boolean isAscending() {
		return risesToward != null;
	}

	/** True when a cart leaving this rail toward {@code dir} is going uphill. */
	public boolean risesToward(Dir dir) {
		return risesToward == dir;
	}

	/** True when a cart leaving this rail toward {@code dir} is going downhill. */
	public boolean fallsToward(Dir dir) {
		return risesToward != null && risesToward == dir.opposite();
	}

	/**
	 * Which way a cart leaves this rail, given its horizontal velocity. Straight rails: the velocity's direction.
	 * Curves: the connection the cart is heading out of.
	 */
	public Dir exitDirection(double vx, double vz) {
		Dir moving = Dir.fromVector(vx, vz);
		if (moving == null) {
			return null;
		}
		if (connects(moving)) {
			return moving;
		}
		for (Dir d : connections) {
			if (d != moving.opposite()) {
				return d;
			}
		}
		return null;
	}

	public static RailShapeLite byName(String name) {
		for (RailShapeLite s : values()) {
			if (s.name().equalsIgnoreCase(name)) {
				return s;
			}
		}
		return null;
	}
}
