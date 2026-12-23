package org.remingtons.midwaymisc.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.remingtons.midwaymisc.block.LeaderboardBlock;
import org.remingtons.midwaymisc.block.LeaderboardBlockEntity;

/** Writes the course name and top times on the board's face. */
public class LeaderboardRenderer implements BlockEntityRenderer<LeaderboardBlockEntity, LeaderboardRenderState> {
	private static final float MAX_SCALE = 1F / 60F;
	private final Font font;

	public LeaderboardRenderer(BlockEntityRendererProvider.Context context) {
		this.font = context.font();
	}

	@Override
	public LeaderboardRenderState createRenderState() {
		return new LeaderboardRenderState();
	}

	@Override
	public void extractRenderState(LeaderboardBlockEntity board, LeaderboardRenderState state, float partialTicks, Vec3 cameraPosition,
			ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(board, state, partialTicks, cameraPosition, breakProgress);
		state.facing = board.getBlockState().getValue(LeaderboardBlock.FACING);
		state.lines = board.lines().isEmpty() ? List.of(I18n.get("midway_misc.board.empty")) : board.lines();
	}

	@Override
	public void submit(LeaderboardRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		poseStack.pushPose();
		poseStack.translate(0.5F, 1.0F, 0.5F); // the board is 2 x 2 blocks, centered above its block
		poseStack.rotateDegrees(Axis.YP, -state.facing.toYRot());
		// the board's face is 2 px in front of the wall; text sits just in front of it
		poseStack.translate(0.0F, 0.0F, 0.5F - 2F / 16F - 0.005F);
		int n = Math.min(state.lines.size(), 11);
		float widest = 1F;
		for (int i = 0; i < n; i++) {
			widest = Math.max(widest, font.width(state.lines.get(i)));
		}
		float height = 12F + 9F * (n - 1);
		// fit the text inside the board's frame (about 1.75 blocks each way)
		float scale = Math.min(MAX_SCALE, Math.min(1.4F / widest, 1.55F / height));
		poseStack.scale(scale, -scale, scale);
		float y = -0.78F / scale; // top-aligned, just inside the frame
		for (int i = 0; i < n; i++) {
			String line = state.lines.get(i);
			int color = i == 0 ? 0xFFFFE080 : 0xFFFFFFFF;
			float x = -font.width(line) / 2F;
			collector.submitText(poseStack, x, y, Component.literal(line).getVisualOrderText(), false, Font.DisplayMode.POLYGON_OFFSET,
					0xF000F0, color, 0, 0);
			y += i == 0 ? 12F : 9F;
		}
		poseStack.popPose();
	}
}
