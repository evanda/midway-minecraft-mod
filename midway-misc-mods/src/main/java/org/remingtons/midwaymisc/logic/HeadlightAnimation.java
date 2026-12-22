package org.remingtons.midwaymisc.logic;

/** Pop-up headlight greeting: raise, flash twice, hold, lower. Times in ticks. */
public final class HeadlightAnimation {
	public static final int RAISE_END = 6;
	public static final int FLASH1_END = 10;
	public static final int GAP_END = 13;
	public static final int FLASH2_END = 17;
	public static final int HOLD_END = 21;
	public static final int LOWER_END = 27;

	/** angle: 0 closed, 1 fully open. */
	public record Frame(float angle, boolean lit, boolean done) {
	}

	private HeadlightAnimation() {
	}

	public static Frame at(double t) {
		if (t < 0) {
			return new Frame(0f, false, false);
		}
		if (t < RAISE_END) {
			return new Frame(ease((float) (t / RAISE_END)), false, false);
		}
		if (t < FLASH1_END) {
			return new Frame(1f, true, false);
		}
		if (t < GAP_END) {
			return new Frame(1f, false, false);
		}
		if (t < FLASH2_END) {
			return new Frame(1f, true, false);
		}
		if (t < HOLD_END) {
			return new Frame(1f, false, false);
		}
		if (t < LOWER_END) {
			return new Frame(1f - ease((float) ((t - HOLD_END) / (LOWER_END - HOLD_END))), false, false);
		}
		return new Frame(0f, false, true);
	}

	static float ease(float x) {
		float c = Math.max(0f, Math.min(1f, x));
		return c * c * (3f - 2f * c);
	}
}
