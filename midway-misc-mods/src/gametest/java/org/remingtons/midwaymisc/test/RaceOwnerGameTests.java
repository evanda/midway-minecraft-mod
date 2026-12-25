package org.remingtons.midwaymisc.test;

import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.vehicle.minecart.Minecart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.remingtons.midwaymisc.ModContent;
import org.remingtons.midwaymisc.block.LeaderboardBlock;
import org.remingtons.midwaymisc.block.LeaderboardBlockEntity;
import org.remingtons.midwaymisc.race.RaceData;
import org.remingtons.midwaymisc.race.RaceManager;

/** Only the player who placed a course's controller, or an operator, may change the course; anyone may race on it. */
@SuppressWarnings("removal")
public class RaceOwnerGameTests {
	private static final String AREA = "midway_misc_test:track_area";

	/** Places a controller at {@code rel} as {@code owner} would, and returns the course it made. */
	private static RaceData.Course placeAs(GameTestHelper h, BlockPos rel, ServerPlayer owner) {
		BlockPos pos = h.absolutePos(rel);
		h.getLevel().setBlock(pos.below(), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
		BlockState state = ModContent.RACE_CONTROLLER.defaultBlockState();
		h.getLevel().setBlock(pos, state, Block.UPDATE_ALL);
		state.getBlock().setPlacedBy(h.getLevel(), pos, state, owner, new ItemStack(ModContent.RACE_CONTROLLER));
		RaceData.Course c = RaceData.get(h.getLevel().getServer())
				.courseAt(h.getLevel().dimension().identifier().toString(), pos.getX(), pos.getY(), pos.getZ())
				.orElseThrow();
		h.assertTrue(c.ownedBy(owner.getUUID().toString()), "the placer owns the course");
		return c;
	}

	private static void runAs(GameTestHelper h, ServerPlayer p, String command) {
		h.getLevel().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(), command);
	}

	private static void clickWithWand(GameTestHelper h, ServerPlayer p, BlockPos abs) {
		ItemStack wand = new ItemStack(ModContent.COURSE_WAND);
		p.setItemInHand(InteractionHand.MAIN_HAND, wand);
		ModContent.COURSE_WAND.useOn(new UseOnContext(p, InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false)));
	}

	private static void cleanUp(GameTestHelper h, RaceData.Course c, ServerPlayer... players) {
		RaceManager.removeCourse(h.getLevel().getServer(), c);
		for (ServerPlayer p : players) {
			p.stopRiding();
			h.getLevel().getServer().getPlayerList().remove(p);
		}
	}

	@GameTest(maxTicks = 20, structure = AREA, padding = 8, skyAccess = true)
	public void otherPlayerOnFootCantChangeACourse(GameTestHelper h) {
		ServerPlayer owner = h.makeMockServerPlayerInLevel();
		ServerPlayer other = h.makeMockServerPlayerInLevel();
		BlockPos rel = new BlockPos(10, TrackBuilder.Y, 10);
		RaceData.Course c = placeAs(h, rel, owner);
		c.gates.add(new RaceData.Gate(0, 0, 0, "east"));

		h.useBlock(rel, other);
		other.setShiftKeyDown(true);
		h.useBlock(rel, other);
		other.setShiftKeyDown(false);
		h.assertTrue(c.vehicles == RaceData.Vehicles.BOTH && c.laps == 1, "another player's use on foot only shows the course");

		runAs(h, other, "race laps " + c.name + " 5");
		runAs(h, other, "race vehicles " + c.name + " bike");
		runAs(h, other, "race rename " + c.name + " stolen_" + c.cx);
		h.assertTrue(c.laps == 1 && c.vehicles == RaceData.Vehicles.BOTH, "another player's /race laps and vehicles change nothing");
		h.assertFalse(RaceData.get(h.getLevel().getServer()).courses.containsKey("stolen_" + c.cx), "another player can't rename it");

		clickWithWand(h, other, h.absolutePos(rel));
		h.assertTrue(c.gates.size() == 1, "another player's Course Wand can't wipe the gates");

		// a course saved before owners were kept: even the player who placed it can't change it now
		c.owner = null;
		h.useBlock(rel, owner);
		h.assertTrue(c.vehicles == RaceData.Vehicles.BOTH, "a course with no owner is for operators only");
		cleanUp(h, c, owner, other);
		h.succeed();
	}

	@GameTest(maxTicks = 20, structure = AREA, padding = 8, skyAccess = true)
	public void ownerCanChangeTheirCourse(GameTestHelper h) {
		ServerPlayer owner = h.makeMockServerPlayerInLevel();
		BlockPos rel = new BlockPos(30, TrackBuilder.Y, 10);
		RaceData.Course c = placeAs(h, rel, owner);
		h.useBlock(rel, owner);
		h.assertTrue(c.vehicles == RaceData.Vehicles.ROADSTER, "the owner's use cycles the vehicles");
		owner.setShiftKeyDown(true);
		h.useBlock(rel, owner);
		owner.setShiftKeyDown(false);
		h.assertTrue(c.laps == 2, "the owner's sneak-use cycles the laps");

		runAs(h, owner, "race laps " + c.name + " 4");
		runAs(h, owner, "race vehicles " + c.name + " bike");
		h.assertTrue(c.laps == 4 && c.vehicles == RaceData.Vehicles.BIKE, "the owner may use /race laps and vehicles");
		String renamed = "mine_" + c.cx;
		runAs(h, owner, "race rename " + c.name + " " + renamed);
		h.assertTrue(c.name.equals(renamed) && RaceData.get(h.getLevel().getServer()).courses.get(renamed) == c, "the owner may rename it");

		clickWithWand(h, owner, h.absolutePos(rel));
		BlockPos gate = h.absolutePos(rel).east(3);
		h.getLevel().setBlock(gate, ModContent.START_FINISH_GATE.defaultBlockState(), Block.UPDATE_ALL);
		ModContent.COURSE_WAND.useOn(new UseOnContext(owner, InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(gate), Direction.UP, gate, false)));
		h.assertTrue(c.gates.size() == 1, "the owner links gates with the Course Wand");
		cleanUp(h, c, owner);
		h.succeed();
	}

	@GameTest(maxTicks = 20, structure = AREA, padding = 8, skyAccess = true)
	public void operatorCanChangeAnyCourse(GameTestHelper h) {
		ServerPlayer owner = h.makeMockServerPlayerInLevel();
		ServerPlayer op = h.makeMockServerPlayerInLevel();
		BlockPos rel = new BlockPos(50, TrackBuilder.Y, 10);
		RaceData.Course c = placeAs(h, rel, owner);
		var ops = h.getLevel().getServer().getPlayerList();
		ops.op(op.nameAndId(), Optional.of(LevelBasedPermissionSet.GAMEMASTER), Optional.empty());
		try {
			h.useBlock(rel, op);
			h.assertTrue(c.vehicles == RaceData.Vehicles.ROADSTER, "an operator's use cycles the vehicles");
			runAs(h, op, "race laps " + c.name + " 3");
			h.assertTrue(c.laps == 3, "an operator may use /race laps");
			c.owner = null;
			h.useBlock(rel, op);
			h.assertTrue(c.vehicles == RaceData.Vehicles.BIKE, "an operator may change a course with no owner");
		} finally {
			ops.deop(op.nameAndId());
		}
		cleanUp(h, c, owner, op);
		h.succeed();
	}

	/** Clicks a block with a Course Wand that already has this course selected, as a wand passed between players would. */
	private static void clickWithSelectedWand(GameTestHelper h, ServerPlayer p, RaceData.Course c, BlockPos abs) {
		ItemStack wand = new ItemStack(ModContent.COURSE_WAND);
		CompoundTag tag = new CompoundTag();
		tag.putString("course", c.name);
		wand.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
		p.setItemInHand(InteractionHand.MAIN_HAND, wand);
		ModContent.COURSE_WAND.useOn(new UseOnContext(p, InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false)));
	}

	@GameTest(maxTicks = 20, structure = AREA, padding = 8, skyAccess = true)
	public void onlyOwnerOrOperatorLinksALeaderboard(GameTestHelper h) {
		ServerPlayer owner = h.makeMockServerPlayerInLevel();
		ServerPlayer other = h.makeMockServerPlayerInLevel();
		BlockPos rel = new BlockPos(10, TrackBuilder.Y, 20);
		RaceData.Course c = placeAs(h, rel, owner);
		BlockPos boardPos = h.absolutePos(rel).east(3);
		h.getLevel().setBlock(boardPos, ModContent.LEADERBOARD.defaultBlockState().setValue(LeaderboardBlock.FACING, Direction.NORTH),
				Block.UPDATE_ALL);
		LeaderboardBlockEntity board = (LeaderboardBlockEntity) h.getLevel().getBlockEntity(boardPos);

		clickWithSelectedWand(h, other, c, boardPos);
		h.assertTrue(board.course().isEmpty() && c.boards.isEmpty(), "another player can't link a board to the course");

		clickWithSelectedWand(h, owner, c, boardPos);
		h.assertTrue(board.course().equals(c.name) && c.boards.size() == 1, "the owner links the board");

		var ops = h.getLevel().getServer().getPlayerList();
		c.boards.clear();
		board.set("", List.of());
		ops.op(other.nameAndId(), Optional.of(LevelBasedPermissionSet.GAMEMASTER), Optional.empty());
		try {
			clickWithSelectedWand(h, other, c, boardPos);
			h.assertTrue(board.course().equals(c.name) && c.boards.size() == 1, "an operator links the board");
		} finally {
			ops.deop(other.nameAndId());
		}
		cleanUp(h, c, owner, other);
		h.succeed();
	}

	@GameTest(maxTicks = 120, structure = AREA, padding = 8, skyAccess = true)
	public void anyRiderCanStartACountdownFromTheController(GameTestHelper h) {
		ServerPlayer owner = h.makeMockServerPlayerInLevel();
		BlockPos rel = new BlockPos(70, TrackBuilder.Y, 10);
		RaceData.Course c = placeAs(h, rel, owner);
		BlockPos gate = h.absolutePos(new BlockPos(70, TrackBuilder.Y + 1, 20));
		c.gates.add(new RaceData.Gate(gate.getX(), gate.getY(), gate.getZ(), "east"));
		c.gates.add(new RaceData.Gate(gate.getX() + 10, gate.getY(), gate.getZ(), "east"));

		BlockPos wait = gate.offset(-2, -1, 0);
		h.getLevel().setBlock(wait.below(), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
		Minecart cart = EntityTypes.MINECART.create(h.getLevel(), EntitySpawnReason.COMMAND);
		cart.snapTo(wait.getX() + 0.5, wait.getY(), wait.getZ() + 0.5, 0, 0);
		h.getLevel().addFreshEntity(cart);
		ServerPlayer rider = h.makeMockServerPlayerInLevel();
		h.assertTrue(rider.startRiding(cart, false, true), "the rider gets in");

		h.useBlock(rel, rider);
		h.assertTrue(c.laps == 1 && c.vehicles == RaceData.Vehicles.BOTH, "a rider's use doesn't change the course");
		h.runAfterDelay(75, () -> {
			h.assertTrue(RaceManager.hasRun(rider.getUUID()), "a rider who doesn't own the course still starts the countdown");
			cleanUp(h, c, owner, rider);
			cart.discard();
			h.succeed();
		});
	}
}
