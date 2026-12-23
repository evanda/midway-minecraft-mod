package org.remingtons.midwaymisc.test;

import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.vehicle.minecart.Minecart;
import net.minecraft.world.level.block.state.properties.RailShape;
import org.remingtons.midwaymisc.race.RaceData;
import org.remingtons.midwaymisc.race.RaceManager;

public class RaceGameTests {
	/** A 31 x 9 loop: east along z=0, south at x=30, west along z=8, north at x=0. */
	static void loop(GameTestHelper h) {
		TrackBuilder.floor(h, 0, 30, 0, 8);
		TrackBuilder.eastWest(h, 1, 29, 0, 3);
		TrackBuilder.eastWest(h, 1, 29, 8, 3);
		for (int z = 1; z <= 7; z++) {
			TrackBuilder.rail(h, 30, z, RailShape.NORTH_SOUTH);
			TrackBuilder.rail(h, 0, z, RailShape.NORTH_SOUTH);
		}
		TrackBuilder.rail(h, 30, 0, RailShape.SOUTH_WEST);
		TrackBuilder.rail(h, 30, 8, RailShape.NORTH_WEST);
		TrackBuilder.rail(h, 0, 8, RailShape.NORTH_EAST);
		TrackBuilder.rail(h, 0, 0, RailShape.SOUTH_EAST);
	}

	static RaceData.Gate gate(GameTestHelper h, int x, int z, String facing) {
		BlockPos p = h.absolutePos(new BlockPos(x, TrackBuilder.Y + 1, z));
		return new RaceData.Gate(p.getX(), p.getY(), p.getZ(), facing);
	}

	static RaceData.Course course(GameTestHelper h, String name, List<RaceData.Gate> gates) {
		RaceData data = RaceData.get(h.getLevel().getServer());
		RaceData.Course c = new RaceData.Course();
		c.name = name;
		c.dimension = h.getLevel().dimension().identifier().toString();
		BlockPos ctl = h.absolutePos(new BlockPos(15, TrackBuilder.Y, 4));
		c.cx = ctl.getX();
		c.cy = ctl.getY();
		c.cz = ctl.getZ();
		c.gates.addAll(gates);
		data.courses.put(name, c);
		return c;
	}

	@SuppressWarnings("removal")
	static ServerPlayer riderOn(GameTestHelper h, Minecart cart) {
		ServerPlayer p = h.makeMockServerPlayerInLevel();
		p.startRiding(cart);
		return p;
	}

	@GameTest(maxTicks = 400, structure = "midway_misc_test:track_area", padding = 8, skyAccess = true)
	public void lapOfALoopIsTimed(GameTestHelper h) {
		loop(h);
		String name = "loop_" + h.absolutePos(BlockPos.ZERO).getX();
		course(h, name, List.of(gate(h, 10, 0, "east"), gate(h, 20, 8, "west")));
		Minecart cart = CartGameTests.cart(h, 3, 0, 0.5, 0);
		ServerPlayer p = riderOn(h, cart);
		AtomicLong time = new AtomicLong(-1);
		RaceManager.LISTENERS.add((player, course, vehicle, ticks) -> {
			if (player == p && course.equals(name)) {
				time.set(ticks);
			}
		});
		h.succeedWhen(() -> {
			h.assertTrue(time.get() > 0, "the lap should finish");
			double seconds = time.get() / 20.0;
			h.assertTrue(seconds > 2 && seconds < 12, "lap time " + seconds + " s looks wrong for a 76-block loop");
			RaceData data = RaceData.get(h.getLevel().getServer());
			h.assertTrue(!data.top(name, 10).isEmpty(), "the time should be saved");
			h.assertTrue(data.top(name, 10).get(0).vehicle().equals("roadster"), "saved as a roadster time");
			p.stopRiding();
			h.getLevel().getServer().getPlayerList().remove(p);
		});
	}

	@GameTest(maxTicks = 300, structure = "midway_misc_test:track_area", padding = 8, skyAccess = true)
	public void skippingACheckpointVoidsTheRun(GameTestHelper h) {
		loop(h);
		String name = "skip_" + h.absolutePos(BlockPos.ZERO).getX();
		// checkpoint 1 is on the north-going side, checkpoint 2 on the west-going side: the cart meets 2 first
		course(h, name, List.of(gate(h, 10, 0, "east"), gate(h, 0, 4, "north"), gate(h, 20, 8, "west")));
		Minecart cart = CartGameTests.cart(h, 3, 0, 0.5, 0);
		ServerPlayer p = riderOn(h, cart);
		boolean[] started = {false};
		h.onEachTick(() -> started[0] |= RaceManager.hasRun(p.getUUID()));
		h.succeedWhen(() -> {
			h.assertTrue(started[0], "the run should start at the start gate");
			h.assertTrue(cart.getX() < h.absolutePos(new BlockPos(15, 0, 0)).getX()
					&& cart.getZ() > h.absolutePos(new BlockPos(0, 0, 6)).getZ(), "cart should be past checkpoint 2");
			h.assertFalse(RaceManager.hasRun(p.getUUID()), "the run should be cancelled after the missed checkpoint");
			p.stopRiding();
			h.getLevel().getServer().getPlayerList().remove(p);
		});
	}
}
