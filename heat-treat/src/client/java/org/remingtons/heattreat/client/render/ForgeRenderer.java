package org.remingtons.heattreat.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.remingtons.heattreat.block.ForgeBlock;
import org.remingtons.heattreat.block.ForgeBlockEntity;

/** Draws the tool lying on the forge's coals, glowing as it heats. */
public class ForgeRenderer implements BlockEntityRenderer<ForgeBlockEntity, ForgeRenderState> {
	private final ItemModelResolver items;

	public ForgeRenderer(BlockEntityRendererProvider.Context context) {
		this.items = context.itemModelResolver();
	}

	@Override
	public ForgeRenderState createRenderState() {
		return new ForgeRenderState();
	}

	@Override
	public void extractRenderState(ForgeBlockEntity be, ForgeRenderState state, float partialTicks, Vec3 cameraPosition,
			ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(be, state, partialTicks, cameraPosition, breakProgress);
		state.yaw = -be.getBlockState().getValue(ForgeBlock.FACING).toYRot();
		items.updateForTopItem(state.item, be.item(), ItemDisplayContext.FIXED, be.getLevel(), null, (int) be.getBlockPos().asLong());
	}

	@Override
	public void submit(ForgeRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		if (state.item.isEmpty()) {
			return;
		}
		poseStack.pushPose();
		poseStack.translate(0.5F, 1.0F + 1F / 64F, 0.5F);
		poseStack.rotateDegrees(Axis.YP, state.yaw);
		poseStack.rotateDegrees(Axis.XP, 90.0F);
		poseStack.scale(0.6F, 0.6F, 0.6F);
		// full brightness so the glow reads even at night
		state.item.submit(poseStack, collector, 0xF000F0, OverlayTexture.NO_OVERLAY, 0);
		poseStack.popPose();
	}
}
