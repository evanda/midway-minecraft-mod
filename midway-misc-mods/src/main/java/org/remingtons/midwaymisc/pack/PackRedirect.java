package org.remingtons.midwaymisc.pack;

import eu.pb4.polymer.resourcepack.api.PolymerResourcePackUtils;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.UUID;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundResourcePackPushPacket;
import org.remingtons.midwaymisc.config.Configs;
import org.remingtons.midwaymisc.logic.PackSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Sends players to the copy of the resource pack on this version's GitHub release instead of downloading it from the
 * Minecraft server itself. Some home routers stall when a player inside the house joins by the public address and the
 * pack download loops back through the router; a download from GitHub doesn't go through it at all.
 *
 * <p>Polymer still builds the pack and offers it as usual. Just before its offer goes out, this swaps the address for
 * the release's, but only when the release's SHA-1 equals the server's own pack's, so players always get exactly the
 * pack the server expects. Anything else (the setting off, GitHub unreachable, other mods' assets in the pack) leaves
 * Polymer's own offer alone.
 */
public final class PackRedirect {
	private static final Logger LOG = LoggerFactory.getLogger("midway_misc");
	/** How long to wait before asking GitHub again after a failed check. */
	private static final long RETRY_MILLIS = 60_000;

	private static volatile String publishedSha1;
	private static volatile long lastCheck;
	private static volatile boolean checking;
	private static volatile String lastLoggedHash;

	private PackRedirect() {
	}

	private static String modVersion() {
		return FabricLoader.getInstance().getModContainer("midway_misc")
				.map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("0");
	}

	/** Reads the release's SHA-1 in the background. Called when the server starts and on /midwaymisc reload. */
	public static void recheck() {
		publishedSha1 = null;
		lastCheck = 0;
		lastLoggedHash = null;
		startCheck();
	}

	private static synchronized void startCheck() {
		if (checking || !Configs.get().packFromGitHub) {
			return;
		}
		checking = true;
		lastCheck = System.currentTimeMillis();
		String url = PackSource.sha1Url(Configs.get().packBaseUrl, modVersion());
		Thread t = new Thread(() -> {
			try {
				HttpClient http = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL)
						.connectTimeout(Duration.ofSeconds(10)).build();
				HttpResponse<String> r = http.send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(15))
						.header("User-Agent", "midway-misc-server").GET().build(), HttpResponse.BodyHandlers.ofString());
				String sha1 = r.statusCode() == 200 ? PackSource.parseSha1(r.body()) : null;
				publishedSha1 = sha1;
				if (sha1 == null) {
					LOG.info("No resource pack on this version's release yet ({} gave {}); players get it from this server", url, r.statusCode());
				} else {
					LOG.info("This version's release has the resource pack; players will download it from {}", PackSource.packUrl(Configs.get().packBaseUrl, modVersion()));
				}
			} catch (Exception e) {
				LOG.info("Couldn't reach {} ({}); players get the resource pack from this server", url, e.toString());
			} finally {
				checking = false;
			}
		}, "midway-misc pack check");
		t.setDaemon(true);
		t.start();
	}

	/**
	 * The packet to send in place of this one: Polymer's offer of its main pack, pointed at the release's copy when
	 * that copy is the same pack. Every other packet comes back unchanged.
	 */
	public static Packet<?> redirect(Packet<?> packet) {
		if (!(packet instanceof ClientboundResourcePackPushPacket push) || !Configs.get().packFromGitHub) {
			return packet;
		}
		UUID main = PolymerResourcePackUtils.getMainUuid();
		if (!push.id().equals(main)) {
			return packet;
		}
		String published = publishedSha1;
		if (published == null) {
			if (!checking && System.currentTimeMillis() - lastCheck > RETRY_MILLIS) {
				startCheck(); // for later joins; this one gets the pack from the server
			}
			return packet;
		}
		if (!PackSource.useRelease(true, published, push.hash())) {
			if (!push.hash().equals(lastLoggedHash)) {
				lastLoggedHash = push.hash();
				LOG.info("This server's resource pack (SHA-1 {}) isn't the one on the release ({}), maybe because other mods add to it;"
						+ " players get it from this server", push.hash(), published);
			}
			return packet;
		}
		String url = PackSource.packUrl(Configs.get().packBaseUrl, modVersion());
		return new ClientboundResourcePackPushPacket(push.id(), url, push.hash(), push.required(), push.prompt());
	}
}
