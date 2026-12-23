package org.remingtons.midwaymisc.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import org.remingtons.midwaymisc.MidwayMisc;
import org.remingtons.midwaymisc.bike.DirtBikeEntity;

/** Draws the dirt bike: base parts, the paint layer tinted with the bike's color, and the headlight glow. */
public class DirtBikeRenderer extends EntityRenderer<DirtBikeEntity, DirtBikeRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(Identifier.fromNamespaceAndPath(MidwayMisc.MOD_ID, "dirt_bike"), "main");
	private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(MidwayMisc.MOD_ID, "textures/entity/dirt_bike.png");
	private static final Identifier PAINT = Identifier.fromNamespaceAndPath(MidwayMisc.MOD_ID, "textures/entity/dirt_bike_paint.png");
	private static final Identifier LIGHTS = Identifier.fromNamespaceAndPath(MidwayMisc.MOD_ID, "textures/entity/dirt_bike_lights.png");
	/** Real trail bikes are a bit over two blocks long; the model is 40 px, so scale it to about 2.1 blocks. */
	private static final float SCALE = 0.85F;
	private final DirtBikeModel model;

	public DirtBikeRenderer(EntityRendererProvider.Context context) {
		super(context);
		this.shadowRadius = 0.6F;
		this.model = new DirtBikeModel(context.bakeLayer(LAYER));
	}

	@Override
	public DirtBikeRenderState createRenderState() {
		return new DirtBikeRenderState();
	}

	@Override
	public void extractRenderState(DirtBikeEntity entity, DirtBikeRenderState state, float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.yaw = entity.getYRot(partialTicks);
		state.lean = Mth.lerp(partialTicks, entity.leanO, entity.lean);
		state.wheelSpin = Mth.lerp(partialTicks, entity.wheelSpinO, entity.wheelSpin);
		state.steer = Math.clamp(-state.lean * 1.5F, -25F, 25F) * Mth.DEG_TO_RAD;
		state.pitch = entity.onGround() || entity.isInWater() ? 0F : 12F;
		state.color = entity.getColor();
		state.hurtTime = entity.hurtTime - partialTicks;
	}

	@Override
	public void submit(DirtBikeRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		poseStack.pushPose();
		// model front is -X; turn it to face the entity's heading (yaw 0 faces +Z)
		poseStack.rotateDegrees(Axis.YP, -state.yaw - 90F);
		poseStack.rotateDegrees(Axis.XP, state.lean);
		poseStack.rotateDegrees(Axis.ZP, -state.pitch);
		if (state.hurtTime > 0) {
			poseStack.rotateDegrees(Axis.XP, Mth.sin(state.hurtTime) * state.hurtTime * 0.4F);
		}
		poseStack.scale(-SCALE, -SCALE, SCALE);
		int overlay = OverlayTexture.NO_OVERLAY;
		collector.submitModel(model, state, poseStack, TEXTURE, state.lightCoords, overlay, state.outlineColor);
		collector.submitModel(model, state, poseStack, model.renderType(PAINT), state.lightCoords, overlay,
				ARGB.opaque(state.color), null, state.outlineColor);
		collector.submitModel(model, state, poseStack, RenderTypes.eyes(LIGHTS), state.lightCoords, overlay, state.outlineColor);
		poseStack.popPose();
		super.submit(state, poseStack, collector, camera);
	}
}
