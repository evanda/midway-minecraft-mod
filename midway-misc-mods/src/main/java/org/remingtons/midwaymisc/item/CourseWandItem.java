package org.remingtons.midwaymisc.item;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.BlockState;
import org.remingtons.midwaymisc.block.GateBlock;
import org.remingtons.midwaymisc.block.LeaderboardBlockEntity;
import org.remingtons.midwaymisc.block.RaceControllerBlock;
import org.remingtons.midwaymisc.race.RaceData;
import org.remingtons.midwaymisc.race.RaceManager;

/**
 * Links a course: click a Race Controller (this clears its old gates), then the Start/Finish Gate, then each
 * Checkpoint Gate in order. Only the player who placed the controller, or an operator, may link or wipe its gates.
 * Click a Leaderboard Board to make it show the selected course; that too is for the course's owner or an operator.
 */
public class CourseWandItem extends Item {
	public CourseWandItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		if (!(context.getLevel() instanceof ServerLevel level)) {
			return InteractionResult.SUCCESS;
		}
		Player player = context.getPlayer();
		ItemStack wand = context.getItemInHand();
		BlockPos pos = context.getClickedPos();
		BlockState state = level.getBlockState(pos);
		RaceData data = RaceData.get(level.getServer());
		String dim = level.dimension().identifier().toString();

		if (state.getBlock() instanceof RaceControllerBlock) {
			var course = data.courseAt(dim, pos.getX(), pos.getY(), pos.getZ());
			if (course.isEmpty()) {
				return say(player, Component.translatable("midway_misc.race.no_course"));
			}
			if (!mayChange(player, course.get())) {
				return say(player, RaceManager.notOwner(course.get()));
			}
			course.get().gates.clear();
			data.save();
			CompoundTag tag = new CompoundTag();
			tag.putString("course", course.get().name);
			wand.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
			return say(player, Component.translatable("midway_misc.race.wand_selected", course.get().name));
		}

		String selected = wand.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getStringOr("course", "");
		RaceData.Course c = data.courses.get(selected);
		if (c == null) {
			return say(player, Component.translatable("midway_misc.race.wand_pick_controller"));
		}
		if (state.getBlock() instanceof GateBlock gate) {
			if (!mayChange(player, c)) {
				return say(player, RaceManager.notOwner(c));
			}
			if (c.gates.isEmpty() && !gate.startFinish) {
				return say(player, Component.translatable("midway_misc.race.wand_start_first"));
			}
			if (!c.gates.isEmpty() && gate.startFinish) {
				return say(player, Component.translatable("midway_misc.race.wand_done", c.name, c.gates.size() - 1));
			}
			boolean already = c.gates.stream().anyMatch(g -> g.x == pos.getX() && g.y == pos.getY() && g.z == pos.getZ());
			if (already) {
				return say(player, Component.translatable("midway_misc.race.wand_already"));
			}
			c.gates.add(new RaceData.Gate(pos.getX(), pos.getY(), pos.getZ(), state.getValue(GateBlock.FACING).getSerializedName()));
			data.save();
			return say(player, gate.startFinish
					? Component.translatable("midway_misc.race.wand_start", c.name)
					: Component.translatable("midway_misc.race.wand_checkpoint", c.gates.size() - 1));
		}
		if (level.getBlockEntity(pos) instanceof LeaderboardBlockEntity board) {
			if (!mayChange(player, c)) {
				return say(player, RaceManager.notOwner(c));
			}
			RaceManager.linkBoard(level, board, c);
			return say(player, Component.translatable("midway_misc.race.wand_board", c.name));
		}
		return InteractionResult.PASS;
	}

	private static boolean mayChange(Player player, RaceData.Course c) {
		return player instanceof ServerPlayer sp && RaceManager.mayChange(c, sp);
	}

	private static InteractionResult say(Player player, Component message) {
		if (player != null) {
			player.sendOverlayMessage(message);
		}
		return InteractionResult.SUCCESS;
	}
}
