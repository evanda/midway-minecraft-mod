package org.remingtons.midwaymisc.race;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.StringArgument;
import com.mojang.brigadier.context.CommandContext;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.minecart.Minecart;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.remingtons.midwaymisc.bike.DirtBikeEntity;
import org.remingtons.midwaymisc.block.GateBlock;
import org.remingtons.midwaymisc.block.LeaderboardBlockEntity;
import org.remingtons.midwaymisc.config.Configs;
import org.remingtons.midwaymisc.logic.RaceLogic;

/** Server side of racing: gate crossings, runs, the action-bar timer, group countdowns, boards and /race. */
public final class RaceManager {
	public static final String ROADSTER = "roadster";
	public static final String BIKE = "bike";

	private record ActiveRun(String course, String vehicle, RaceLogic.Run run) {
	}

	private record Countdown(String course, String dimension, long goTick, Set<UUID> riders) {
	}

	/** Where a rider's vehicle was last tick, and in which dimension, so a gate is never "crossed" across a portal. */
	private record Last(String dimension, Vec3 pos) {
	}

	/** Called on every finished run. For tests. */
	public interface FinishListener {
		void finished(ServerPlayer player, String course, String vehicle, long ticks);
	}

	public static final List<FinishListener> LISTENERS = new java.util.concurrent.CopyOnWriteArrayList<>();
	private static final Map<UUID, ActiveRun> RUNS = new HashMap<>();
	private static final Map<UUID, Last> LAST = new HashMap<>();
	private static final Map<String, Countdown> COUNTDOWNS = new HashMap<>();

	private RaceManager() {
	}

	/** "roadster", "bike", or null when the player isn't driving a vehicle that can race. */
	public static String vehicleOf(ServerPlayer player) {
		Entity v = player.getVehicle();
		if (v instanceof DirtBikeEntity bike && bike.getControllingPassenger() == player) {
			return BIKE;
		}
		if (v instanceof Minecart cart && cart.getFirstPassenger() == player) {
			return ROADSTER;
		}
		return null;
	}

	public static void tick(ServerLevel level) {
		MinecraftServer server = level.getServer();
		RaceData data = RaceData.get(server);
		String dim = level.dimension().identifier().toString();
		long tick = level.getGameTime();
		long idle = Configs.get().raceIdleTimeoutMinutes * 60L * 20L;
		if (tick % 20 == 0) {
			forgetOffline(server);
		}
		for (ServerPlayer p : level.players()) {
			UUID id = p.getUUID();
			String vehicle = vehicleOf(p);
			ActiveRun ar = RUNS.get(id);
			if (vehicle == null) {
				LAST.remove(id);
				if (ar != null) {
					cancel(p, Component.translatable("midway_misc.race.cancel_off"));
				}
				continue;
			}
			if (ar != null && !ar.vehicle.equals(vehicle)) {
				cancel(p, Component.translatable("midway_misc.race.cancel_vehicle"));
				ar = null;
			}
			Entity v = p.getVehicle();
			Vec3 now = v.position().add(0, 0.4, 0);
			Last last = LAST.put(id, new Last(dim, now));
			Vec3 prev = last != null && last.dimension.equals(dim) ? last.pos : null;
			if (prev != null && prev.distanceToSqr(now) > 1e-8) {
				for (RaceData.Course c : data.courses.values()) {
					if (!c.dimension.equals(dim) || c.gates.isEmpty() || !c.vehicles.allows(vehicle)) {
						continue;
					}
					for (int i = 0; i < c.gates.size(); i++) {
						if (crosses(c.gates.get(i), prev, now)) {
							onGate(level, p, c, i, vehicle, tick);
						}
					}
				}
			}
			ar = RUNS.get(id);
			if (ar != null) {
				RaceData.Course c = data.courses.get(ar.course);
				if (c == null) {
					cancel(p, Component.translatable("midway_misc.race.cancel_removed"));
				} else if (RaceLogic.timedOut(ar.run, tick, idle)) {
					cancel(p, Component.translatable("midway_misc.race.cancel_idle"));
				} else if (tick % 2 == 0) {
					p.sendOverlayMessage(status(p, c, ar, tick));
				}
			}
		}
		tickCountdowns(level, tick);
	}

	/** True if moving from {@code from} to {@code to} passes through the gate's opening the way it faces. */
	public static boolean crosses(RaceData.Gate g, Vec3 from, Vec3 to) {
		Direction facing = Direction.byName(g.facing);
		if (facing == null) {
			facing = Direction.NORTH;
		}
		Vec3 move = to.subtract(from);
		if (move.x * facing.getStepX() + move.z * facing.getStepZ() <= 0) {
			return false; // only counts going the way the gate faces
		}
		AABB box = GateBlock.opening(g.x, g.y, g.z, facing);
		// the gate's middle plane: count the tick whose movement crosses it
		double plane = facing.getAxis() == Direction.Axis.Z ? g.z + 0.5 : g.x + 0.5;
		double a = facing.getAxis() == Direction.Axis.Z ? from.z : from.x;
		double b = facing.getAxis() == Direction.Axis.Z ? to.z : to.x;
		if ((a - plane) * (b - plane) > 0 || a == b) {
			return false;
		}
		double t = (plane - a) / (b - a);
		Vec3 hit = from.add(move.scale(t));
		return box.inflate(0.3, 0.0, 0.3).contains(hit);
	}

	private static void onGate(ServerLevel level, ServerPlayer p, RaceData.Course c, int gate, String vehicle, long tick) {
		UUID id = p.getUUID();
		ActiveRun ar = RUNS.get(id);
		if (ar == null || !ar.course.equals(c.name)) {
			if (gate != 0) {
				return;
			}
			if (ar != null) {
				RUNS.remove(id);
			}
			RUNS.put(id, new ActiveRun(c.name, vehicle, RaceLogic.start(tick, c.gates.size())));
			p.sendSystemMessage(Component.translatable("midway_misc.race.started", c.name).withStyle(ChatFormatting.GREEN));
			return;
		}
		RaceLogic.Result r = RaceLogic.pass(ar.run, gate, c.gates.size(), c.laps, tick);
		switch (r.event()) {
			case CHECKPOINT -> p.sendSystemMessage(Component.translatable("midway_misc.race.checkpoint", r.number(), c.gates.size() - 1,
					RaceLogic.formatTime(r.ticks())));
			case LAP -> p.sendSystemMessage(Component.translatable("midway_misc.race.lap", r.number(), c.laps, RaceLogic.formatTime(r.ticks())));
			case MISSED -> cancel(p, Component.translatable("midway_misc.race.missed", r.number()));
			case FINISHED -> finish(level, p, c, ar, r.ticks());
			default -> {
			}
		}
	}

	private static void finish(ServerLevel level, ServerPlayer p, RaceData.Course c, ActiveRun ar, long ticks) {
		RUNS.remove(p.getUUID());
		RaceData data = RaceData.get(level.getServer());
		boolean hadTime = data.hasTime(c.name, ar.vehicle, p.getUUID().toString());
		boolean best = data.record(c.name, ar.vehicle, p.getUUID().toString(), p.getGameProfile().name(), ticks);
		Component msg = Component.translatable(best ? "midway_misc.race.finished_best" : "midway_misc.race.finished",
				c.name, RaceLogic.formatTime(ticks)).withStyle(best ? ChatFormatting.GOLD : ChatFormatting.AQUA);
		p.sendSystemMessage(msg);
		p.sendOverlayMessage(msg);
		refreshBoards(level.getServer(), c);
		org.remingtons.midwaymisc.help.EventTrigger.fire(p, "finish_race");
		if (best && hadTime) {
			org.remingtons.midwaymisc.help.EventTrigger.fire(p, "beat_best");
		}
		for (FinishListener l : LISTENERS) {
			l.finished(p, c.name, ar.vehicle, ticks);
		}
	}

	private static void cancel(ServerPlayer p, Component why) {
		if (RUNS.remove(p.getUUID()) != null) {
			p.sendSystemMessage(why.copy().withStyle(ChatFormatting.RED));
			p.sendOverlayMessage(why);
		}
	}

	private static Component status(ServerPlayer p, RaceData.Course c, ActiveRun ar, long tick) {
		int checkpoints = c.gates.size() - 1;
		int done = ar.run.next == 0 ? checkpoints : ar.run.next - 1;
		String position = "";
		int rivals = 0;
		int ahead = 0;
		for (Map.Entry<UUID, ActiveRun> e : RUNS.entrySet()) {
			if (e.getValue().course.equals(c.name) && e.getValue().run.startTick == ar.run.startTick && !e.getKey().equals(p.getUUID())) {
				rivals++;
				if (e.getValue().run.progress(c.gates.size()) > ar.run.progress(c.gates.size())) {
					ahead++;
				}
			}
		}
		if (rivals > 0) {
			position = "P" + (ahead + 1) + "/" + (rivals + 1) + "  ";
		}
		return Component.literal(position).append(Component.translatable("midway_misc.race.status", ar.run.lap, c.laps, done, checkpoints,
				RaceLogic.formatTime(tick - ar.run.startTick)));
	}

	// ---- group countdown ----

	public static void startCountdown(ServerLevel level, String course, ServerPlayer starter) {
		RaceData.Course c = RaceData.get(level.getServer()).courses.get(course);
		if (c == null || c.gates.isEmpty()) {
			starter.sendSystemMessage(Component.translatable("midway_misc.race.no_gates", course));
			return;
		}
		if (!c.dimension.equals(level.dimension().identifier().toString())) {
			// the start gate's spot means nothing here: riders at the same numbers in this dimension would get a run they can't finish
			starter.sendSystemMessage(Component.translatable("midway_misc.race.other_dimension", c.name));
			return;
		}
		RaceData.Gate start = c.gates.get(0);
		Direction facing = Direction.byName(start.facing);
		AABB waiting = GateBlock.opening(start.x, start.y, start.z, facing == null ? Direction.NORTH : facing)
				.expandTowards(facing == null ? 0 : -facing.getStepX() * 4.0, 0, facing == null ? 0 : -facing.getStepZ() * 4.0)
				.inflate(0.5);
		Set<UUID> riders = new HashSet<>();
		for (ServerPlayer p : level.players()) {
			String v = vehicleOf(p);
			if (v != null && c.vehicles.allows(v) && waiting.contains(p.getVehicle().position())) {
				riders.add(p.getUUID());
			}
		}
		if (riders.isEmpty()) {
			starter.sendSystemMessage(Component.translatable("midway_misc.race.no_riders"));
			return;
		}
		COUNTDOWNS.put(c.name, new Countdown(c.name, level.dimension().identifier().toString(), level.getGameTime() + 60, riders));
	}

	private static void tickCountdowns(ServerLevel level, long tick) {
		RaceData data = RaceData.get(level.getServer());
		String dim = level.dimension().identifier().toString();
		for (Countdown cd : new ArrayList<>(COUNTDOWNS.values())) {
			// every level ticks this, so each countdown is run (and removed) only by the level it started in
			if (!cd.dimension.equals(dim)) {
				continue;
			}
			RaceData.Course c = data.courses.get(cd.course);
			long left = cd.goTick - tick;
			for (UUID id : cd.riders) {
				ServerPlayer p = level.getServer().getPlayerList().getPlayer(id);
				if (p == null || p.level() != level) {
					continue;
				}
				if (left > 0 && left % 20 == 0) {
					p.sendOverlayMessage(Component.literal(String.valueOf(left / 20)).withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD));
				} else if (left == 0 && c != null) {
					String v = vehicleOf(p);
					if (v != null) {
						RaceLogic.Run run = RaceLogic.start(tick, c.gates.size());
						RUNS.put(id, new ActiveRun(c.name, v, run));
						p.sendOverlayMessage(Component.translatable("midway_misc.race.go").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
					}
				}
			}
			if (left <= 0) {
				COUNTDOWNS.remove(cd.course);
			}
		}
	}

	// ---- course info, boards, removal ----

	/** True if this player may change the course: an operator, or the player who placed its controller. */
	public static boolean mayChange(RaceData.Course c, ServerPlayer p) {
		return CommandPermissionLevels.LEVEL_GAMEMASTERS.check(p.permissions()) || c.ownedBy(p.getUUID().toString());
	}

	/** The same for a command: an operator or the console, or the course's owner running it as a player. */
	private static boolean mayChange(CommandSourceStack source, RaceData.Course c) {
		if (CommandPermissionLevels.LEVEL_GAMEMASTERS.check(source.permissions())) {
			return true;
		}
		ServerPlayer p = source.getPlayer();
		return p != null && c.ownedBy(p.getUUID().toString());
	}

	/** Says who may change the course: its owner by name and operators, or only operators for a course with no owner. */
	public static Component notOwner(RaceData.Course c) {
		return c.owner == null
				? Component.translatable("midway_misc.race.not_owner_ops")
				: Component.translatable("midway_misc.race.not_owner", c.ownerName == null ? "?" : c.ownerName);
	}

	public static void describe(RaceData.Course c, ServerPlayer p) {
		p.sendSystemMessage(Component.translatable("midway_misc.race.describe", c.name, Math.max(0, c.gates.size() - 1), c.laps,
				Component.translatable("midway_misc.race.vehicles." + c.vehicles.name().toLowerCase())));
	}

	public static void linkBoard(ServerLevel level, LeaderboardBlockEntity board, RaceData.Course c) {
		RaceData data = RaceData.get(level.getServer());
		BlockPos pos = board.getBlockPos();
		for (RaceData.Course other : data.courses.values()) {
			other.boards.removeIf(b -> b.x == pos.getX() && b.y == pos.getY() && b.z == pos.getZ());
		}
		c.boards.add(new RaceData.Gate(pos.getX(), pos.getY(), pos.getZ(), level.dimension().identifier().toString()));
		data.save();
		board.set(c.name, boardLines(data, c.name));
	}

	public static List<String> boardLines(RaceData data, String course) {
		List<String> lines = new ArrayList<>();
		lines.add(course);
		int i = 1;
		for (RaceData.Row row : data.top(course, 10)) {
			lines.add(i++ + ". " + row.name() + "  " + RaceLogic.formatTime(row.ticks()) + "  " + row.vehicle());
		}
		return lines;
	}

	public static void refreshBoards(MinecraftServer server, RaceData.Course c) {
		RaceData data = RaceData.get(server);
		List<String> lines = boardLines(data, c.name);
		for (ServerLevel level : server.getAllLevels()) {
			String dim = level.dimension().identifier().toString();
			for (RaceData.Gate b : c.boards) {
				BlockPos pos = new BlockPos(b.x, b.y, b.z);
				if (dim.equals(b.facing) && level.isLoaded(pos) && level.getBlockEntity(pos) instanceof LeaderboardBlockEntity board) {
					board.set(c.name, lines);
				}
			}
		}
	}

	/** Removes the course whose controller was at this spot, if any. Called however the controller goes. */
	public static void removeCourseAt(ServerLevel level, BlockPos pos) {
		RaceData data = RaceData.get(level.getServer());
		data.courseAt(level.dimension().identifier().toString(), pos.getX(), pos.getY(), pos.getZ())
				.ifPresent(c -> removeCourse(level.getServer(), c));
	}

	/** Removes every course whose controller is inside the box (corners included), e.g. before /race place builds over it. */
	public static void removeCoursesIn(ServerLevel level, BlockPos a, BlockPos b) {
		RaceData data = RaceData.get(level.getServer());
		for (RaceData.Course c : new ArrayList<>(data.courses.values())) {
			removeCourseInBox(level, c, a, b);
		}
	}

	/** Removes the course if its controller is inside the box (corners included) in this level. */
	private static void removeCourseInBox(ServerLevel level, RaceData.Course c, BlockPos a, BlockPos b) {
		if (c.dimension.equals(level.dimension().identifier().toString())
				&& c.cx >= Math.min(a.getX(), b.getX()) && c.cx <= Math.max(a.getX(), b.getX())
				&& c.cy >= Math.min(a.getY(), b.getY()) && c.cy <= Math.max(a.getY(), b.getY())
				&& c.cz >= Math.min(a.getZ(), b.getZ()) && c.cz <= Math.max(a.getZ(), b.getZ())) {
			removeCourse(level.getServer(), c);
		}
	}

	/** What a ready-made course rebuilt under the same name, with its controller in the same spot, keeps. */
	public record Kept(Map<String, Map<String, RaceData.Time>> times, List<RaceData.Gate> boards, String owner, String ownerName) {
	}

	/**
	 * The best times, board links and owner of the course called {@code name}, if its controller is at
	 * {@code controller} in this level; otherwise null, and a course built there starts fresh. Read it before the old
	 * course is removed.
	 */
	public static Kept keepable(ServerLevel level, String name, BlockPos controller) {
		RaceData.Course old = RaceData.get(level.getServer()).courses.get(name);
		if (old == null || !old.dimension.equals(level.dimension().identifier().toString())
				|| old.cx != controller.getX() || old.cy != controller.getY() || old.cz != controller.getZ()) {
			return null;
		}
		return new Kept(RaceData.get(level.getServer()).times.get(name), new ArrayList<>(old.boards), old.owner, old.ownerName);
	}

	/** Gives a rebuilt course what {@link #keepable} kept, and shows its times on its boards again. Does nothing for null. */
	public static void restore(MinecraftServer server, RaceData.Course c, Kept kept) {
		if (kept == null) {
			return;
		}
		RaceData data = RaceData.get(server);
		if (kept.times() != null) {
			data.times.put(c.name, kept.times());
		}
		for (RaceData.Gate b : kept.boards()) {
			boolean linked = c.boards.stream().anyMatch(x -> x.x == b.x && x.y == b.y && x.z == b.z && Objects.equals(x.facing, b.facing));
			if (!linked) {
				c.boards.add(b);
			}
		}
		c.owner = kept.owner();
		c.ownerName = kept.ownerName();
		data.save();
		refreshBoards(server, c);
	}

	/**
	 * Forgets a course: its times, its countdown and its links to boards, which go blank. A new course that reuses the
	 * name starts with an empty leaderboard, unless /race place rebuilds it in the same spot (see {@link #keepable}).
	 */
	public static void removeCourse(MinecraftServer server, RaceData.Course c) {
		RaceData data = RaceData.get(server);
		data.removeCourse(c.name);
		COUNTDOWNS.remove(c.name);
		for (ServerLevel level : server.getAllLevels()) {
			String dim = level.dimension().identifier().toString();
			for (RaceData.Gate b : c.boards) {
				BlockPos pos = new BlockPos(b.x, b.y, b.z);
				if (dim.equals(b.facing) && level.isLoaded(pos) && level.getBlockEntity(pos) instanceof LeaderboardBlockEntity board
						&& board.course().equals(c.name)) {
					board.set("", List.of());
				}
			}
		}
		c.boards.clear();
		data.save();
	}

	/** Drops runs and positions of players who have left the server, so they don't count as rivals or linger. */
	private static void forgetOffline(MinecraftServer server) {
		RUNS.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null);
		LAST.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null);
	}

	public static boolean hasRun(UUID player) {
		return RUNS.containsKey(player);
	}

	public static void clearRuntime() {
		RUNS.clear();
		LAST.clear();
		COUNTDOWNS.clear();
	}

	// ---- /race ----

	// course names aren't offered as suggestions: 26.x only allows built-in suggestion types


	public static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("race")
				.then(Commands.literal("list").executes(RaceManager::list))
				.then(Commands.literal("top").then(Commands.argument("course", StringArgument.word()).executes(RaceManager::top)))
				.then(Commands.literal("start").then(Commands.argument("course", StringArgument.word()).executes(ctx -> {
					ServerPlayer p = ctx.getSource().getPlayerOrException();
					startCountdown(p.level(), StringArgument.getString(ctx, "course"), p);
					return 1;
				})))
				// the course owner may change these too; edit() and rename() check
				.then(Commands.literal("laps")
						.then(Commands.argument("course", StringArgument.word())
								.then(Commands.argument("laps", IntegerArgument.integer(1, 10)).executes(ctx -> edit(ctx, c ->
										c.laps = IntegerArgument.getInteger(ctx, "laps"))))))
				.then(Commands.literal("vehicles")
						.then(Commands.argument("course", StringArgument.word())
								.then(Commands.literal("roadster").executes(ctx -> edit(ctx, c -> c.vehicles = RaceData.Vehicles.ROADSTER)))
								.then(Commands.literal("bike").executes(ctx -> edit(ctx, c -> c.vehicles = RaceData.Vehicles.BIKE)))
								.then(Commands.literal("both").executes(ctx -> edit(ctx, c -> c.vehicles = RaceData.Vehicles.BOTH)))))
				.then(Commands.literal("rename")
						.then(Commands.argument("course", StringArgument.word())
								.then(Commands.argument("name", StringArgument.word()).executes(RaceManager::rename))))
				.then(Commands.literal("reset").requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
						.then(Commands.argument("course", StringArgument.word()).executes(ctx -> {
							RaceData data = RaceData.get(ctx.getSource().getServer());
							String course = StringArgument.getString(ctx, "course");
							data.times.remove(course);
							data.save();
							RaceData.Course c = data.courses.get(course);
							if (c != null) {
								refreshBoards(ctx.getSource().getServer(), c);
							}
							ctx.getSource().sendSuccess(() -> Component.translatable("midway_misc.race.reset", course), true);
							return 1;
						})))
				.then(Commands.literal("place").requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
						.then(Commands.literal("bike_park").executes(ctx -> place(ctx, true)))
						.then(Commands.literal("rail_circuit").executes(ctx -> place(ctx, false))))
				.then(Commands.literal("remove").requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
						.then(Commands.argument("player", StringArgument.word())
								.then(Commands.argument("course", StringArgument.word()).executes(RaceManager::removeTime)))));
	}

	private static int place(CommandContext<CommandSourceStack> ctx, boolean bikePark) {
		ServerLevel level = ctx.getSource().getLevel();
		BlockPos origin = BlockPos.containing(ctx.getSource().getPosition());
		RaceData data = RaceData.get(ctx.getSource().getServer());
		String base = bikePark ? "bike_park" : "rail_circuit";
		// the same kind of course, under the name /race place gave it, rebuilt in the same spot keeps its times
		BlockPos ctl = CourseBuilders.controller(origin, bikePark);
		String same = data.courseAt(level.dimension().identifier().toString(), ctl.getX(), ctl.getY(), ctl.getZ())
				.map(old -> old.name)
				.filter(n -> placedName(n, base))
				.orElse(null);
		// any other course built over is replaced: drop it first, so its name is free again
		BlockPos[] area = CourseBuilders.area(origin, bikePark);
		for (RaceData.Course other : new ArrayList<>(data.courses.values())) {
			if (!other.name.equals(same)) {
				removeCourseInBox(level, other, area[0], area[1]);
			}
		}
		String name = same;
		if (name == null) {
			name = base;
			for (int i = 2; data.courses.containsKey(name); i++) {
				name = base + i;
			}
		}
		RaceData.Course c = bikePark ? CourseBuilders.bikePark(level, origin, name) : CourseBuilders.railCircuit(level, origin, name);
		ServerPlayer placer = ctx.getSource().getPlayer();
		if (same == null && placer != null) {
			// the operator who built a new course owns it, as if they had placed the controller
			c.owner = placer.getUUID().toString();
			c.ownerName = placer.getGameProfile().name();
			data.save();
		}
		ctx.getSource().sendSuccess(() -> Component.translatable("midway_misc.race.placed", c.name), true);
		return 1;
	}

	/** True for the names /race place gives: the base name, or the base name and a number. */
	static boolean placedName(String name, String base) {
		if (!name.startsWith(base)) {
			return false;
		}
		String rest = name.substring(base.length());
		return rest.isEmpty() || rest.chars().allMatch(Character::isDigit);
	}

	private static int list(CommandContext<CommandSourceStack> ctx) {
		RaceData data = RaceData.get(ctx.getSource().getServer());
		if (data.courses.isEmpty()) {
			ctx.getSource().sendSuccess(() -> Component.translatable("midway_misc.race.list_empty"), false);
		}
		for (RaceData.Course c : data.courses.values()) {
			ctx.getSource().sendSuccess(() -> Component.translatable("midway_misc.race.describe", c.name, Math.max(0, c.gates.size() - 1), c.laps,
					Component.translatable("midway_misc.race.vehicles." + c.vehicles.name().toLowerCase())), false);
		}
		return data.courses.size();
	}

	private static int top(CommandContext<CommandSourceStack> ctx) {
		RaceData data = RaceData.get(ctx.getSource().getServer());
		String course = StringArgument.getString(ctx, "course");
		List<String> lines = boardLines(data, course);
		if (lines.size() == 1) {
			ctx.getSource().sendSuccess(() -> Component.translatable("midway_misc.race.no_times", course), false);
		}
		for (String line : lines) {
			ctx.getSource().sendSuccess(() -> Component.literal(line), false);
		}
		return lines.size() - 1;
	}

	private static int edit(CommandContext<CommandSourceStack> ctx, java.util.function.Consumer<RaceData.Course> change) {
		RaceData data = RaceData.get(ctx.getSource().getServer());
		RaceData.Course c = data.courses.get(StringArgument.getString(ctx, "course"));
		if (c == null) {
			ctx.getSource().sendFailure(Component.translatable("midway_misc.race.unknown", StringArgument.getString(ctx, "course")));
			return 0;
		}
		if (!mayChange(ctx.getSource(), c)) {
			ctx.getSource().sendFailure(notOwner(c));
			return 0;
		}
		change.accept(c);
		data.save();
		ctx.getSource().sendSuccess(() -> Component.translatable("midway_misc.race.describe", c.name, Math.max(0, c.gates.size() - 1), c.laps,
				Component.translatable("midway_misc.race.vehicles." + c.vehicles.name().toLowerCase())), true);
		return 1;
	}

	private static int rename(CommandContext<CommandSourceStack> ctx) {
		RaceData data = RaceData.get(ctx.getSource().getServer());
		String from = StringArgument.getString(ctx, "course");
		String to = StringArgument.getString(ctx, "name").toLowerCase();
		RaceData.Course c = data.courses.get(from);
		if (c != null && !mayChange(ctx.getSource(), c)) {
			ctx.getSource().sendFailure(notOwner(c));
			return 0;
		}
		if (c == null || data.courses.containsKey(to)) {
			ctx.getSource().sendFailure(Component.translatable("midway_misc.race.rename_failed", from, to));
			return 0;
		}
		data.courses.remove(from);
		c.name = to;
		data.courses.put(to, c);
		var times = data.times.remove(from);
		if (times != null) {
			data.times.put(to, times);
		}
		// runs and a countdown under way carry on under the new name instead of being cancelled as "removed"
		RUNS.replaceAll((id, ar) -> ar.course.equals(from) ? new ActiveRun(to, ar.vehicle, ar.run) : ar);
		Countdown cd = COUNTDOWNS.remove(from);
		if (cd != null) {
			COUNTDOWNS.put(to, new Countdown(to, cd.dimension, cd.goTick, cd.riders));
		}
		data.save();
		refreshBoards(ctx.getSource().getServer(), c);
		ctx.getSource().sendSuccess(() -> Component.translatable("midway_misc.race.renamed", from, to), true);
		return 1;
	}

	private static int removeTime(CommandContext<CommandSourceStack> ctx) {
		RaceData data = RaceData.get(ctx.getSource().getServer());
		String player = StringArgument.getString(ctx, "player");
		String course = StringArgument.getString(ctx, "course");
		int[] removed = {0};
		data.times.getOrDefault(course, Map.of()).values().forEach(byPlayer ->
				byPlayer.values().removeIf(t -> t.name.equalsIgnoreCase(player) && ++removed[0] > 0));
		data.save();
		RaceData.Course c = data.courses.get(course);
		if (c != null) {
			refreshBoards(ctx.getSource().getServer(), c);
		}
		ctx.getSource().sendSuccess(() -> Component.translatable("midway_misc.race.removed", removed[0], player, course), true);
		return removed[0];
	}
}
