package org.remingtons.midwaymisc.client.guide;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.Reader;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import org.remingtons.midwaymisc.MidwayMisc;

/**
 * The guide's chapters: every {@code assets/<mod>/guide/*.json} in the loaded resources, so a mod's chapter appears
 * only when that mod is installed.
 */
public final class GuideBook {
	public record Page(String heading, String text, List<ItemStack> items, @Nullable Identifier image, int imageWidth, int imageHeight) {
	}

	public record Chapter(String title, int order, ItemStack icon, List<Page> pages) {
	}

	private GuideBook() {
	}

	public static List<Chapter> load() {
		List<Chapter> out = new ArrayList<>();
		var resources = Minecraft.getInstance().getResourceManager().listResources("guide", id -> id.getPath().endsWith(".json"));
		resources.forEach((id, res) -> {
			try (Reader r = res.openAsReader()) {
				out.add(parse(JsonParser.parseReader(r).getAsJsonObject()));
			} catch (Exception e) {
				MidwayMisc.LOG.warn("Couldn't read guide chapter {}", id, e);
			}
		});
		out.sort(Comparator.comparingInt(Chapter::order).thenComparing(Chapter::title));
		return out;
	}

	static Chapter parse(JsonObject o) {
		List<Page> pages = new ArrayList<>();
		for (JsonElement el : o.getAsJsonArray("pages")) {
			JsonObject p = el.getAsJsonObject();
			List<ItemStack> items = new ArrayList<>();
			if (p.has("items")) {
				JsonArray a = p.getAsJsonArray("items");
				for (JsonElement i : a) {
					ItemStack s = stack(i.getAsString());
					if (!s.isEmpty()) {
						items.add(s);
					}
				}
			}
			Identifier image = p.has("image") ? Identifier.parse(p.get("image").getAsString()) : null;
			pages.add(new Page(p.has("heading") ? p.get("heading").getAsString() : "", p.has("text") ? p.get("text").getAsString() : "", items,
					image, p.has("image_width") ? p.get("image_width").getAsInt() : 0, p.has("image_height") ? p.get("image_height").getAsInt() : 0));
		}
		return new Chapter(o.get("title").getAsString(), o.has("order") ? o.get("order").getAsInt() : 100,
				o.has("icon") ? stack(o.get("icon").getAsString()) : ItemStack.EMPTY, pages);
	}

	static ItemStack stack(String id) {
		Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
		return item == null ? ItemStack.EMPTY : new ItemStack(item);
	}
}
