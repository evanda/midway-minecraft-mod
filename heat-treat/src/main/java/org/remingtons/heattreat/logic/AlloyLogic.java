package org.remingtons.heattreat.logic;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Matching crucible contents to an alloy ratio. Pure, unit tested. */
public final class AlloyLogic {
	public record Alloy(String name, Map<String, Integer> ratio, String result, int count) {
	}

	public record Match(Alloy alloy, int batches) {
		public int ingots() {
			return alloy.count() * batches;
		}
	}

	private static List<Alloy> alloys;

	private AlloyLogic() {
	}

	/** The alloys in use: a data pack's alloys.json once the server has loaded it, otherwise the jar's copy. */
	public static synchronized List<Alloy> get() {
		if (alloys == null) {
			alloys = fromJar();
		}
		return alloys;
	}

	/** Puts loaded alloys in use (from a data pack reload); null goes back to the jar's copy. */
	public static synchronized void use(List<Alloy> list) {
		alloys = list != null ? List.copyOf(list) : fromJar();
	}

	/** The alloys.json shipped in the jar. */
	public static List<Alloy> fromJar() {
		try (InputStream in = AlloyLogic.class.getResourceAsStream("/data/heat_treat/heat_treat/alloys.json")) {
			return parse(JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject());
		} catch (Exception e) {
			throw new IllegalStateException("Couldn't read heat_treat alloys.json", e);
		}
	}

	public static List<Alloy> parse(JsonObject root) {
		List<Alloy> out = new ArrayList<>();
		for (var el : root.getAsJsonArray("alloys")) {
			JsonObject o = el.getAsJsonObject();
			Map<String, Integer> ratio = new LinkedHashMap<>();
			o.getAsJsonObject("ratio").entrySet().forEach(e -> ratio.put(e.getKey(), e.getValue().getAsInt()));
			out.add(new Alloy(o.get("name").getAsString(), ratio, o.get("result").getAsString(), o.get("count").getAsInt()));
		}
		return out;
	}

	/** The alloy whose ratio the contents are an exact whole multiple of, if any. */
	public static Optional<Match> match(Map<String, Integer> contents, List<Alloy> list) {
		Map<String, Integer> have = new LinkedHashMap<>();
		contents.forEach((k, v) -> {
			if (v > 0) {
				have.put(k, v);
			}
		});
		if (have.isEmpty()) {
			return Optional.empty();
		}
		for (Alloy a : list) {
			if (!a.ratio().keySet().equals(have.keySet())) {
				continue;
			}
			int k = -1;
			boolean ok = true;
			for (var e : a.ratio().entrySet()) {
				int n = have.get(e.getKey());
				if (n % e.getValue() != 0) {
					ok = false;
					break;
				}
				int batches = n / e.getValue();
				if (k == -1) {
					k = batches;
				} else if (k != batches) {
					ok = false;
					break;
				}
			}
			if (ok && k > 0) {
				return Optional.of(new Match(a, k));
			}
		}
		return Optional.empty();
	}

	/** The alloy with the same ingredients as the contents, to hint at the right ratio when they don't match. */
	public static Optional<Alloy> closest(Map<String, Integer> contents, List<Alloy> list) {
		var keys = contents.entrySet().stream().filter(e -> e.getValue() > 0).map(Map.Entry::getKey).toList();
		Alloy best = null;
		int bestShared = 0;
		for (Alloy a : list) {
			int shared = (int) keys.stream().filter(a.ratio()::containsKey).count();
			int extra = keys.size() - shared + a.ratio().size() - shared;
			int score = shared * 10 - extra;
			if (shared > 0 && (best == null || score > bestShared)) {
				best = a;
				bestShared = score;
			}
		}
		return Optional.ofNullable(best);
	}
}
