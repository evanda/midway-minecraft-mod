package org.remingtons.midwaymisc;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class MidwayMisc implements ModInitializer {
	public static final String MOD_ID = "midway_misc";
	public static final Logger LOG = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		LOG.info("Midway Misc Mods loaded");
	}
}
