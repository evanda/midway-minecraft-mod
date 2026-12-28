package org.remingtons.midwaymisc;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import org.remingtons.midwaymisc.race.RaceData;
import org.remingtons.midwaymisc.race.RaceManager;
import org.remingtons.midwaymisc.greet.GreetingSystem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class MidwayMisc implements ModInitializer {
	public static final String MOD_ID = "midway_misc";
	public static final Logger LOG = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		ModContent.init();
		org.remingtons.midwaymisc.help.HelpEvents.register();
		org.remingtons.midwaymisc.poly.Poly.initPack(MOD_ID);
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.ENTITY_LOAD.register(org.remingtons.midwaymisc.look.Looks::onLoad);
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> org.remingtons.midwaymisc.npc.Revenge.onLoad(entity));
		// a removed or unloaded cart's display goes with it; drop what the greeting kept about it too
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> org.remingtons.midwaymisc.look.CartLook.forget(entity));
		// revenge chickens drop nothing when killed, so Evanda can't be farmed for food, feathers and experience
		net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> org.remingtons.midwaymisc.npc.Revenge.allowDeath(entity));
		ServerTickEvents.END_SERVER_TICK.register(org.remingtons.midwaymisc.npc.Revenge::tick);
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> {
			org.remingtons.midwaymisc.config.ConfigCommand.register(dispatcher);
			org.remingtons.midwaymisc.help.KitCommand.register(dispatcher);
		});
		ServerTickEvents.END_LEVEL_TICK.register(GreetingSystem::tick);
		ServerTickEvents.END_LEVEL_TICK.register(RaceManager::tick);
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> RaceManager.registerCommands(dispatcher));
		ServerLifecycleEvents.SERVER_STARTING.register(server -> org.remingtons.midwaymisc.pack.PackRedirect.recheck());
		ServerLifecycleEvents.SERVER_STARTED.register(org.remingtons.midwaymisc.npc.EvandaHome::onServerStarted);
		ServerLifecycleEvents.SERVER_STOPPED.register(org.remingtons.midwaymisc.npc.EvandaHome::onServerStopped);
		ServerTickEvents.END_SERVER_TICK.register(org.remingtons.midwaymisc.npc.EvandaHome::tick);
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.ENTITY_LOAD.register(org.remingtons.midwaymisc.npc.EvandaHome::onLoad);
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.ENTITY_UNLOAD.register(org.remingtons.midwaymisc.npc.EvandaHome::onUnload);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			RaceManager.clearRuntime();
			RaceData.forget();
			org.remingtons.midwaymisc.npc.Revenge.clear();
		});
		LOG.info("Midway Misc Mods loaded");
	}
}
