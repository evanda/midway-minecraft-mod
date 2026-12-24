package org.remingtons.midwaymisc.block;

import eu.pb4.polymer.blocks.api.PolymerTexturedBlock;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import org.remingtons.midwaymisc.poly.Models;
import net.minecraft.resources.Identifier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;
import org.remingtons.midwaymisc.race.RaceData;
import org.remingtons.midwaymisc.race.RaceManager;

/**
 * Holds one race course. Use it while riding to start a group race countdown. On foot, the player who placed it and
 * operators change the course: use cycles which vehicles may race, sneak-use cycles the laps. Anyone else on foot just
 * sees the course.
 */
public class RaceControllerBlock extends Block implements PolymerTexturedBlock {
	private static final BlockState CLIENT_STATE = Models.fullBlock(Identifier.fromNamespaceAndPath("midway_misc", "block/race_controller"));

	public RaceControllerBlock(Properties properties) {
		super(properties);
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack) {
		super.setPlacedBy(level, pos, state, by, stack);
		if (level instanceof ServerLevel server) {
			// a course still recorded here lost its controller without the removal hook (a strict /setblock): drop it
			RaceManager.removeCourseAt(server, pos);
			RaceData data = RaceData.get(server.getServer());
			String name = stack.has(DataComponents.CUSTOM_NAME)
					? stack.getHoverName().getString().trim().toLowerCase().replaceAll("[^a-z0-9_-]+", "_")
					: data.freshName();
			if (name.isEmpty() || data.courses.containsKey(name)) {
				name = data.freshName();
			}
			RaceData.Course c = new RaceData.Course();
			c.name = name;
			c.dimension = server.dimension().identifier().toString();
			c.cx = pos.getX();
			c.cy = pos.getY();
			c.cz = pos.getZ();
			if (by instanceof Player p) {
				c.owner = p.getUUID().toString();
				c.ownerName = p.getGameProfile().name();
			}
			data.courses.put(name, c);
			data.save();
			if (by instanceof Player p) {
				p.sendSystemMessage(Component.translatable("midway_misc.race.controller_placed", name));
			}
		}
	}

	/**
	 * Runs however the controller goes (broken, blown up, /setblock, /fill), so no course outlives its controller.
	 * Pistons can't move it (see ModContent). A strict /setblock or /fill skips this hook by design.
	 */
	@Override
	protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
		super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
		RaceManager.removeCourseAt(level, pos);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!(level instanceof ServerLevel server) || !(player instanceof ServerPlayer sp)) {
			return InteractionResult.SUCCESS;
		}
		RaceData data = RaceData.get(server.getServer());
		var course = data.courseAt(server.dimension().identifier().toString(), pos.getX(), pos.getY(), pos.getZ());
		if (course.isEmpty()) {
			player.sendSystemMessage(Component.translatable("midway_misc.race.no_course"));
			return InteractionResult.SUCCESS;
		}
		RaceData.Course c = course.get();
		if (player.getVehicle() != null) {
			RaceManager.startCountdown(server, c.name, sp);
			return InteractionResult.SUCCESS;
		}
		if (!RaceManager.mayChange(c, sp)) {
			RaceManager.describe(c, sp);
			if (player.isSecondaryUseActive()) {
				sp.sendSystemMessage(RaceManager.notOwner(c));
			}
			return InteractionResult.SUCCESS;
		}
		if (player.isSecondaryUseActive()) {
			c.laps = c.laps % 10 + 1;
		} else {
			c.vehicles = RaceData.Vehicles.values()[(c.vehicles.ordinal() + 1) % RaceData.Vehicles.values().length];
		}
		data.save();
		RaceManager.describe(c, sp);
		return InteractionResult.SUCCESS;
	}

	@Override
	public BlockState getPolymerBlockState(BlockState state, PacketContext context) {
		return CLIENT_STATE;
	}
}
