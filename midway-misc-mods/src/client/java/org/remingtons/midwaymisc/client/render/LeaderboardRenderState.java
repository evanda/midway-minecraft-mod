package org.remingtons.midwaymisc.client.render;

import java.util.List;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.core.Direction;

public class LeaderboardRenderState extends BlockEntityRenderState {
	public Direction facing = Direction.NORTH;
	public List<String> lines = List.of();
}
