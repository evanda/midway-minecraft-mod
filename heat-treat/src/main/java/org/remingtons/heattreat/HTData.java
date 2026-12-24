package org.remingtons.heattreat;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.Reader;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.reloader.SimpleReloadListener;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.jspecify.annotations.Nullable;
import org.remingtons.heattreat.logic.AlloyLogic;
import org.remingtons.heattreat.logic.SteelData;

/**
 * Reads steel.json and alloys.json through the server's data packs, so a data pack can retune them and /reload
 * picks up the change. The copy in the jar is the default; a file that can't be read keeps it, with a warning.
 */
public final class HTData extends SimpleReloadListener<HTData.Loaded> {
	public static final Identifier STEEL = Identifier.fromNamespaceAndPath(HTContent.MOD_ID, "heat_treat/steel.json");
	public static final Identifier ALLOYS = Identifier.fromNamespaceAndPath(HTContent.MOD_ID, "heat_treat/alloys.json");

	/** What a reload found; null where the file was missing or broken. */
	public record Loaded(@Nullable SteelData steel, @Nullable List<AlloyLogic.Alloy> alloys) {
	}

	public static void register() {
		ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(Identifier.fromNamespaceAndPath(HTContent.MOD_ID, "data"), new HTData());
	}

	/** Reads both files from the data packs. Public for game tests. */
	public static Loaded load(ResourceManager resources) {
		return new Loaded(read(resources, STEEL, SteelData::parse), read(resources, ALLOYS, AlloyLogic::parse));
	}

	@Override
	protected Loaded prepare(PreparableReloadListener.SharedState state) {
		return load(state.resourceManager());
	}

	@Override
	protected void apply(Loaded loaded, PreparableReloadListener.SharedState state) {
		SteelData.use(loaded.steel());
		AlloyLogic.use(loaded.alloys());
	}

	private static <T> @Nullable T read(ResourceManager resources, Identifier id, Function<JsonObject, T> parse) {
		Optional<Resource> found = resources.getResource(id);
		if (found.isEmpty()) {
			HeatTreat.LOG.warn("Heat Treat: no {} in the data packs; using the built-in copy", id);
			return null;
		}
		try (Reader in = found.get().openAsReader()) {
			return parse.apply(JsonParser.parseReader(in).getAsJsonObject());
		} catch (Exception e) {
			HeatTreat.LOG.warn("Heat Treat: couldn't read {} from pack {}; using the built-in copy", id, found.get().sourcePackId(), e);
			return null;
		}
	}
}
