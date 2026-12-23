package org.remingtons.midwaymisc.test;

import java.util.concurrent.atomic.AtomicInteger;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.vehicle.minecart.Minecart;
import org.remingtons.midwaymisc.greet.GreetingSystem;

public class GreetGameTests {
	/** Counts greetings between exactly these two carts (other tests run in the same world at the same time). */
	static AtomicInteger countGreetings(Minecart a, Minecart b) {
		AtomicInteger n = new AtomicInteger();
		GreetingSystem.LISTENERS.add((level, x, y) -> {
			if ((x == a && y == b) || (x == b && y == a)) {
				n.incrementAndGet();
			}
		});
		return n;
	}

	@GameTest(maxTicks = 300, structure = "midway_misc_test:track_area", padding = 8, skyAccess = true)
	public void passingCartsGreetOnce(GameTestHelper h) {
		TrackBuilder.floor(h, 0, 90, 4, 6);
		TrackBuilder.eastWest(h, 0, 90, 4, 4);
		TrackBuilder.eastWest(h, 0, 90, 6, 4);
		Minecart east = CartGameTests.riddenCart(h, 2, 4, 0.5, 0);
		Minecart west = CartGameTests.riddenCart(h, 88, 6, -0.5, 0);
		AtomicInteger greetings = countGreetings(east, west);
		h.succeedWhen(() -> {
			h.assertTrue(east.getX() > west.getX() + 15, "carts should be well past each other");
			h.assertTrue(greetings.get() == 1, "expected one greeting, got " + greetings.get());
		});
	}

	@GameTest(maxTicks = 300, structure = "midway_misc_test:track_area", padding = 8, skyAccess = true)
	public void overtakingDoesNotGreet(GameTestHelper h) {
		TrackBuilder.floor(h, 0, 90, 4, 6);
		TrackBuilder.eastWest(h, 0, 90, 4, 4);
		TrackBuilder.eastWest(h, 0, 90, 6, 0);
		Minecart fast = CartGameTests.riddenCart(h, 2, 4, 0.5, 0);
		Minecart slow = CartGameTests.riddenCart(h, 20, 6, 0.25, 0);
		AtomicInteger greetings = countGreetings(fast, slow);
		h.succeedWhen(() -> {
			h.assertTrue(fast.getX() > slow.getX() + 10, "fast cart should have overtaken");
			h.assertTrue(greetings.get() == 0, "overtaking should not greet, got " + greetings.get());
		});
	}
}
