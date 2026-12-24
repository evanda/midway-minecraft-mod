package org.remingtons.heattreat.logic;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/** The numbers from data/heat_treat/heat_treat/steel.json (a data pack can override it; see HTData). */
public final class SteelData {
	public int hardenAbove = 760, critical = 727, normalizeBelow = 650;
	public int temperStraw = 200, temperBronze = 240, temperPurple = 265, temperBlue = 290, temperMax = 600;
	public int airTicks = 800, forgeTicks = 3000, forgeHeatTicks = 300, temperHeatTicks = 900, forgeMax = 1100, waterTo = 20, oilTo = 60;
	/** "medium:quenched" or "high:blue" to {hardness, toughness} */
	public final Map<String, int[]> properties = new HashMap<>();
	public final Map<String, Double> chip = new HashMap<>();
	public final Map<String, Double> crack = new HashMap<>();

	private static SteelData instance;

	/** The numbers in use: a data pack's steel.json once the server has loaded it, otherwise the jar's copy. */
	public static synchronized SteelData get() {
		if (instance == null) {
			instance = fromJar();
		}
		return instance;
	}

	/** Puts loaded numbers in use (from a data pack reload); null goes back to the jar's copy. */
	public static synchronized void use(SteelData d) {
		instance = d != null ? d : fromJar();
	}

	/** The steel.json shipped in the jar. Pure Java, so unit tests read the same numbers the game does. */
	public static SteelData fromJar() {
		try (InputStream in = SteelData.class.getResourceAsStream("/data/heat_treat/heat_treat/steel.json")) {
			return parse(JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject());
		} catch (Exception e) {
			throw new IllegalStateException("Couldn't read heat_treat steel.json", e);
		}
	}

	public static SteelData parse(JsonObject root) {
		SteelData d = new SteelData();
		JsonObject t = root.getAsJsonObject("temperatures");
		d.hardenAbove = t.get("harden_above").getAsInt();
		d.critical = t.get("critical").getAsInt();
		d.normalizeBelow = t.get("normalize_below").getAsInt();
		JsonObject temper = t.getAsJsonObject("temper");
		d.temperStraw = temper.get("straw").getAsInt();
		d.temperBronze = temper.get("bronze").getAsInt();
		d.temperPurple = temper.get("purple").getAsInt();
		d.temperBlue = temper.get("blue").getAsInt();
		d.temperMax = temper.get("max").getAsInt();
		JsonObject c = root.getAsJsonObject("cooling");
		d.airTicks = c.get("air_ticks").getAsInt();
		d.forgeTicks = c.get("forge_ticks").getAsInt();
		d.forgeHeatTicks = c.get("forge_heat_ticks").getAsInt();
		d.temperHeatTicks = c.has("temper_heat_ticks") ? c.get("temper_heat_ticks").getAsInt() : d.forgeHeatTicks;
		d.forgeMax = c.get("forge_max").getAsInt();
		d.waterTo = c.get("water_to").getAsInt();
		d.oilTo = c.get("oil_to").getAsInt();
		for (var carbon : root.getAsJsonObject("properties").entrySet()) {
			for (var state : carbon.getValue().getAsJsonObject().entrySet()) {
				JsonArray a = state.getValue().getAsJsonArray();
				d.properties.put(carbon.getKey() + ":" + state.getKey(), new int[] {a.get(0).getAsInt(), a.get(1).getAsInt()});
			}
		}
		root.getAsJsonObject("chip_chance").entrySet().forEach(e -> d.chip.put(e.getKey(), e.getValue().getAsDouble()));
		root.getAsJsonObject("crack_chance").entrySet().forEach(e -> d.crack.put(e.getKey(), e.getValue().getAsDouble()));
		return d;
	}
}
