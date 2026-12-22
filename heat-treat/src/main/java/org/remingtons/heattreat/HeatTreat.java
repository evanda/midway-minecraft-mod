package org.remingtons.heattreat;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class HeatTreat implements ModInitializer {
	public static final String MOD_ID = "heat_treat";
	public static final Logger LOG = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		LOG.info("Midway Misc: Heat Treat loaded");
	}
}
