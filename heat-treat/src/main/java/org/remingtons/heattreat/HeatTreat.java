package org.remingtons.heattreat;

import net.fabricmc.api.ModInitializer;
import org.remingtons.heattreat.logic.AlloyLogic;
import org.remingtons.heattreat.logic.SteelData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class HeatTreat implements ModInitializer {
	public static final String MOD_ID = HTContent.MOD_ID;
	public static final Logger LOG = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		SteelData.get();
		AlloyLogic.get();
		HTContent.init();
		HTData.register();
		org.remingtons.heattreat.poly.Poly.initPack(HTContent.MOD_ID);
		org.remingtons.heattreat.help.EventTrigger.init();
		Quenching.register();
		LOG.info("Midway Misc: Heat Treat loaded");
	}
}
