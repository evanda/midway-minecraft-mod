package org.remingtons.midwaycommon.poly;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;

/**
 * Turns on Polymer's resource pack hosting before Polymer reads its config, so a fresh server sends the
 * pack to players with no setup. A config the server owner already wrote is left alone.
 *
 * <p>Each of our mods has this entrypoint and whichever runs first writes the file, so the message names what every
 * one of our installed mods adds, not only the mod that wrote it.
 *
 * <p>Shared source: the template lives in {@code common/src/main/java} and {@code gradle/mod.gradle} copies it into
 * each mod under that mod's own package. Edit the template, not the copy in {@code build/}.
 */
public final class AutoHostDefaults implements PreLaunchEntrypoint {
	@Override
	public void onPreLaunch() {
		FabricLoader loader = FabricLoader.getInstance();
		Path file = loader.getConfigDir().resolve("polymer").resolve("auto-host.json");
		if (Files.exists(file)) {
			return;
		}
		JsonObject cfg = new JsonObject();
		cfg.addProperty("enabled", true);
		cfg.addProperty("required", true);
		cfg.addProperty("message", message(loader.isModLoaded("midway_misc"), loader.isModLoaded("ligand_lab"),
				loader.isModLoaded("heat_treat")));
		try {
			Files.createDirectories(file.getParent());
			Files.writeString(file, cfg.toString());
		} catch (IOException e) {
			// the owner can still turn hosting on by hand; Polymer explains how in its own log
		}
	}

	/** The prompt players see before the pack downloads, naming what the installed mods add. */
	public static String message(boolean midwayMisc, boolean ligandLab, boolean heatTreat) {
		List<String> things = new ArrayList<>();
		if (midwayMisc) {
			things.add("roadsters");
			things.add("dirt bikes");
		}
		if (ligandLab) {
			things.add("crystals");
		}
		if (heatTreat) {
			things.add("forges");
		}
		if (things.isEmpty()) {
			return "This server uses a resource pack for its mods.";
		}
		String list = things.size() == 1 ? things.get(0)
				: String.join(", ", things.subList(0, things.size() - 1)) + " and " + things.get(things.size() - 1);
		return "This server uses a resource pack for the " + list + ".";
	}

	/** For tests: whether this file turns hosting on. */
	public static boolean enables(String json) {
		JsonObject o = JsonParser.parseString(json).getAsJsonObject();
		return o.has("enabled") && o.get("enabled").getAsBoolean();
	}
}
