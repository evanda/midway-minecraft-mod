package org.remingtons.midwaymisc.help;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.component.WrittenBookContent;
import org.remingtons.midwaymisc.MidwayMisc;

/**
 * The guide as a written book, so a plain game can open it. Chapters come from {@code assets/<mod>/guide/*.json}
 * in every installed mod. Pictures are glyphs in a {@code <mod>:guide} font from the server's resource pack.
 */
public final class GuideBook {
	/** A book page is 114 px wide and shows 14 lines. */
	static final int PAGE_WIDTH = 114;
	static final int PAGE_LINES = 14;

	record Page(String heading, String text, List<String> items, String image, String recipe) {
	}

	record Chapter(String title, int order, List<Page> pages) {
	}

	/** A picture and the font glyph that draws it. */
	record Glyph(Identifier font, String character, int lines) {
	}

	private static volatile WrittenBookContent cached;

	private GuideBook() {
	}

	public static WrittenBookContent content() {
		WrittenBookContent c = cached;
		if (c == null) {
			c = build(loadChapters(), loadGlyphs());
			cached = c;
		}
		return c;
	}

	static WrittenBookContent build(List<Chapter> chapters, Map<String, Glyph> glyphs) {
		List<Filterable<Component>> pages = new ArrayList<>();
		MutableComponent contents = Component.empty()
				.append(Component.literal("Midway Misc Guide").withStyle(ChatFormatting.BOLD))
				.append("\n\n");
		for (Chapter ch : chapters) {
			contents.append(Component.literal("- " + ch.title() + "\n"));
		}
		pages.add(Filterable.passThrough(contents));
		for (Chapter ch : chapters) {
			boolean first = true;
			for (Page p : ch.pages()) {
				List<Component> lines = new ArrayList<>();
				if (first) {
					lines.add(Component.literal(ch.title()).withStyle(ChatFormatting.BOLD, ChatFormatting.DARK_BLUE));
					first = false;
				}
				if (p.heading() != null) {
					for (String l : wrap(p.heading())) {
						lines.add(Component.literal(l).withStyle(ChatFormatting.BOLD));
					}
				}
				Glyph g = p.image() == null ? null : glyphs.get(p.image());
				if (g != null) {
					lines.add(Component.literal(g.character()).withStyle(Style.EMPTY.withFont(new FontDescription.Resource(g.font()))
							.withColor(TextColor.fromRgb(0xFFFFFF))));
					for (int i = 1; i < g.lines(); i++) {
						lines.add(Component.empty());
					}
				}
				for (String l : wrap(p.text())) {
					lines.add(Component.literal(l));
				}
				if (p.recipe() != null) {
					lines.addAll(recipeGrid(p.recipe()));
				}
				if (!p.items().isEmpty()) {
					MutableComponent uses = Component.literal("Items: ").withStyle(ChatFormatting.DARK_GRAY);
					List<String> names = new ArrayList<>();
					for (int i = 0; i < p.items().size(); i++) {
						String id = p.items().get(i);
						Optional<String> key = BuiltInRegistries.ITEM.getOptional(Identifier.parse(id)).map(it -> it.getDescriptionId());
						uses.append(key.<Component>map(Component::translatable).orElse(Component.literal(id)).copy().withStyle(ChatFormatting.DARK_GREEN));
						if (i < p.items().size() - 1) {
							uses.append(", ");
						}
						names.add(id);
					}
					lines.add(Component.empty());
					lines.add(uses);
				}
				paginate(lines, pages);
			}
		}
		return new WrittenBookContent(Filterable.passThrough("Midway Misc Guide"), "Midway Misc", 0, pages, true);
	}

	/**
	 * A shaped recipe drawn as the crafting grid, kept on one page: a row of [n] cells per pattern row (digits and dashes
	 * are all the same width in the book's font, so the columns line up), then which item each number is. Read from
	 * {@code data/<ns>/recipe/<path>.json} in the installed mods; nothing is drawn if it can't be read.
	 */
	static List<Component> recipeGrid(String recipeId) {
		List<Component> lines = new ArrayList<>();
		JsonObject recipe = readData(Identifier.parse(recipeId));
		if (recipe == null || !recipe.has("pattern") || !recipe.has("key")) {
			return lines;
		}
		JsonObject key = recipe.getAsJsonObject("key");
		Map<Character, Integer> number = new HashMap<>();
		for (String letter : key.keySet()) {
			number.put(letter.charAt(0), number.size() + 1);
		}
		List<String> rows = new ArrayList<>();
		int width = 0;
		for (JsonElement r : recipe.getAsJsonArray("pattern")) {
			rows.add(r.getAsString());
			width = Math.max(width, r.getAsString().length());
		}
		MutableComponent block = Component.empty();
		String resultId = recipe.has("result") ? recipe.getAsJsonObject("result").get("id").getAsString() : null;
		MutableComponent title = Component.literal("Crafting grid");
		if (resultId != null) {
			BuiltInRegistries.ITEM.getOptional(Identifier.parse(resultId))
					.ifPresent(it -> title.append(", ").append(Component.translatable(it.getDescriptionId())));
		}
		block.append(title.append(":").withStyle(ChatFormatting.DARK_GRAY));
		for (String row : rows) {
			block.append("\n");
			for (int i = 0; i < width; i++) {
				char c = i < row.length() ? row.charAt(i) : ' ';
				Integer n = number.get(c);
				block.append(Component.literal("[").withStyle(ChatFormatting.GRAY));
				block.append(Component.literal(n == null ? "-" : String.valueOf(n)).withStyle(n == null ? ChatFormatting.GRAY : ChatFormatting.DARK_GREEN));
				block.append(Component.literal("]").withStyle(ChatFormatting.GRAY));
			}
		}
		for (String letter : key.keySet()) {
			JsonElement v = key.get(letter);
			String id = v.isJsonPrimitive() ? v.getAsString() : v.isJsonArray() ? v.getAsJsonArray().get(0).getAsString() : "";
			Component name = id.startsWith("#") ? Component.literal(id.substring(1))
					: BuiltInRegistries.ITEM.getOptional(Identifier.parse(id)).<Component>map(it -> Component.translatable(it.getDescriptionId()))
							.orElse(Component.literal(id));
			block.append("\n");
			block.append(Component.literal(number.get(letter.charAt(0)) + " ").withStyle(ChatFormatting.DARK_GREEN));
			block.append(name.copy());
		}
		lines.add(Component.empty());
		lines.add(block);
		return lines;
	}

	private static JsonObject readData(Identifier id) {
		for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
			for (Path root : mod.getRootPaths()) {
				Path f = root.resolve("data").resolve(id.getNamespace()).resolve("recipe").resolve(id.getPath() + ".json");
				if (Files.isRegularFile(f)) {
					try (Reader r = Files.newBufferedReader(f)) {
						return JsonParser.parseReader(r).getAsJsonObject();
					} catch (IOException | RuntimeException e) {
						MidwayMisc.LOG.warn("Couldn't read recipe {} for the guide: {}", id, e.toString());
					}
				}
			}
		}
		return null;
	}

	/** Splits lines into pages of {@link #PAGE_LINES}. The item list may run long; it wraps inside the book, so count it as three lines. */
	static void paginate(List<Component> lines, List<Filterable<Component>> pages) {
		MutableComponent page = Component.empty();
		int used = 0;
		for (Component line : lines) {
			String text = line.getString();
			int cost = text.startsWith("Items: ") ? 3 : (int) text.chars().filter(ch -> ch == '\n').count() + 1;
			if (used + cost > PAGE_LINES && used > 0) {
				pages.add(Filterable.passThrough(page));
				page = Component.empty();
				used = 0;
			}
			if (used > 0) {
				page.append("\n");
			}
			page.append(line);
			used += cost;
		}
		if (used > 0) {
			pages.add(Filterable.passThrough(page));
		}
	}

	/** Word-wraps to the page width using the widths of the default font. */
	static List<String> wrap(String text) {
		List<String> out = new ArrayList<>();
		if (text == null || text.isBlank()) {
			return out;
		}
		StringBuilder line = new StringBuilder();
		int width = 0;
		for (String word : text.trim().split("\\s+")) {
			int w = width(word);
			int space = line.isEmpty() ? 0 : width(" ");
			if (width + space + w > PAGE_WIDTH && !line.isEmpty()) {
				out.add(line.toString());
				line.setLength(0);
				width = 0;
				space = 0;
			}
			if (space > 0) {
				line.append(' ');
			}
			line.append(word);
			width += space + w;
		}
		if (!line.isEmpty()) {
			out.add(line.toString());
		}
		return out;
	}

	/** Advance widths in pixels of Minecraft's default font, close enough to wrap book text. */
	static int width(String s) {
		int w = 0;
		for (int i = 0; i < s.length(); i++) {
			char c = s.charAt(i);
			w += switch (c) {
				case 'i', '!', '.', ',', ':', ';', '|', '\'' -> 2;
				case 'l', '`' -> 3;
				case 't', 'I', ' ', '[', ']', '(', ')', '"', '*' -> 4;
				case 'f', 'k', '<', '>', '{', '}' -> 5;
				case '@', '~' -> 7;
				default -> 6;
			};
		}
		return w;
	}

	static List<Chapter> loadChapters() {
		List<Chapter> out = new ArrayList<>();
		forEachAsset("guide", (ns, file) -> {
			try (Reader r = Files.newBufferedReader(file)) {
				out.add(parseChapter(JsonParser.parseReader(r).getAsJsonObject()));
			} catch (IOException | RuntimeException e) {
				MidwayMisc.LOG.warn("Skipping guide chapter {}: {}", file, e.toString());
			}
		});
		out.sort(Comparator.comparingInt(Chapter::order).thenComparing(Chapter::title));
		return out;
	}

	static Chapter parseChapter(JsonObject o) {
		List<Page> pages = new ArrayList<>();
		for (JsonElement e : o.getAsJsonArray("pages")) {
			JsonObject p = e.getAsJsonObject();
			List<String> items = new ArrayList<>();
			if (p.has("items")) {
				for (JsonElement i : p.getAsJsonArray("items")) {
					items.add(i.getAsString());
				}
			}
			pages.add(new Page(str(p, "heading"), str(p, "text"), items, str(p, "image"), str(p, "recipe")));
		}
		return new Chapter(o.get("title").getAsString(), o.has("order") ? o.get("order").getAsInt() : 100, pages);
	}

	/** Reads every {@code assets/<ns>/font/guide.json}: each bitmap picture becomes a glyph keyed by its texture id. */
	static Map<String, Glyph> loadGlyphs() {
		Map<String, Glyph> out = new HashMap<>();
		forEachAsset("font", (ns, file) -> {
			if (!file.getFileName().toString().equals("guide.json")) {
				return;
			}
			try (Reader r = Files.newBufferedReader(file)) {
				JsonArray providers = JsonParser.parseReader(r).getAsJsonObject().getAsJsonArray("providers");
				for (JsonElement e : providers) {
					JsonObject p = e.getAsJsonObject();
					if (!"bitmap".equals(str(p, "type"))) {
						continue;
					}
					Identifier tex = Identifier.parse(p.get("file").getAsString());
					String key = tex.getNamespace() + ":textures/" + tex.getPath();
					int height = p.get("height").getAsInt();
					String ch = p.getAsJsonArray("chars").get(0).getAsString();
					out.put(key, new Glyph(Identifier.fromNamespaceAndPath(ns, "guide"), ch, (height + 8) / 9));
				}
			} catch (IOException | RuntimeException e) {
				MidwayMisc.LOG.warn("Skipping guide font {}: {}", file, e.toString());
			}
		});
		return out;
	}

	interface AssetVisitor {
		void visit(String namespace, Path file);
	}

	/** Calls back for every json file in {@code assets/<ns>/<dir>/} of every loaded mod. */
	static void forEachAsset(String dir, AssetVisitor visitor) {
		for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
			for (Path root : mod.getRootPaths()) {
				Path assets = root.resolve("assets");
				if (!Files.isDirectory(assets)) {
					continue;
				}
				try (Stream<Path> namespaces = Files.list(assets)) {
					for (Path nsDir : namespaces.toList()) {
						Path d = nsDir.resolve(dir);
						if (!Files.isDirectory(d)) {
							continue;
						}
						String ns = nsDir.getFileName().toString().replace("/", "");
						try (Stream<Path> files = Files.list(d)) {
							files.filter(f -> f.toString().endsWith(".json")).sorted().forEach(f -> visitor.visit(ns, f));
						}
					}
				} catch (IOException e) {
					MidwayMisc.LOG.warn("Couldn't read assets of {}: {}", mod.getMetadata().getId(), e.toString());
				}
			}
		}
	}

	private static String str(JsonObject o, String key) {
		return o.has(key) && !o.get(key).isJsonNull() ? o.get(key).getAsString() : null;
	}
}
