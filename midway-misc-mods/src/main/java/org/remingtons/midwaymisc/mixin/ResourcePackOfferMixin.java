package org.remingtons.midwaymisc.mixin;

import net.minecraft.network.protocol.Packet;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import org.remingtons.midwaymisc.pack.PackRedirect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Points the server's resource pack offer at the GitHub release's copy when it's the same pack; see {@link PackRedirect}. */
@Mixin(ServerCommonPacketListenerImpl.class)
public abstract class ResourcePackOfferMixin {
	@ModifyVariable(method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;)V",
			at = @At("HEAD"), argsOnly = true)
	private Packet<?> midwayMisc$packFromRelease(Packet<?> packet) {
		return PackRedirect.redirect(packet);
	}
}
