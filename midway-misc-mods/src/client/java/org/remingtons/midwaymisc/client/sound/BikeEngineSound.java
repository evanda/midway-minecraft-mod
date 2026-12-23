package org.remingtons.midwaymisc.client.sound;

import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import org.remingtons.midwaymisc.bike.DirtBikeEntity;
import org.remingtons.midwaymisc.config.Configs;

/** The engine: vanilla's minecart rumble on a loop, following the bike, its pitch rising with speed. */
public final class BikeEngineSound extends AbstractTickableSoundInstance {
	private final DirtBikeEntity bike;

	public BikeEngineSound(DirtBikeEntity bike) {
		super(SoundEvents.MINECART_INSIDE, SoundSource.NEUTRAL, RandomSource.create());
		this.bike = bike;
		this.looping = true;
		this.delay = 0;
		this.volume = 0.2F;
		this.pitch = 0.6F;
		this.x = bike.getX();
		this.y = bike.getY();
		this.z = bike.getZ();
	}

	@Override
	public boolean canStartSilent() {
		return true;
	}

	@Override
	public void tick() {
		if (bike.isRemoved() || bike.getPassengers().isEmpty()) {
			stop();
			return;
		}
		x = bike.getX();
		y = bike.getY();
		z = bike.getZ();
		double bps = Math.hypot(bike.getX() - bike.xo, bike.getZ() - bike.zo) * 20.0;
		float frac = (float) Math.min(1.0, bps / Math.max(1.0, Configs.get().bikeTopSpeed));
		volume = 0.25F + 0.45F * frac;
		pitch = 0.6F + 1.0F * frac;
	}
}
