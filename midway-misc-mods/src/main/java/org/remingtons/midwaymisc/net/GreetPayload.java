package org.remingtons.midwaymisc.net;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import org.remingtons.midwaymisc.MidwayMisc;

/** Server to client: these two carts just passed each other, so both flash their headlights. */
public record GreetPayload(int cartA, int cartB) implements CustomPacketPayload {
	public static final Type<GreetPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(MidwayMisc.MOD_ID, "greet"));
	public static final StreamCodec<RegistryFriendlyByteBuf, GreetPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, GreetPayload::cartA,
			ByteBufCodecs.VAR_INT, GreetPayload::cartB,
			GreetPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
