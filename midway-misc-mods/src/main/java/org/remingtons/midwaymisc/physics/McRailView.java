package org.remingtons.midwaymisc.physics;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.remingtons.midwaymisc.logic.RailShapeLite;
import org.remingtons.midwaymisc.logic.RailView;

/** {@link RailView} over a real world. */
public final class McRailView implements RailView {
	private final Level level;

	public McRailView(Level level) {
		this.level = level;
	}

	public static RailShapeLite shapeOf(BlockState state) {
		if (state.getBlock() instanceof BaseRailBlock rail) {
			return RailShapeLite.byName(state.getValue(rail.getShapeProperty()).name());
		}
		return null;
	}

	@Override
	public RailShapeLite railAt(int x, int y, int z) {
		return shapeOf(level.getBlockState(new BlockPos(x, y, z)));
	}

	@Override
	public boolean isPassable(int x, int y, int z) {
		BlockPos pos = new BlockPos(x, y, z);
		return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
	}
}
