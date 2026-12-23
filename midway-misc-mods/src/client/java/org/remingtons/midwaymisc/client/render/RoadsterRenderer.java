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
import net.minecraft.util.Mth;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.entity.vehicle.minecart.NewMinecartBehavior;
import net.minecraft.world.phys.Vec3;
import org.remingtons.midwaymisc.MidwayMisc;
import org.remingtons.midwaymisc.client.greet.HeadlightClientState;
import org.remingtons.midwaymisc.logic.HeadlightAnimation;
import org.remingtons.midwaymisc.physics.Seats;

/** Draws the rideable minecart as the black roadster. */
public class RoadsterRenderer extends EntityRenderer<AbstractMinecart, RoadsterRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(Identifier.fromNamespaceAndPath(MidwayMisc.MOD_ID, "roadster"), "main");
	private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(MidwayMisc.MOD_ID, "textures/entity/roadster.png");
	private static final Identifier LIGHTS = Identifier.fromNamespaceAndPath(MidwayMisc.MOD_ID, "textures/entity/roadster_lights.png");
	private static final float WHEEL_RADIUS_BLOCKS = 2.0f / 16.0f;

	private final RoadsterModel model;

	public RoadsterRenderer(EntityRendererProvider.Context context) {
		super(context);
		this.shadowRadius = 0.6f;
		this.model = new RoadsterModel(context.bakeLayer(LAYER));
	}

	@Override
	public RoadsterRenderState createRenderState() {
		return new RoadsterRenderState();
	}

	@Override
	public void extractRenderState(AbstractMinecart entity, RoadsterRenderState state, float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		if (entity.getBehavior() instanceof NewMinecartBehavior behavior && behavior.cartHasPosRotLerp()) {
			state.renderPos = behavior.getCartLerpPosition(partialTicks);
			state.isNewRender = true;
		} else {
			state.renderPos = null;
			state.isNewRender = false;
		}
		Vec3 v = entity.getDeltaMovement();
		double[] front = Seats.front(entity);
		state.frontYaw = (float) Math.toDegrees(Math.atan2(-front[1], front[0]));
		double horizontal = Math.hypot(v.x, v.z);
		state.pitch = horizontal > 0.01 ? Math.clamp((float) Math.toDegrees(Math.atan2(v.y, horizontal)), -45f, 45f) : 0f;
		state.wheelSpin = (float) (((entity.tickCount + partialTicks) * horizontal) / WHEEL_RADIUS_BLOCKS % (Math.PI * 2));
		state.hurtTime = entity.getHurtTime() - partialTicks;
		state.hurtDir = entity.getHurtDir();
		state.damageTime = Math.max(entity.getDamage() - partialTicks, 0.0F);
		HeadlightAnimation.Frame frame = HeadlightClientState.frame(entity, partialTicks);
		state.headlightOpen = frame.angle();
		state.headlightsLit = frame.lit();
	}

	@Override
	public Vec3 getRenderOffset(RoadsterRenderState state) {
		Vec3 offset = super.getRenderOffset(state);
		return state.isNewRender && state.renderPos != null
				? offset.add(state.renderPos.x - state.x, state.renderPos.y - state.y, state.renderPos.z - state.z)
				: offset;
	}

	@Override
	public void submit(RoadsterRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		super.submit(state, poseStack, collector, camera);
		poseStack.pushPose();
		poseStack.translate(0.0F, 0.375F, 0.0F);
		poseStack.rotateDegrees(Axis.YP, state.frontYaw);
		poseStack.rotateDegrees(Axis.ZP, state.pitch);
		float hurt = state.hurtTime;
		if (hurt > 0.0F) {
			poseStack.rotateDegrees(Axis.XP, Mth.sin(hurt) * hurt * state.damageTime / 10.0F * state.hurtDir);
		}
		poseStack.scale(-1.0F, -1.0F, 1.0F);
		collector.submitModel(model, state, poseStack, TEXTURE, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
		if (state.headlightsLit) {
			collector.submitModel(model, state, poseStack, RenderTypes.eyes(LIGHTS), state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
		}
		poseStack.popPose();
	}
}
