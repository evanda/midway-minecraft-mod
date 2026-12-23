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

	static boolean ironOreNear(Level level, BlockPos pos, int r) {
		for (BlockPos p : BlockPos.betweenClosed(pos.offset(-r, -r, -r), pos.offset(r, r, r))) {
			if (level.isLoaded(p) && level.getBlockState(p).is(BlockTags.IRON_ORES)) {
				return true;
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
