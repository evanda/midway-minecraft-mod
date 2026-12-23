package org.remingtons.midwaymisc.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.minecart.Minecart;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.phys.Vec3;

public class SeatGameTests {
	@GameTest(maxTicks = 40)
	public void twoSeats(GameTestHelper h) {
		// off by default, because a plain game draws both riders in the same spot
		org.remingtons.midwaymisc.config.Configs.get().twoSeats = true;
		TrackBuilder.floor(h, 0, 4, 1, 1);
		TrackBuilder.eastWest(h, 0, 4, 1, 0);
		Minecart m = CartGameTests.cart(h, 2, 1, 0, 0);
		Player a = h.makeMockPlayer(GameType.SURVIVAL);
		Player b = h.makeMockPlayer(GameType.SURVIVAL);
		Player c = h.makeMockPlayer(GameType.SURVIVAL);
		h.assertTrue(a.startRiding(m, false, true), "first player should get in");
		h.assertTrue(b.startRiding(m, false, true), "second player should get in");
		h.assertTrue(!c.startRiding(m, false, true), "third player should be refused");
		h.assertTrue(m.getPassengers().size() == 2, "two riders");
		h.runAfterDelay(2, () -> {
			Vec3 pa = a.position();
			Vec3 pb = b.position();
			double apart = Math.hypot(pa.x - pb.x, pa.z - pb.z);
			h.assertTrue(apart > 0.3, "riders should sit side by side, " + apart + " apart");
			h.succeed();
		});
	}

	@GameTest(maxTicks = 40)
	public void mobCannotTakeSecondSeat(GameTestHelper h) {
		TrackBuilder.floor(h, 0, 4, 1, 1);
		TrackBuilder.eastWest(h, 0, 4, 1, 0);
		Minecart m = CartGameTests.cart(h, 2, 1, 0, 0);
		Player a = h.makeMockPlayer(GameType.SURVIVAL);
		h.assertTrue(a.startRiding(m, false, true), "player gets in");
		Pig pig = h.spawn(EntityTypes.PIG, new Vec3(2.5, TrackBuilder.Y + 0.5, 1.5));
		h.assertTrue(!pig.startRiding(m, false, true), "a pig should not take the passenger seat");
		h.succeed();
	}
}
