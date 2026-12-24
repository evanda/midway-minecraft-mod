package org.remingtons.ligandlab;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.remingtons.ligandlab.chem.Chemistry;
import org.remingtons.ligandlab.item.CharmItem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class LigandLab implements ModInitializer {
	public static final String MOD_ID = LLContent.MOD_ID;
	public static final Logger LOG = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		Chemistry.get();
		LLContent.init();
		LLData.register();
		org.remingtons.ligandlab.poly.Poly.initPack(MOD_ID);
		org.remingtons.ligandlab.help.EventTrigger.init();
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 2 == 0) {
				server.getPlayerList().getPlayers().forEach(LigandLab::charmPull);
			}
		});
		LOG.info("Midway Misc: Ligand Lab loaded");
	}

	/** A paramagnetic charm anywhere in the inventory pulls nearby dropped items toward the player, except ones they just threw. */
	public static void charmPull(ServerPlayer player) {
		double radius = 0;
		Inventory inv = player.getInventory();
		for (int i = 0; i < inv.getContainerSize(); i++) {
			ItemStack s = inv.getItem(i);
			if (s.is(LLContent.CHARM)) {
				radius = Math.max(radius, CharmItem.radius(s));
			}
		}
		if (radius <= 0 || player.isSpectator()) {
			return;
		}
		Vec3 target = player.position().add(0, 0.6, 0);
		for (ItemEntity item : player.level().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(radius))) {
			if (item.hasPickUpDelay() && item.getOwner() == player) {
				// just thrown by this player: let it fly
				continue;
			}
			Vec3 to = target.subtract(item.position());
			double d = to.length();
			if (d > 0.3 && d <= radius + 0.5) {
				item.setDeltaMovement(item.getDeltaMovement().scale(0.6).add(to.scale(0.12 / d)));
			}
		}
	}
}
