package org.remingtons.heattreat.client.mixin;

import com.google.common.collect.ImmutableMap;
import java.util.Map;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.remingtons.heattreat.HTContent;
import org.remingtons.heattreat.client.render.ForgeRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Adds the forge's item renderer. */
@Mixin(BlockEntityRenderers.class)
public abstract class BlockEntityRenderersMixin {
	@Inject(method = "createEntityRenderers", at = @At("RETURN"), cancellable = true)
	private static void heatTreat$forge(BlockEntityRendererProvider.Context context,
			CallbackInfoReturnable<Map<BlockEntityType<?>, BlockEntityRenderer<?, ?>>> cir) {
		ImmutableMap.Builder<BlockEntityType<?>, BlockEntityRenderer<?, ?>> out = ImmutableMap.builder();
		cir.getReturnValue().forEach((type, renderer) -> {
			if (type != HTContent.FORGE_BE) {
				out.put(type, renderer);
			}
		});
		out.put(HTContent.FORGE_BE, new ForgeRenderer(context));
		cir.setReturnValue(out.build());
	}
}
