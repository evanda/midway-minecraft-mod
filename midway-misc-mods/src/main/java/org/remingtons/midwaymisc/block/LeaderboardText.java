package org.remingtons.midwaymisc.block;

import eu.pb4.polymer.virtualentity.api.ElementHolder;
import eu.pb4.polymer.virtualentity.api.elements.TextDisplayElement;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Brightness;
import net.minecraft.world.entity.Display;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** The leaderboard's text, drawn by a text display entity in front of the board so plain games can read it. */
public class LeaderboardText extends ElementHolder {
	/** Font height in pixels and the average width of a character, used to fit the text to the board. */
	private static final float LINE_PX = 10F;
	private static final float CHAR_PX = 6F;
	private static final int MAX_LINES = 11;

	private final ServerLevel level;
	private final BlockPos pos;
	private final TextDisplayElement text = new TextDisplayElement();
	private List<String> shown;

	public LeaderboardText(ServerLevel level, BlockPos pos, Direction facing) {
		this.level = level;
		this.pos = pos;
		text.setBackground(0);
		text.setShadow(false);
		text.setLineWidth(400);
		text.setBrightness(new Brightness(15, 15));
		text.setBillboardMode(Display.BillboardConstraints.FIXED);
		// the board is 2 x 2 blocks centered above its block; its face is 2 px in front of the wall behind it
		Vector3f out = new Vector3f(facing.getStepX(), 0, facing.getStepZ());
		Vector3f center = new Vector3f(0, 0.5F, 0).add(out.mul(0.5F - 2F / 16F - 0.01F));
		text.setTranslation(center);
		text.setLeftRotation(new Quaternionf().rotateY((float) Math.toRadians(-facing.toYRot())));
		// made while the chunk loads, so the text is read from the block entity on the first tick, not here
		text.setText(render(List.of()));
		addElement(text);
	}

	@Override
	protected void onTick() {
		if (shown == null || level.getGameTime() % 10 == 0) {
			refresh();
		}
	}

	private void refresh() {
		List<String> lines = level.getBlockEntity(pos) instanceof LeaderboardBlockEntity be ? be.lines() : List.of();
		if (lines.equals(shown)) {
			return;
		}
		shown = lines;
		text.setText(render(lines));
		text.setScale(new Vector3f(scaleFor(lines)));
		// text displays grow upward from their origin; drop the origin so the block of text is centered on the board
		int n = Math.max(1, Math.min(lines.size(), MAX_LINES));
		Vector3f t = new Vector3f(text.getTranslation());
		t.y = 0.5F - n * LINE_PX / 2F / 40F * scaleFor(lines);
		text.setTranslation(t);
		text.tick();
	}

	static Component render(List<String> lines) {
		if (lines.isEmpty()) {
			return Component.translatable("midway_misc.board.empty").withStyle(ChatFormatting.GRAY);
		}
		MutableComponent out = Component.empty();
		int n = Math.min(lines.size(), MAX_LINES);
		for (int i = 0; i < n; i++) {
			if (i > 0) {
				out.append("\n");
			}
			out.append(Component.literal(lines.get(i)).withStyle(i == 0 ? ChatFormatting.YELLOW : ChatFormatting.WHITE));
		}
		return out;
	}

	/** Text displays draw 40 px of text per block at scale 1. Fit the widest line and all lines inside 1.5 x 1.6 blocks. */
	static float scaleFor(List<String> lines) {
		int n = Math.max(1, Math.min(lines.size(), MAX_LINES));
		// an empty board shows a one-line hint about as long as "Link with a Course Wand"
		int widest = lines.isEmpty() ? 24 : 8;
		for (int i = 0; i < Math.min(lines.size(), MAX_LINES); i++) {
			widest = Math.max(widest, lines.get(i).length());
		}
		float byWidth = 1.5F * 40F / (widest * CHAR_PX);
		float byHeight = 1.6F * 40F / (n * LINE_PX);
		return Math.min(1.2F, Math.min(byWidth, byHeight));
	}
}
