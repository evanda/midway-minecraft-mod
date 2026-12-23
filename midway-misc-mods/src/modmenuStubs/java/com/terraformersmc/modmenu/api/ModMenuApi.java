package com.terraformersmc.modmenu.api;

/**
 * Compile-time stand-in for Mod Menu's public API (only the part this mod uses). Not shipped: at run time the real
 * Mod Menu provides it, and without Mod Menu the entrypoint is never loaded.
 */
public interface ModMenuApi {
	default ConfigScreenFactory<?> getModConfigScreenFactory() {
		return null;
	}
}
