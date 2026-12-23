package org.remingtons.heattreat.block;

import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;

final class Heat {
	private Heat() {
	}

	/** Fire, lava, a magma block or a lit campfire underneath. */
	static boolean isHeat(BlockState below) {
		return below.is(BlockTags.FIRE) || below.is(Blocks.LAVA) || below.is(Blocks.MAGMA_BLOCK)
				|| (below.getBlock() instanceof CampfireBlock && below.getValue(CampfireBlock.LIT));
	}
}
