package org.remingtons.ligandlab;

import java.io.Reader;
import java.util.Optional;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.reloader.SimpleReloadListener;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.jspecify.annotations.Nullable;
import org.remingtons.ligandlab.chem.Chemistry;

/**
 * Reads chemistry.json through the server's data packs, so a data pack can retune it and /reload picks up the
 * change. The copy in the jar is the default; a file that can't be read keeps it, with a warning.
 */
public final class LLData extends SimpleReloadListener<Optional<Chemistry>> {
	public static final Identifier CHEMISTRY = Identifier.fromNamespaceAndPath(LLContent.MOD_ID, "chemistry/chemistry.json");

	public static void register() {
		ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(Identifier.fromNamespaceAndPath(LLContent.MOD_ID, "data"), new LLData());
	}

	/** Reads chemistry.json from the data packs, or null if it's missing or broken. Public for game tests. */
	public static @Nullable Chemistry load(ResourceManager resources) {
		Optional<Resource> found = resources.getResource(CHEMISTRY);
		if (found.isEmpty()) {
			LigandLab.LOG.warn("Ligand Lab: no {} in the data packs; using the built-in copy", CHEMISTRY);
			return null;
		}
		try (Reader in = found.get().openAsReader()) {
			return Chemistry.parse(in);
		} catch (Exception e) {
			LigandLab.LOG.warn("Ligand Lab: couldn't read {} from pack {}; using the built-in copy", CHEMISTRY, found.get().sourcePackId(), e);
			return null;
		}
	}

	@Override
	protected Optional<Chemistry> prepare(PreparableReloadListener.SharedState state) {
		return Optional.ofNullable(load(state.resourceManager()));
	}

	@Override
	protected void apply(Optional<Chemistry> loaded, PreparableReloadListener.SharedState state) {
		Chemistry.use(loaded.orElse(null));
	}
}
