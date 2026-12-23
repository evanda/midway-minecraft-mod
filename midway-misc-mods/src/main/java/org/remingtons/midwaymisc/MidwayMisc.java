package org.remingtons.midwaymisc;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import org.remingtons.midwaymisc.race.RaceData;
import org.remingtons.midwaymisc.race.RaceManager;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import org.remingtons.midwaymisc.net.PresencePayload;
import org.remingtons.midwaymisc.greet.GreetingSystem;
import org.remingtons.midwaymisc.net.GreetPayload;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class MidwayMisc implements ModInitializer {
	public static final String MOD_ID = "midway_misc";
	public static final Logger LOG = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		ModContent.init();
		org.remingtons.midwaymisc.help.HelpEvents.register();
		PayloadTypeRegistry.clientboundPlay().register(GreetPayload.TYPE, GreetPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(PresencePayload.TYPE, PresencePayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(PresencePayload.TYPE, (payload, context) -> {
		});
		ServerTickEvents.END_LEVEL_TICK.register(GreetingSystem::tick);
		ServerTickEvents.END_LEVEL_TICK.register(RaceManager::tick);
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> RaceManager.registerCommands(dispatcher));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			RaceManager.clearRuntime();
			RaceData.forget();
		});
		LOG.info("Midway Misc Mods loaded");
	}
}
