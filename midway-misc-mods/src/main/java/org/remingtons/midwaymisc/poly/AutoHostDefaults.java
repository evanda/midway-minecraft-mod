package org.remingtons.midwaymisc.poly;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;

/**
 * Turns on Polymer's resource pack hosting before Polymer reads its config, so a fresh server sends the
 * pack to players with no setup. A config the server owner already wrote is left alone.
 */
public final class AutoHostDefaults implements PreLaunchEntrypoint {
	public static final String MESSAGE = "This server uses a resource pack for the roadsters, dirt bikes, crystals and forges.";

	@Override
	public void onPreLaunch() {
		Path file = FabricLoader.getInstance().getConfigDir().resolve("polymer").resolve("auto-host.json");
		if (Files.exists(file)) {
			return;
		}
		JsonObject cfg = new JsonObject();
		cfg.addProperty("enabled", true);
		cfg.addProperty("required", true);
		cfg.addProperty("message", MESSAGE);
		try {
			Files.createDirectories(file.getParent());
			Files.writeString(file, cfg.toString());
		} catch (IOException e) {
			// the owner can still turn hosting on by hand; Polymer explains how in its own log
		}
	}

	/** For tests: whether this file turns hosting on. */
	public static boolean enables(String json) {
		JsonObject o = JsonParser.parseString(json).getAsJsonObject();
		return o.has("enabled") && o.get("enabled").getAsBoolean();
	}
}
