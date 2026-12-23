package org.remingtons.heattreat.block;

import eu.pb4.polymer.blocks.api.PolymerTexturedBlock;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import eu.pb4.polymer.blocks.api.BlockModelType;
import eu.pb4.polymer.blocks.api.PolymerBlockModel;
import eu.pb4.polymer.blocks.api.PolymerBlockResourceUtils;
import net.minecraft.resources.Identifier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import org.remingtons.heattreat.HTContent;

/**
 * A clay crucible over a fire. Put metals in by the ratio of an alloy (sneak to add a whole stack), let them melt,
 * then use it with an empty hand to pour ingots. Sneak-use with an empty hand to tip the metals back out.
 */
public class AlloyCrucibleBlock extends Block implements EntityBlock, PolymerTexturedBlock {
	/** What plain games see: cactus states (close to the crucible's size) drawn with the crucible models. */
	private static final BlockState[] CLIENT_STATES = new BlockState[3];

	static {
		String[] models = {"block/alloy_crucible_none", "block/alloy_crucible_solid", "block/alloy_crucible_molten"};
		for (int i = 0; i < 3; i++) {
			CLIENT_STATES[i] = PolymerBlockResourceUtils.requestBlock(BlockModelType.CACTUS,
					PolymerBlockModel.of(Identifier.fromNamespaceAndPath("heat_treat", models[i])));
		}
	}

	/** 0 empty, 1 solid metal in, 2 molten. */
	public static final IntegerProperty CONTENTS = IntegerProperty.create("contents", 0, 2);
	private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 12, 14);

	public AlloyCrucibleBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(CONTENTS, 0));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(CONTENTS);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	public static int light(BlockState state) {
		return state.getValue(CONTENTS) == 2 ? 10 : 0;
	}

	@Override
	public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new AlloyCrucibleBlockEntity(pos, state);
	}

	@Override
	@SuppressWarnings("unchecked")
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level.isClientSide() || type != HTContent.CRUCIBLE_BE ? null
				: (BlockEntityTicker<T>) (BlockEntityTicker<AlloyCrucibleBlockEntity>) AlloyCrucibleBlockEntity::serverTick;
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
			BlockHitResult hit) {
		if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof AlloyCrucibleBlockEntity be)) {
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		}
		return be.useItem(player, stack) ? InteractionResult.SUCCESS : InteractionResult.TRY_WITH_EMPTY_HAND;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (level.getBlockEntity(pos) instanceof AlloyCrucibleBlockEntity be) {
			be.useEmptyHand(player);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (state.getValue(CONTENTS) == 2 && random.nextInt(4) == 0) {
			level.addParticle(ParticleTypes.LAVA, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 0, 0, 0);
		}
	}

	@Override
	public BlockState getPolymerBlockState(BlockState state, PacketContext context) {
		return CLIENT_STATES[state.getValue(CONTENTS)];
	}
}
