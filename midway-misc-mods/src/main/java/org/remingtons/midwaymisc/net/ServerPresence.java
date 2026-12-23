package org.remingtons.midwaymisc.net;

/**
 * Client side: whether the server we are connected to runs this mod. On a vanilla server (a Realm, say) the client
 * leaves cart physics alone so carts don't stutter.
 */
public final class ServerPresence {
	private static volatile boolean moddedServer;

	private ServerPresence() {
	}

	public static boolean moddedServer() {
		return moddedServer;
	}

	public static void set(boolean modded) {
		moddedServer = modded;
	}
}
