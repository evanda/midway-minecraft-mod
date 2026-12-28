package org.remingtons.midwaymisc.logic;

import java.util.Locale;

/**
 * Where players download the server's resource pack from. Each release on GitHub carries a copy of the pack that the
 * server builds for that version, byte for byte, so the server can send players there instead of serving it itself.
 * That copy is used only when its SHA-1 matches the pack the server built; with other mods' assets added, or another
 * version, the hashes differ and the server keeps serving its own pack.
 */
public final class PackSource {
	/** The file name of the pack on each release. */
	public static final String FILE = "midway-misc-resource-pack.zip";

	private PackSource() {
	}

	/** "2.2.1+mc26.4.1" -> "2.2.1": a release is tagged with the mod version alone. */
	public static String releaseVersion(String modVersion) {
		int plus = modVersion.indexOf('+');
		return plus < 0 ? modVersion : modVersion.substring(0, plus);
	}

	/** The pack's address on the release for this version, under a base like https://github.com/o/r/releases/download. */
	public static String packUrl(String baseUrl, String modVersion) {
		String base = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
		return base + "/v" + releaseVersion(modVersion) + "/" + FILE;
	}

	/** The address of the text file holding the pack's SHA-1, next to the pack. */
	public static String sha1Url(String baseUrl, String modVersion) {
		return packUrl(baseUrl, modVersion) + ".sha1";
	}

	/** The SHA-1 in a .sha1 file ("<hex>" or "<hex>  name", as sha1sum writes it), or null if there isn't one. */
	public static String parseSha1(String text) {
		if (text == null) {
			return null;
		}
		String first = text.trim().split("\\s+", 2)[0].toLowerCase(Locale.ROOT);
		return first.matches("[0-9a-f]{40}") ? first : null;
	}

	/** Whether to send players to the release's copy: on, and its SHA-1 is the one the server's own pack has. */
	public static boolean useRelease(boolean enabled, String publishedSha1, String serverSha1) {
		return enabled && publishedSha1 != null && serverSha1 != null && publishedSha1.equalsIgnoreCase(serverSha1);
	}
}
