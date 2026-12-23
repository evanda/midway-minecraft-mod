package org.remingtons.midwaymisc.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import org.remingtons.midwaymisc.client.render.RoadsterModelLayout;
import org.remingtons.midwaymisc.client.render.RoadsterRenderer;

public final class MidwayMiscClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ModelLayerRegistry.registerModelLayer(RoadsterRenderer.LAYER, RoadsterModelLayout::createBodyLayer);
	}
}
