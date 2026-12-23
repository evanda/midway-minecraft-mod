package org.remingtons.midwaymisc.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import org.remingtons.midwaymisc.client.config.MidwayConfigScreen;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import org.remingtons.midwaymisc.client.greet.HeadlightClientState;
import net.minecraft.client.Minecraft;
import org.remingtons.midwaymisc.bike.DirtBikeEntity;
import org.remingtons.midwaymisc.client.sound.BikeEngineSound;
import org.remingtons.midwaymisc.client.render.DirtBikeModelLayout;
import org.remingtons.midwaymisc.client.render.DirtBikeRenderer;
import org.remingtons.midwaymisc.client.render.RoadsterModelLayout;
import org.remingtons.midwaymisc.client.render.RoadsterRenderer;
import org.remingtons.midwaymisc.net.GreetPayload;
import org.remingtons.midwaymisc.net.PresencePayload;
import org.remingtons.midwaymisc.net.ServerPresence;

public final class MidwayMiscClient implements ClientModInitializer {
	private static boolean openSettingsNextTick;

	@Override
	public void onInitializeClient() {
		ModelLayerRegistry.registerModelLayer(RoadsterRenderer.LAYER, RoadsterModelLayout::createBodyLayer);
		ModelLayerRegistry.registerModelLayer(DirtBikeRenderer.LAYER, DirtBikeModelLayout::createBodyLayer);
		org.remingtons.midwaymisc.help.GuideItem.openScreen = () -> Minecraft.getInstance().gui.setScreen(new org.remingtons.midwaymisc.client.guide.GuideScreen());
		DirtBikeEntity.engineSoundStarter = bike -> Minecraft.getInstance().getSoundManager().play(new BikeEngineSound(bike));
		ClientPlayNetworking.registerGlobalReceiver(GreetPayload.TYPE, (payload, context) -> {
			var level = context.client().level;
			if (level != null) {
				long now = level.getGameTime();
				HeadlightClientState.start(payload.cartA(), now);
				HeadlightClientState.start(payload.cartB(), now);
			}
		});
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> dispatcher.register(
				ClientCommands.literal("midwaymisc").executes(ctx -> {
					// the chat screen closes after the command runs, so open ours on the next tick
					openSettingsNextTick = true;
					return 1;
				})));
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (openSettingsNextTick) {
				openSettingsNextTick = false;
				mc.gui.setScreen(new MidwayConfigScreen(null));
			}
		});
		ClientPlayConnectionEvents.JOIN.register((handler, sender, client) ->
				ServerPresence.set(ClientPlayNetworking.canSend(PresencePayload.TYPE)));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			HeadlightClientState.clear();
			ServerPresence.set(false);
		});
	}
}
