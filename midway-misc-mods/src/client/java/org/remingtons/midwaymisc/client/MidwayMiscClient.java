package org.remingtons.midwaymisc.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import org.remingtons.midwaymisc.client.greet.HeadlightClientState;
import org.remingtons.midwaymisc.client.render.RoadsterModelLayout;
import org.remingtons.midwaymisc.client.render.RoadsterRenderer;
import org.remingtons.midwaymisc.net.GreetPayload;

public final class MidwayMiscClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ModelLayerRegistry.registerModelLayer(RoadsterRenderer.LAYER, RoadsterModelLayout::createBodyLayer);
		ClientPlayNetworking.registerGlobalReceiver(GreetPayload.TYPE, (payload, context) -> {
			var level = context.client().level;
			if (level != null) {
				long now = level.getGameTime();
				HeadlightClientState.start(payload.cartA(), now);
				HeadlightClientState.start(payload.cartB(), now);
			}
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> HeadlightClientState.clear());
	}
}
