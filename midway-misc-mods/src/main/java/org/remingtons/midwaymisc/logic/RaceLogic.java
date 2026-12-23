package org.remingtons.midwaymisc.logic;

/**
 * Race rules, pure. A course has {@code gateCount} gates: gate 0 is the start/finish, gates 1..n-1 are checkpoints
 * in order. A run starts by crossing gate 0, passes every checkpoint in order, and crosses gate 0 again to end a lap.
 */
public final class RaceLogic {
	public static final double TICKS = 20.0;

	public enum Event {
		/** Nothing to report (for example, the previous gate crossed again). */
		NONE,
		STARTED,
		CHECKPOINT,
		/** A gate was crossed out of order; {@link Result#number} is the gate that was expected. The run is void. */
		MISSED,
		LAP,
		FINISHED
	}

	/** {@code number}: checkpoint or lap number, or the missed gate. {@code ticks}: run time so far. */
	public record Result(Event event, int number, long ticks) {
		static final Result NONE = new Result(Event.NONE, 0, 0);
	}

	/** One rider's progress on one course. */
	public static final class Run {
		public final long startTick;
		public int lap = 1;
		/** The gate that must come next. */
		public int next;
		public long lastProgressTick;

		public Run(long startTick, int gateCount) {
			this.startTick = startTick;
			this.next = gateCount > 1 ? 1 : 0;
			this.lastProgressTick = startTick;
		}

		/** For ordering riders in a group race: higher is further along. */
		public int progress(int gateCount) {
			int done = next == 0 ? gateCount - 1 : next - 1;
			return (lap - 1) * gateCount + done;
		}
	}

	private RaceLogic() {
	}

	/** A new run for a rider crossing gate 0 with no run going. */
	public static Run start(long tick, int gateCount) {
		return new Run(tick, gateCount);
	}

	/** The rider crossed {@code gate} at {@code tick}. Updates {@code run} and says what happened. */
	public static Result pass(Run run, int gate, int gateCount, int laps, long tick) {
		long elapsed = tick - run.startTick;
		if (gate == run.next) {
			run.lastProgressTick = tick;
			if (gate == 0) {
				if (run.lap >= laps) {
					return new Result(Event.FINISHED, run.lap, elapsed);
				}
				run.lap++;
				run.next = gateCount > 1 ? 1 : 0;
				return new Result(Event.LAP, run.lap, elapsed);
			}
			run.next = gate + 1 >= gateCount ? 0 : gate + 1;
			return new Result(Event.CHECKPOINT, gate, elapsed);
		}
		int previous = run.next == 0 ? gateCount - 1 : run.next - 1;
		if (gate == previous) {
			return Result.NONE;
		}
		if (gate == 0 && run.next == 1 && run.lap == 1 && elapsed < TICKS) {
			// still rolling through the start gate
			return Result.NONE;
		}
		return new Result(Event.MISSED, run.next, elapsed);
	}

	public static boolean timedOut(Run run, long tick, long idleTicks) {
		return tick - run.lastProgressTick > idleTicks;
	}

	/** Seconds with hundredths, like 83.07 or 1:23.07. */
	public static String formatTime(long ticks) {
		long hundredths = Math.round(ticks * 100.0 / TICKS);
		long minutes = hundredths / 6000;
		long rest = hundredths % 6000;
		String seconds = String.format("%d.%02d", rest / 100, rest % 100);
		if (minutes == 0) {
			return seconds;
		}
		return minutes + ":" + (rest / 100 < 10 ? "0" : "") + seconds;
	}
}
