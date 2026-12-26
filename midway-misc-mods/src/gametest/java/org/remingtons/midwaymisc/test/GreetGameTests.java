package org.remingtons.midwaymisc.test;

import java.util.concurrent.atomic.AtomicInteger;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.vehicle.minecart.Minecart;
import net.minecraft.world.entity.vehicle.minecart.MinecartChest;
import net.minecraft.world.phys.Vec3;
import org.remingtons.midwaymisc.config.Configs;
import org.remingtons.midwaymisc.greet.GreetingSystem;
import org.remingtons.midwaymisc.look.CartLook;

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

	@GameTest(maxTicks = 40)
	public void onlyRoadstersGreetAndRemovedCartsAreForgotten(GameTestHelper h) {
		TrackBuilder.floor(h, 0, 4, 1, 1);
		TrackBuilder.eastWest(h, 0, 4, 1, 0);
		MinecartChest chest = h.spawn(EntityTypes.CHEST_MINECART, new Vec3(1.5, TrackBuilder.Y + 0.1, 1.5));
		Minecart cart = CartGameTests.cart(h, 3, 1, 0, 0);
		h.assertTrue(CartLook.isRoadster(cart), "a rideable cart is drawn as a roadster");
		h.assertFalse(CartLook.isRoadster(chest), "a chest cart isn't");
		h.assertTrue(CartLook.roadsters(h.getLevel()).contains(cart), "the greeting's list of roadsters should hold the cart");
		h.assertFalse(CartLook.roadsters(h.getLevel()).contains(chest), "but not the chest cart");
		CartLook.greet(chest);
		CartLook.greet(cart);
		h.assertFalse(CartLook.isGreeting(chest), "a chest cart has no headlights to flash");
		h.assertTrue(CartLook.isGreeting(cart), "the roadster greets");
		cart.discard();
		h.succeedWhen(() -> {
			h.assertFalse(CartLook.isGreeting(cart), "a removed cart's greeting should be dropped with its display");
			h.assertFalse(CartLook.isRoadster(cart), "and so should its roadster mark");
			h.assertFalse(CartLook.roadsters(h.getLevel()).contains(cart), "and its place in the greeting's list");
		});
	}

	@SuppressWarnings("removal")
	@GameTest(maxTicks = 60)
	public void onlyTheDriverFlashesWithSpace(GameTestHelper h) {
		Configs.get().twoSeats = true;
		TrackBuilder.floor(h, 0, 4, 1, 1);
		TrackBuilder.eastWest(h, 0, 4, 1, 0);
		Minecart cart = CartGameTests.cart(h, 2, 1, 0, 0);
		ServerPlayer driver = h.makeMockServerPlayerInLevel();
		ServerPlayer passenger = h.makeMockServerPlayerInLevel();
		h.assertTrue(driver.startRiding(cart, false, true), "the driver gets in");
		h.assertTrue(passenger.startRiding(cart, false, true), "the passenger gets in");
		h.assertTrue(cart.getFirstPassenger() == driver, "the first rider drives");
		Input jump = new Input(false, false, false, false, true, false, false);
		passenger.setLastClientInput(jump);
		h.runAfterDelay(5, () -> {
			h.assertFalse(CartLook.isGreeting(cart), "a passenger's Space shouldn't flash the headlights");
			passenger.setLastClientInput(Input.EMPTY);
			driver.setLastClientInput(jump);
			h.runAfterDelay(3, () -> {
				h.assertTrue(CartLook.isGreeting(cart), "the driver's Space flashes the headlights");
				driver.setLastClientInput(Input.EMPTY);
				driver.stopRiding();
				passenger.stopRiding();
				h.getLevel().getServer().getPlayerList().remove(driver);
				h.getLevel().getServer().getPlayerList().remove(passenger);
				h.succeed();
			});
		});
	}
}
