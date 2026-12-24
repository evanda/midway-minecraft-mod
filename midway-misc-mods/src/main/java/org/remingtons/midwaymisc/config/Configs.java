package org.remingtons.midwaymisc.config;

import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

/** Holder for the loaded config. Loads lazily so early callers still get real values. */
public final class Configs {
	private static volatile RoadsterConfig current;

	private Configs() {
	}

	public static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("midway_misc.json");
	}

	public static RoadsterConfig get() {
		RoadsterConfig c = current;
		if (c == null) {
			synchronized (Configs.class) {
				if (current == null) {
					current = RoadsterConfig.load(file());
				}
				c = current;
			}
		}
		return c;
	}

	/** Replace the live config (used by /midwaymisc set and reload, and by tests) and save it. */
	public static void set(RoadsterConfig cfg, boolean save) {
		cfg.clamp();
		current = cfg;
		if (save) {
			cfg.save(file());
		}
	}
}
