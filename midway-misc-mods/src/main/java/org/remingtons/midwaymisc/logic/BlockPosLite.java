package org.remingtons.midwaymisc.logic;

/** Plain block position used by the pure logic classes. */
public record BlockPosLite(int x, int y, int z) {
	public BlockPosLite offset(Dir dir, int steps, int dy) {
		return new BlockPosLite(x + dir.dx * steps, y + dy, z + dir.dz * steps);
	}
}
