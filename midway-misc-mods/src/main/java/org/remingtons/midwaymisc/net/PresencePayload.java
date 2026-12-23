package org.remingtons.midwaymisc.net;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import org.remingtons.midwaymisc.MidwayMisc;

/**
 * Never actually sent. The server registers a receiver for it, so a client can tell (Fabric shares channel lists at
 * join) whether the server it joined runs this mod.
 */
public record PresencePayload() implements CustomPacketPayload {
	public static final PresencePayload INSTANCE = new PresencePayload();
	public static final Type<PresencePayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(MidwayMisc.MOD_ID, "present"));
	public static final StreamCodec<RegistryFriendlyByteBuf, PresencePayload> CODEC = StreamCodec.unit(INSTANCE);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
