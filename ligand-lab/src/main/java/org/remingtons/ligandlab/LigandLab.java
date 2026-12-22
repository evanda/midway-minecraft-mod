package org.remingtons.ligandlab;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class LigandLab implements ModInitializer {
	public static final String MOD_ID = "ligand_lab";
	public static final Logger LOG = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		LOG.info("Midway Misc: Ligand Lab loaded");
	}
}
