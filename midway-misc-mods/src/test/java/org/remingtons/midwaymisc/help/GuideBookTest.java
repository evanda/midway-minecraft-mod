package org.remingtons.midwaymisc.help;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.network.Filterable;
import org.junit.jupiter.api.Test;

class GuideBookTest {
	@Test
	void wrapKeepsEveryLineWithinThePage() {
		String text = "Place it on the ground and right-click to get on. It goes where you look: W goes, S backs up slowly, "
				+ "and A and D steer left and right.";
		List<String> lines = GuideBook.wrap(text);
		assertTrue(lines.size() > 1);
		for (String line : lines) {
			assertTrue(GuideBook.width(line) <= GuideBook.PAGE_WIDTH, "too wide: " + line);
		}
		assertEquals(text, String.join(" ", lines), "wrapping only breaks at spaces");
	}

	@Test
	void wrapPacksWordsGreedily() {
		List<String> lines = GuideBook.wrap("a b c");
		assertEquals(List.of("a b c"), lines);
		// a word wider than the page gets a line of its own rather than being split
		String wide = "m".repeat(30);
		assertEquals(List.of("go", wide, "on"), GuideBook.wrap("go " + wide + " on"));
	}

	@Test
	void wrapOfNothingIsEmpty() {
		assertTrue(GuideBook.wrap(null).isEmpty());
		assertTrue(GuideBook.wrap("   ").isEmpty());
	}

	@Test
	void widthUsesNarrowGlyphs() {
		assertEquals(2, GuideBook.width("i"));
		assertEquals(6, GuideBook.width("m"));
		assertEquals(4 + 6, GuideBook.width(" m"));
	}

	private static List<Filterable<Component>> paginate(List<Component> lines) {
		List<Filterable<Component>> pages = new ArrayList<>();
		GuideBook.paginate(lines, pages);
		return pages;
	}

	@Test
	void paginateFillsPagesToTheLineLimit() {
		List<Component> lines = new ArrayList<>();
		for (int i = 0; i < GuideBook.PAGE_LINES + 3; i++) {
			lines.add(Component.literal("line " + i));
		}
		List<Filterable<Component>> pages = paginate(lines);
		assertEquals(2, pages.size());
		assertEquals(GuideBook.PAGE_LINES, pages.get(0).raw().getString().split("\n").length);
		assertEquals(3, pages.get(1).raw().getString().split("\n").length);
	}

	@Test
	void paginateCountsAnItemListAsThreeLines() {
		List<Component> lines = new ArrayList<>();
		for (int i = 0; i < GuideBook.PAGE_LINES - 2; i++) {
			lines.add(Component.literal("line " + i));
		}
		lines.add(Component.literal("Items: a, b"));
		List<Filterable<Component>> pages = paginate(lines);
		assertEquals(2, pages.size(), "the item list doesn't fit in the last two lines");
		assertEquals("Items: a, b", pages.get(1).raw().getString());
		assertTrue(paginate(List.of()).isEmpty());
	}

	@Test
	void racesChapterTeachesTheRaceCommands() throws Exception {
		String races;
		try (var in = GuideBookTest.class.getResourceAsStream("/assets/midway_misc/guide/races.json")) {
			assertTrue(in != null, "the Races chapter should be on the classpath");
			races = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
		}
		for (String command : List.of("/race list", "/race top", "/race start", "/race laps", "/race vehicles", "/race rename")) {
			assertTrue(races.contains(command), "the Races chapter should mention " + command);
		}
	}
}
