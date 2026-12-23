package org.remingtons.ligandlab.chem;

/**
 * Growing: dissolve with heat, then grow while cooling. Slow cooling (an insulated vessel) can reach flawless;
 * fast cooling stops at medium; two metals in one vessel give a cloudy, impure crystal that stops at small.
 */
public final class CrystalGrowth {
	public static final String[] STAGES = {"seed", "small", "medium", "large", "flawless"};
	public static final int SEED = 0, SMALL = 1, MEDIUM = 2, LARGE = 3, FLAWLESS = 4;
	/** Heated this long (ticks) to dissolve the salt fully. */
	public static final int DISSOLVE_TICKS = 600;

	private CrystalGrowth() {
	}

	public static int maxStage(boolean slowCooling, boolean impure) {
		if (impure) {
			return SMALL;
		}
		return slowCooling ? FLAWLESS : MEDIUM;
	}

	/** Stage reached after {@code ticks} of cooling, {@code ticksPerStage} per stage, capped. */
	public static int stageAfter(long ticks, int ticksPerStage, int maxStage) {
		return (int) Math.min(maxStage, ticks / Math.max(1, ticksPerStage));
	}

	/** Fast cooling makes many small crystals: how many clusters a harvest gives. */
	public static int harvestCount(int stage, boolean slowCooling) {
		return slowCooling ? 1 : (stage <= SMALL ? 3 : 2);
	}
}
