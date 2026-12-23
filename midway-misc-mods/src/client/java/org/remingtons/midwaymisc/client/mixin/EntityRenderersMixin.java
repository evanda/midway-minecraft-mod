package org.remingtons.midwaymisc.client.mixin;

import com.google.common.collect.ImmutableMap;
import java.util.Map;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.remingtons.midwaymisc.client.render.RoadsterRenderer;
import org.remingtons.midwaymisc.config.Configs;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Swap the rideable minecart's renderer for the roadster, unless the vanilla look is chosen in config. */
@Mixin(EntityRenderers.class)
public abstract class EntityRenderersMixin {
	@Inject(method = "createEntityRenderers", at = @At("RETURN"), cancellable = true)
	private static void midwayMisc$roadster(EntityRendererProvider.Context context, CallbackInfoReturnable<Map<EntityType<?>, EntityRenderer<?, ?>>> cir) {
		if (!Configs.get().roadsterModel) {
			return;
		}
		ImmutableMap.Builder<EntityType<?>, EntityRenderer<?, ?>> out = ImmutableMap.builder();
		cir.getReturnValue().forEach((type, renderer) -> {
			if (type != EntityTypes.MINECART) {
				out.put(type, renderer);
			}
		});
		out.put(EntityTypes.MINECART, new RoadsterRenderer(context));
		cir.setReturnValue(out.build());
	}
}
