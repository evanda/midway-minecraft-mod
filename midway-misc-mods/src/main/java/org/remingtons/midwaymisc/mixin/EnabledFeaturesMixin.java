package org.remingtons.midwaymisc.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.resources.Identifier;
import net.minecraft.server.network.ServerConfigurationPacketListenerImpl;
import org.remingtons.midwaymisc.config.Configs;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The server runs vanilla's newer minecart physics without the experiment (see AbstractMinecartMixin). Plain games
 * only follow the server's minecart updates when they think the experiment is on, so tell them it is.
 */
@Mixin(ServerConfigurationPacketListenerImpl.class)
public abstract class EnabledFeaturesMixin {
	@ModifyExpressionValue(method = "startConfiguration", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/flag/FeatureFlagRegistry;toNames(Lnet/minecraft/world/flag/FeatureFlagSet;)Ljava/util/Set;"))
	private Set<Identifier> midwayMisc$addMinecartPhysics(Set<Identifier> features) {
		if (!Configs.get().forceNewPhysics) {
			return features;
		}
		Set<Identifier> out = new HashSet<>(features);
		out.add(Identifier.withDefaultNamespace("minecart_improvements"));
		return out;
	}
}
