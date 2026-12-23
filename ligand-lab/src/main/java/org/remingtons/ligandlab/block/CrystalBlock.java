package org.remingtons.ligandlab.block;

import eu.pb4.polymer.blocks.api.PolymerTexturedBlock;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import eu.pb4.polymer.blocks.api.BlockModelType;
import eu.pb4.polymer.blocks.api.PolymerBlockResourceUtils;
import eu.pb4.polymer.virtualentity.api.BlockWithElementHolder;
import eu.pb4.polymer.virtualentity.api.ElementHolder;
import net.minecraft.server.level.ServerLevel;
import org.remingtons.ligandlab.poly.Poly;
import net.minecraft.world.phys.shapes.Shapes;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import org.remingtons.ligandlab.LLContent;
import org.remingtons.ligandlab.item.CrystalItems;

/**
 * A grown crystal cluster. It glows in its complex's color (brighter when larger). Two crystals do more: the
 * tetrachlorocobaltate crystal turns pink and gives a redstone signal when wet (like cobalt chloride paper), and the
 * iron(II) phenanthroline crystal glows red and gives a signal when iron ore is within 8 blocks.
 */
public class CrystalBlock extends Block implements EntityBlock, PolymerTexturedBlock, BlockWithElementHolder {
	/** What plain games see: an empty plant state (an outline, no collision); a display entity draws the colored crystal. */
	private static final BlockState CLIENT_STATE = PolymerBlockResourceUtils.requestEmpty(BlockModelType.PLANT);

	public static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, 4);
	/** Humidity sensor: wet. Iron detector: iron ore near. Either way, a redstone signal. */
	public static final BooleanProperty ACTIVE = BooleanProperty.create("active");
	private static final VoxelShape[] SHAPES = {
			Block.box(6, 0, 6, 10, 5, 10), Block.box(5, 0, 5, 11, 8, 11), Block.box(4, 0, 4, 12, 11, 12),
			Block.box(3, 0, 3, 13, 14, 13), Block.box(2, 0, 2, 14, 16, 14)};

	public CrystalBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(STAGE, 2).setValue(ACTIVE, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(STAGE, ACTIVE);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPES[state.getValue(STAGE)];
	}

	public static int light(BlockState state) {
		return Math.min(15, 5 + 2 * state.getValue(STAGE) + (state.getValue(ACTIVE) ? 3 : 0));
	}

	@Override
	public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new CrystalBlockEntity(pos, state);
	}

	@Override
	@SuppressWarnings("unchecked")
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level.isClientSide() || type != LLContent.CRYSTAL_BE ? null
				: (BlockEntityTicker<T>) (BlockEntityTicker<CrystalBlockEntity>) CrystalBlockEntity::serverTick;
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack) {
		super.setPlacedBy(level, pos, state, by, stack);
		if (level.getBlockEntity(pos) instanceof CrystalBlockEntity be) {
			be.set(CrystalItems.metal(stack), CrystalItems.ligand(stack));
			level.setBlock(pos, state.setValue(STAGE, CrystalItems.stage(stack)), Block.UPDATE_ALL);
			if ((be.isHumiditySensor() || be.isIronDetector()) && by instanceof net.minecraft.server.level.ServerPlayer sp) {
				org.remingtons.ligandlab.help.EventTrigger.fire(sp, be.isHumiditySensor() ? "place_humidity_sensor" : "place_iron_detector");
			}
		}
	}

	@Override
	protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
		BlockEntity be = params.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
		net.minecraft.world.item.ItemInstance tool = params.getOptionalParameter(LootContextParams.TOOL);
		if (!(be instanceof CrystalBlockEntity crystal)) {
			return List.of();
		}
		int stage = state.getValue(STAGE);
		boolean silk = false;
		if (tool != null) {
			var silkTouch = params.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH);
			silk = EnchantmentHelper.getItemEnchantmentLevel(silkTouch, tool) > 0;
		}
		// Silk Touch keeps the stage; otherwise the crystal chips and drops a stage smaller
		return List.of(CrystalItems.crystal(crystal.metal(), crystal.ligand(), silk ? stage : Math.max(0, stage - 1), 1));
	}

	@Override
	protected boolean isSignalSource(BlockState state) {
		return true;
	}

	@Override
	protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
		return state.getValue(ACTIVE) ? 15 : 0;
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		// players walk through crystals, as they do through the plant that stands in for one on plain games
		return Shapes.empty();
	}

	@Override
	public BlockState getPolymerBlockState(BlockState state, PacketContext context) {
		return CLIENT_STATE;
	}

	@Override
	public ElementHolder createElementHolder(ServerLevel level, BlockPos pos, BlockState initial) {
		return new BlockModelHolder(level, pos, Poly.displayModel("crystal", "stage" + initial.getValue(STAGE), 0xFFFFFF), l -> {
			BlockState state = l.getBlockState(pos);
			int stage = state.hasProperty(STAGE) ? state.getValue(STAGE) : initial.getValue(STAGE);
			int color = l.getBlockEntity(pos) instanceof CrystalBlockEntity be ? be.color() : 0xFFFFFF;
			return Poly.displayModel("crystal", "stage" + stage, color);
		});
	}

	@Override
	public boolean tickElementHolder(ServerLevel level, BlockPos pos, BlockState state) {
		return true;
	}
}
