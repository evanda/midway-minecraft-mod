package org.remingtons.midwaymisc.logic;

/** Read-only view of the blocks the gap logic needs. */
public interface RailView {
	/** The rail at this block, or null if there is none. */
	RailShapeLite railAt(int x, int y, int z);

	/** True when the block has no collision box, so a cart can pass through it. */
	boolean isPassable(int x, int y, int z);
}
