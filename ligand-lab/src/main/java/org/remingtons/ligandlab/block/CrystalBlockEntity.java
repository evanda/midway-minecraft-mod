package org.remingtons.ligandlab.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.remingtons.ligandlab.LLContent;
import org.remingtons.ligandlab.chem.Chemistry;
import org.remingtons.ligandlab.chem.ComplexColor;

public class CrystalBlockEntity extends BlockEntity {
	public static final int PINK = 0xE88AA8;
	public static final int DETECT_RED = 0xFF3030;
	private String metal = "cu_ii";
	private String ligand = "water";

	public CrystalBlockEntity(BlockPos pos, BlockState state) {
		super(LLContent.CRYSTAL_BE, pos, state);
	}

	public String metal() {
		return metal;
	}

	public String ligand() {
		return ligand;
	}

	public void set(String metal, String ligand) {
		this.metal = metal;
		this.ligand = ligand;
		setChanged();
		if (level != null) {
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
		}
	}

	public boolean isHumiditySensor() {
		return metal.equals("co_ii") && ligand.equals("chloride");
	}

	public boolean isIronDetector() {
		return metal.equals("fe_ii") && ligand.equals("phen");
	}

	/** The color to draw: the complex's, or pink for a wet humidity sensor. */
	public int color() {
		if (isHumiditySensor() && getBlockState().getValue(CrystalBlock.ACTIVE)) {
			return PINK;
		}
		return ComplexColor.of(Chemistry.get(), metal, ligand);
	}

	public static void serverTick(Level level, BlockPos pos, BlockState state, CrystalBlockEntity be) {
		long t = level.getGameTime() + pos.asLong();
		boolean active = state.getValue(CrystalBlock.ACTIVE);
		boolean next = active;
		if (be.isHumiditySensor() && t % 20 == 0) {
			next = level.isRainingAt(pos.above()) || nearWater(level, pos);
		} else if (be.isIronDetector() && t % 40 == 0) {
			next = ironOreNear(level, pos, 8);
		}
		if (next != active) {
			level.setBlock(pos, state.setValue(CrystalBlock.ACTIVE, next), Block.UPDATE_ALL);
			level.updateNeighborsAt(pos, state.getBlock());
		}
	}

	static boolean nearWater(Level level, BlockPos pos) {
		for (Direction d : Direction.values()) {
			if (level.getFluidState(pos.relative(d)).is(FluidTags.WATER)) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Iron ore within {@code r} blocks (a cube). Checks which chunks are loaded once, then scans outward in shells and
	 * stops at the first ore, so ore close by is found after a handful of blocks.
	 */
	static boolean ironOreNear(Level level, BlockPos pos, int r) {
		int cx0 = (pos.getX() - r) >> 4, cz0 = (pos.getZ() - r) >> 4;
		int cx1 = (pos.getX() + r) >> 4, cz1 = (pos.getZ() + r) >> 4;
		boolean[][] loaded = new boolean[cx1 - cx0 + 1][cz1 - cz0 + 1];
		boolean any = false;
		for (int cx = cx0; cx <= cx1; cx++) {
			for (int cz = cz0; cz <= cz1; cz++) {
				loaded[cx - cx0][cz - cz0] = level.hasChunk(cx, cz);
				any |= loaded[cx - cx0][cz - cz0];
			}
		}
		if (!any) {
			return false;
		}
		BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
		for (int d = 1; d <= r; d++) {
			for (int dx = -d; dx <= d; dx++) {
				for (int dy = -d; dy <= d; dy++) {
					// on the shell's x or y faces every z counts; inside them only the two z faces do
					int step = Math.abs(dx) == d || Math.abs(dy) == d ? 1 : 2 * d;
					for (int dz = -d; dz <= d; dz += step) {
						p.set(pos.getX() + dx, pos.getY() + dy, pos.getZ() + dz);
						if (loaded[(p.getX() >> 4) - cx0][(p.getZ() >> 4) - cz0] && level.getBlockState(p).is(BlockTags.IRON_ORES)) {
							return true;
						}
					}
				}
			}
		}
		return false;
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putString("Metal", metal);
		output.putString("Ligand", ligand);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		metal = input.getStringOr("Metal", "cu_ii");
		ligand = input.getStringOr("Ligand", "water");
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		return saveCustomOnly(registries);
	}
}
