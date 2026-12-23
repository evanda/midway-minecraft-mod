package org.remingtons.midwaymisc.client.render;

import net.minecraft.client.renderer.entity.state.MinecartRenderState;

public class RoadsterRenderState extends MinecartRenderState {
	/** Yaw in degrees that turns the model's front toward the direction of travel. */
	public float frontYaw;
	/** Nose-up pitch in degrees. */
	public float pitch;
	public float wheelSpin;
	public float headlightOpen;
	public boolean headlightsLit;
}
