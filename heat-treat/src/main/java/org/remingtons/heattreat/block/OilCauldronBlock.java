package org.remingtons.heattreat.block;

import eu.pb4.polymer.core.api.block.PolymerBlock;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import eu.pb4.polymer.virtualentity.api.BlockWithElementHolder;
import eu.pb4.polymer.virtualentity.api.ElementHolder;
import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemDisplayContext;
import org.remingtons.heattreat.poly.Poly;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A cauldron of quench oil, filled one bottle at a time. Quenching in oil is gentler than water. */
public class OilCauldronBlock extends Block implements PolymerBlock, BlockWithElementHolder {
	public static final IntegerProperty LEVEL = IntegerProperty.create("level", 1, 3);

	public OilCauldronBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(LEVEL, 1));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(LEVEL);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return Blocks.CAULDRON.defaultBlockState().getShape(level, pos, context);
	}

	/** Plain games see a vanilla cauldron; a display entity draws the oil's surface at the right height. */
	@Override
	public BlockState getPolymerBlockState(BlockState state, PacketContext context) {
		return Blocks.CAULDRON.defaultBlockState();
	}

	@Override
	public ElementHolder createElementHolder(ServerLevel level, BlockPos pos, BlockState state) {
		ElementHolder holder = new ElementHolder() {
			private final ItemDisplayElement oil = addElement(new ItemDisplayElement(Poly.displayModel("oil_surface", "level" + state.getValue(LEVEL), -1)));
			private int shown = state.getValue(LEVEL);

			{
				oil.setItemDisplayContext(ItemDisplayContext.NONE);
				oil.setViewRange(1.0F);
			}

			@Override
			protected void onTick() {
				BlockState now = level.getBlockState(pos);
				if (now.is(OilCauldronBlock.this) && now.getValue(LEVEL) != shown) {
					shown = now.getValue(LEVEL);
					oil.setItem(Poly.displayModel("oil_surface", "level" + shown, -1));
					oil.tick();
				}
			}
		};
		return holder;
	}

	@Override
	public boolean tickElementHolder(ServerLevel level, BlockPos pos, BlockState state) {
		return true;
	}
}
