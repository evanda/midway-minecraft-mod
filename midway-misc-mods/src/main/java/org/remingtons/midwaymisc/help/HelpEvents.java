package org.remingtons.midwaymisc.help;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.minecart.Minecart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.remingtons.midwaymisc.ModContent;
import org.remingtons.midwaymisc.bike.DirtBikeEntity;
import org.remingtons.midwaymisc.greet.GreetingSystem;

/** The first-join guide gift and the advancement events that come from watching players. */
public final class HelpEvents {
	public static final String GOT_GUIDE_TAG = "midway_misc.got_guide";

	private HelpEvents() {
	}

	public static void register() {
		EventTrigger.init();
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> server.execute(() -> giveGuideOnce(handler.player)));
		GreetingSystem.LISTENERS.add((level, a, b) -> {
			for (Minecart cart : new Minecart[] {a, b}) {
				for (Entity rider : cart.getPassengers()) {
					if (rider instanceof ServerPlayer sp) {
						EventTrigger.fire(sp, "get_flashed");
					}
				}
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 4 != 0) {
				return;
			}
			for (ServerPlayer p : server.getPlayerList().getPlayers()) {
				Entity v = p.getVehicle();
				if (v instanceof Minecart) {
					EventTrigger.fire(p, "ride_roadster");
				} else if (v instanceof DirtBikeEntity bike && !bike.onGround() && overFence(bike)) {
					EventTrigger.fire(p, "clear_fence");
				}
			}
		});
	}

	/** Gives the guide the first time a player joins a world with the mod. */
	public static void giveGuideOnce(ServerPlayer player) {
		if (player.entityTags().contains(GOT_GUIDE_TAG)) {
			return;
		}
		player.addTag(GOT_GUIDE_TAG);
		ItemStack guide = new ItemStack(ModContent.GUIDE);
		if (!player.getInventory().add(guide)) {
			player.spawnAtLocation((net.minecraft.server.level.ServerLevel) player.level(), guide);
		}
	}

	static boolean overFence(DirtBikeEntity bike) {
		BlockPos base = bike.blockPosition();
		for (int dy = 1; dy <= 2; dy++) {
			BlockState s = bike.level().getBlockState(base.below(dy));
			if (s.is(BlockTags.FENCES) || s.is(BlockTags.WALLS) || s.is(BlockTags.FENCE_GATES)) {
				return true;
			}
			if (!s.isAir()) {
				return false;
			}
		}
		return false;
	}
}
