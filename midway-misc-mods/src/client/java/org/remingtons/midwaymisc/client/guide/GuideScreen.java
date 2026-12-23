package org.remingtons.midwaymisc.client.guide;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.remingtons.midwaymisc.client.guide.GuideBook.Chapter;
import org.remingtons.midwaymisc.client.guide.GuideBook.Page;

/** The Midway Misc Guide: a contents page, then each chapter's pages. Arrow keys turn pages too. */
public final class GuideScreen extends Screen {
	static final int W = 280, H = 196;
	private static final int PAPER = 0xFFF3E9D2, EDGE = 0xFF8A6A3C, INK = 0xFF3A2E22, HEADING = 0xFF7A3A12;
	private final List<Chapter> chapters;
	/** -1 is the contents page. */
	private int chapter = -1;
	private int page;

	public GuideScreen() {
		super(Component.translatable("item.midway_misc.guide"));
		this.chapters = GuideBook.load();
	}

	public int chapterIndex() {
		return chapter;
	}

	public int pageIndex() {
		return page;
	}

	public List<Chapter> chapters() {
		return chapters;
	}

	private int left() {
		return (width - W) / 2;
	}

	private int top() {
		return (height - H) / 2;
	}

	@Override
	protected void init() {
		int x = left(), y = top();
		if (chapter < 0) {
			int row = 0;
			for (int i = 0; i < chapters.size(); i++) {
				int idx = i;
				Chapter c = chapters.get(i);
				int col = row % 2;
				addRenderableWidget(Button.builder(Component.literal(c.title()), b -> open(idx, 0))
						.bounds(x + 36 + col * 126, y + 52 + (row / 2) * 24, 104, 20).build());
				row++;
			}
		} else {
			addRenderableWidget(Button.builder(Component.literal("<"), b -> turn(-1)).bounds(x + 10, y + H - 26, 20, 20).build());
			addRenderableWidget(Button.builder(Component.literal(">"), b -> turn(1)).bounds(x + W - 30, y + H - 26, 20, 20).build());
			addRenderableWidget(Button.builder(Component.translatable("midway_misc.guide.contents"), b -> open(-1, 0))
					.bounds(x + W / 2 - 40, y + H - 26, 80, 20).build());
		}
	}

	public void open(int chapter, int page) {
		this.chapter = chapter;
		this.page = page;
		rebuildWidgets();
	}

	public void turn(int dir) {
		if (chapter < 0) {
			return;
		}
		int next = page + dir;
		Chapter c = chapters.get(chapter);
		if (next >= c.pages().size()) {
			if (chapter + 1 < chapters.size()) {
				open(chapter + 1, 0);
			}
			return;
		}
		if (next < 0) {
			if (chapter > 0) {
				open(chapter - 1, chapters.get(chapter - 1).pages().size() - 1);
			} else {
				open(-1, 0);
			}
			return;
		}
		open(chapter, next);
	}

	@Override
	public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
		if (event.key() == 262) { // right arrow
			turn(1);
			return true;
		}
		if (event.key() == 263) { // left arrow
			turn(-1);
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		int x = left(), y = top();
		g.fill(x - 2, y - 2, x + W + 2, y + H + 2, EDGE);
		g.fill(x, y, x + W, y + H, PAPER);
		if (chapter < 0) {
			Component t = Component.translatable("item.midway_misc.guide");
			Component intro = Component.translatable("midway_misc.guide.intro");
			g.text(font, t, x + (W - font.width(t)) / 2, y + 12, HEADING, false);
			g.text(font, intro, x + (W - font.width(intro)) / 2, y + 28, INK, false);
			for (int i = 0; i < chapters.size(); i++) {
				// each chapter's icon beside its button
				int col = i % 2;
				g.item(chapters.get(i).icon(), x + 16 + col * 126, y + 54 + (i / 2) * 24);
			}
		} else {
			Chapter c = chapters.get(chapter);
			Page p = c.pages().get(page);
			g.text(font, c.title(), x + 12, y + 10, EDGE, false);
			String num = (page + 1) + "/" + c.pages().size();
			g.text(font, num, x + W - 12 - font.width(num), y + 10, EDGE, false);
			g.text(font, p.heading(), x + 12, y + 24, HEADING, false);
			int ty = y + 38;
			int textWidth = W - 24;
			if (p.image() != null) {
				int iw = p.imageWidth(), ih = p.imageHeight();
				g.blit(GuiPipeline.TEXTURED, p.image(), x + (W - iw) / 2, ty, 0, 0, iw, ih, iw, ih, -1);
				ty += ih + 6;
			}
			List<FormattedCharSequence> lines = new ArrayList<>();
			for (String para : p.text().split("\n")) {
				lines.addAll(font.split(Component.literal(para), textWidth));
			}
			int maxY = y + H - 32 - (p.items().isEmpty() ? 0 : 20);
			for (FormattedCharSequence line : lines) {
				if (ty > maxY - 9) {
					break;
				}
				g.text(font, line, x + 12, ty, INK, false);
				ty += 10;
			}
			int n = p.items().size();
			int ix = x + (W - n * 20) / 2;
			for (int i = 0; i < n; i++) {
				g.item(p.items().get(i), ix + i * 20 + 2, y + H - 50);
			}
		}
		super.extractRenderState(g);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
