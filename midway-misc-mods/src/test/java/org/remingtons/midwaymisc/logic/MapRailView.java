package org.remingtons.midwaymisc.logic;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Test world: rails by position, solid blocks by position, everything else is air. */
final class MapRailView implements RailView {
	final Map<BlockPosLite, RailShapeLite> rails = new HashMap<>();
	final Set<BlockPosLite> solid = new HashSet<>();

	MapRailView rail(int x, int y, int z, RailShapeLite s) {
		rails.put(new BlockPosLite(x, y, z), s);
		return this;
	}

	MapRailView solid(int x, int y, int z) {
		solid.add(new BlockPosLite(x, y, z));
		return this;
	}

	/** Straight east-west track at y from x0 to x1 inclusive, z = 0. */
	MapRailView eastWest(int x0, int x1, int y) {
		for (int x = x0; x <= x1; x++) {
			rail(x, y, 0, RailShapeLite.EAST_WEST);
		}
		return this;
	}

	@Override
	public RailShapeLite railAt(int x, int y, int z) {
		return rails.get(new BlockPosLite(x, y, z));
	}

	@Override
	public boolean isPassable(int x, int y, int z) {
		return !solid.contains(new BlockPosLite(x, y, z));
	}
}
