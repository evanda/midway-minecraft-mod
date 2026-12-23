package org.remingtons.midwaymisc.block;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.remingtons.midwaymisc.ModContent;

/** Which course the board shows, and the text lines the server last wrote for it (synced to players). */
public class LeaderboardBlockEntity extends BlockEntity {
	private String course = "";
	private String text = "";

	public LeaderboardBlockEntity(BlockPos pos, BlockState state) {
		super(ModContent.LEADERBOARD_BE, pos, state);
	}

	public String course() {
		return course;
	}

	public List<String> lines() {
		return text.isEmpty() ? List.of() : List.of(text.split("\n", -1));
	}

	public void set(String course, List<String> lines) {
		this.course = course;
		this.text = String.join("\n", lines);
		setChanged();
		if (level != null) {
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
		}
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putString("Course", course);
		output.putString("Text", text);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		course = input.getStringOr("Course", "");
		text = input.getStringOr("Text", "");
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
