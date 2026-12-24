package org.remingtons.midwaymisc.test;

import java.util.List;
import java.util.Set;
import eu.pb4.polymer.virtualentity.api.ElementHolder;
import eu.pb4.polymer.virtualentity.api.attachment.HolderAttachment;
import eu.pb4.polymer.virtualentity.impl.HolderAttachmentHolder;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.vehicle.minecart.Minecart;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.remingtons.midwaymisc.ModContent;
import org.remingtons.midwaymisc.bike.DirtBikeEntity;
import org.remingtons.midwaymisc.block.JumpRampBlock;
import org.remingtons.midwaymisc.block.LeaderboardBlock;
import org.remingtons.midwaymisc.block.LeaderboardBlockEntity;
import org.remingtons.midwaymisc.look.BikeLook;
import org.remingtons.midwaymisc.look.CartLook;
import org.remingtons.midwaymisc.race.RaceData;
import org.remingtons.midwaymisc.race.RaceManager;

/** /race rename, reset and remove; gate crossings; the jump-ramp kick; and displays that go with their vehicle. */
public class RaceToolsGameTests {
	private static final String AREA = "midway_misc_test:track_area";

	/** A course with two saved times (Racer and Other) and a linked board two blocks east of {@code rel}. */
	private static RaceData.Course timedCourse(GameTestHelper h, String name, BlockPos rel) {
		RaceData data = RaceData.get(h.getLevel().getServer());
		BlockPos ctl = h.absolutePos(rel);
		RaceData.Course c = new RaceData.Course();
		c.name = name;
		c.dimension = h.getLevel().dimension().identifier().toString();
		c.cx = ctl.getX();
		c.cy = ctl.getY();
		c.cz = ctl.getZ();
		data.courses.put(name, c);
		data.record(name, RaceManager.ROADSTER, "00000000-0000-0000-0000-00000000000a", "Racer", 400);
		data.record(name, RaceManager.BIKE, "00000000-0000-0000-0000-00000000000b", "Other", 500);
		BlockPos boardPos = ctl.east(2);
		h.getLevel().setBlock(boardPos, ModContent.LEADERBOARD.defaultBlockState().setValue(LeaderboardBlock.FACING, Direction.NORTH),
				Block.UPDATE_ALL);
		RaceManager.linkBoard(h.getLevel(), board(h, rel), c);
		return c;
	}

	private static LeaderboardBlockEntity board(GameTestHelper h, BlockPos rel) {
		if (h.getLevel().getBlockEntity(h.absolutePos(rel).east(2)) instanceof LeaderboardBlockEntity board) {
			return board;
		}
		throw new AssertionError("no leaderboard next to the course");
	}

	private static void op(GameTestHelper h, String command) {
		h.getLevel().getServer().getCommands().performPrefixedCommand(
				h.getLevel().getServer().createCommandSourceStack(h.getLevel()).withSuppressedOutput(), command);
	}

	@GameTest(maxTicks = 20, structure = AREA, padding = 8, skyAccess = true)
	public void renameKeepsTimesAndBoards(GameTestHelper h) {
		BlockPos rel = new BlockPos(10, TrackBuilder.Y, 10);
		String from = "old_" + h.absolutePos(BlockPos.ZERO).getX();
		String to = "new_" + h.absolutePos(BlockPos.ZERO).getX();
		String taken = "taken_" + h.absolutePos(BlockPos.ZERO).getX();
		RaceData.Course c = timedCourse(h, from, rel);
		RaceData data = RaceData.get(h.getLevel().getServer());
		RaceData.Course other = new RaceData.Course();
		other.name = taken;
		other.dimension = c.dimension;
		data.courses.put(taken, other);

		op(h, "race rename " + from + " " + taken);
		h.assertTrue(data.courses.get(from) == c && data.courses.get(taken) == other, "renaming onto another course's name fails");

		op(h, "race rename " + from + " " + to);
		h.assertTrue(data.courses.get(to) == c && c.name.equals(to) && !data.courses.containsKey(from), "the course has its new name");
		h.assertTrue(data.top(to, 10).size() == 2 && data.top(from, 10).isEmpty(), "its times moved with it");
		h.assertTrue(board(h, rel).course().equals(to) && board(h, rel).lines().get(0).equals(to), "its board shows the new name");
		RaceManager.removeCourse(h.getLevel().getServer(), c);
		data.courses.remove(taken);
		h.succeed();
	}

	@GameTest(maxTicks = 20, structure = AREA, padding = 8, skyAccess = true)
	public void resetClearsEveryTime(GameTestHelper h) {
		BlockPos rel = new BlockPos(30, TrackBuilder.Y, 10);
		String name = "reset_" + h.absolutePos(BlockPos.ZERO).getX();
		RaceData.Course c = timedCourse(h, name, rel);
		op(h, "race reset " + name);
		RaceData data = RaceData.get(h.getLevel().getServer());
		h.assertTrue(data.top(name, 10).isEmpty(), "every time on the course is gone");
		h.assertTrue(data.courses.get(name) == c, "the course itself stays");
		h.assertTrue(board(h, rel).lines().equals(List.of(name)), "its board shows only the name");
		RaceManager.removeCourse(h.getLevel().getServer(), c);
		h.succeed();
	}

	@GameTest(maxTicks = 20, structure = AREA, padding = 8, skyAccess = true)
	public void removeDropsOnePlayersTime(GameTestHelper h) {
		BlockPos rel = new BlockPos(50, TrackBuilder.Y, 10);
		String name = "remove_" + h.absolutePos(BlockPos.ZERO).getX();
		RaceData.Course c = timedCourse(h, name, rel);
		op(h, "race remove racer " + name);
		List<RaceData.Row> left = RaceData.get(h.getLevel().getServer()).top(name, 10);
		h.assertTrue(left.size() == 1 && left.get(0).name().equals("Other"), "only Racer's time is gone (names match in any case)");
		h.assertTrue(board(h, rel).lines().size() == 2, "the board shows the one time left");
		RaceManager.removeCourse(h.getLevel().getServer(), c);
		h.succeed();
	}

	@GameTest(maxTicks = 20, structure = AREA, padding = 8, skyAccess = true)
	public void gateCountsOnlyThroughItsOpeningTheWayItFaces(GameTestHelper h) {
		RaceData.Gate east = new RaceData.Gate(10, 64, 10, "east");
		h.assertTrue(RaceManager.crosses(east, new Vec3(10.2, 64.4, 10.5), new Vec3(10.8, 64.4, 10.5)), "straight through, eastward");
		h.assertTrue(RaceManager.crosses(east, new Vec3(10.2, 63.4, 11.9), new Vec3(10.8, 63.4, 11.9)),
				"through the edge of the opening, a block low (a cart on the rail under the gate)");
		h.assertFalse(RaceManager.crosses(east, new Vec3(10.8, 64.4, 10.5), new Vec3(10.2, 64.4, 10.5)), "the wrong way");
		h.assertFalse(RaceManager.crosses(east, new Vec3(10.6, 64.4, 10.5), new Vec3(10.9, 64.4, 10.5)), "moving but not crossing the middle");
		h.assertFalse(RaceManager.crosses(east, new Vec3(10.2, 64.4, 13.5), new Vec3(10.8, 64.4, 13.5)), "beside the opening");
		h.assertFalse(RaceManager.crosses(east, new Vec3(10.2, 67.5, 10.5), new Vec3(10.8, 67.5, 10.5)), "above the opening");
		RaceData.Gate north = new RaceData.Gate(10, 64, 10, "north");
		h.assertTrue(RaceManager.crosses(north, new Vec3(10.5, 64.4, 10.8), new Vec3(10.5, 64.4, 10.2)), "a north gate, northward");
		h.assertFalse(RaceManager.crosses(north, new Vec3(10.5, 64.4, 10.2), new Vec3(10.5, 64.4, 10.8)), "a north gate, southward");
		h.succeed();
	}

	@GameTest(maxTicks = 20, structure = AREA, padding = 8, skyAccess = true)
	public void rampKicksAFastBikeUpward(GameTestHelper h) {
		TrackBuilder.floor(h, 0, 6, 0, 6);
		BlockPos ramp = h.absolutePos(new BlockPos(3, TrackBuilder.Y, 3));
		BlockState east = ModContent.JUMP_RAMP.defaultBlockState().setValue(JumpRampBlock.FACING, Direction.EAST);
		h.getLevel().setBlock(ramp, east, Block.UPDATE_ALL);
		DirtBikeEntity bike = h.spawn(ModContent.DIRT_BIKE, new Vec3(1.5, TrackBuilder.Y, 1.5));

		bike.setDeltaMovement(0.2, 0, 0); // 4 blocks/second: too slow
		east.getBlock().stepOn(h.getLevel(), ramp, east, bike);
		h.assertTrue(bike.canRampKick() && bike.getDeltaMovement().y == 0, "a slow bike isn't kicked");

		bike.setDeltaMovement(-0.5, 0, 0); // fast, but riding down the ramp's back
		east.getBlock().stepOn(h.getLevel(), ramp, east, bike);
		h.assertTrue(bike.canRampKick(), "a bike going the wrong way isn't kicked");

		bike.setDeltaMovement(0.5, 0, 0); // 10 blocks/second up the ramp
		east.getBlock().stepOn(h.getLevel(), ramp, east, bike);
		Vec3 v = bike.getDeltaMovement();
		h.assertTrue(Math.abs(v.y - JumpRampBlock.kick(10.0)) < 1e-6 && Math.abs(v.x - 0.5) < 1e-6,
				"a fast bike goes up, keeping its speed: " + v);
		h.assertFalse(bike.canRampKick(), "one kick per jump");
		bike.discard();
		h.succeed();
	}

	/** The display holder of the given kind attached to an entity, or null. */
	private static ElementHolder look(Entity e, Class<? extends ElementHolder> kind) {
		for (HolderAttachment a : ((HolderAttachmentHolder) e).polymerVE$getHolders()) {
			if (kind.isInstance(a.holder())) {
				return a.holder();
			}
		}
		return null;
	}

	/** A watcher sees the vehicle's display; once the vehicle is gone, nobody does. */
	@SuppressWarnings("removal")
	private static void displayGoesWithIt(GameTestHelper h, Entity vehicle, Class<? extends ElementHolder> kind) {
		ServerPlayer watcher = h.makeMockServerPlayerInLevel();
		watcher.teleportTo(h.getLevel(), vehicle.getX() + 3, vehicle.getY(), vehicle.getZ(), Set.of(), 0, 0, false);
		h.runAfterDelay(20, () -> {
			ElementHolder look = look(vehicle, kind);
			h.assertTrue(look != null, "the vehicle has its display");
			h.assertTrue(look.getWatchingPlayers().contains(watcher.connection), "a player nearby sees the display");
			vehicle.discard();
			h.runAfterDelay(5, () -> {
				h.assertTrue(look.getWatchingPlayers().isEmpty(), "nobody still sees the display of a removed vehicle");
				h.getLevel().getServer().getPlayerList().remove(watcher);
				h.succeed();
			});
		});
	}

	@GameTest(maxTicks = 60, structure = AREA, padding = 8, skyAccess = true)
	public void removedCartLeavesNoDisplay(GameTestHelper h) {
		TrackBuilder.floor(h, 0, 6, 0, 6);
		Minecart cart = h.spawn(EntityTypes.MINECART, new Vec3(3.5, TrackBuilder.Y, 3.5));
		displayGoesWithIt(h, cart, CartLook.class);
	}

	@GameTest(maxTicks = 60, structure = AREA, padding = 8, skyAccess = true)
	public void removedBikeLeavesNoDisplay(GameTestHelper h) {
		TrackBuilder.floor(h, 0, 6, 0, 6);
		DirtBikeEntity bike = h.spawn(ModContent.DIRT_BIKE, new Vec3(3.5, TrackBuilder.Y, 3.5));
		displayGoesWithIt(h, bike, BikeLook.class);
	}
}
