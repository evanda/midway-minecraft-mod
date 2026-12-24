package org.remingtons.ligandlab.chem;

import com.google.gson.Gson;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/** The chemistry table (metals, ligands, colors) from data/ligand_lab/chemistry/chemistry.json; a data pack can override it (see LLData). */
public final class Chemistry {
	public static final class Metal {
		public String name;
		public String symbol;
		public int charge;
		/** d-electron count */
		public int d;
		/** Jorgensen g, cm-1 */
		public double g;
		/** effective pairing energy, cm-1 (0: spin state can't change for this d count) */
		public double pairing;
	}

	public static final class Ligand {
		public String name;
		public String formula;
		/** Jorgensen f (field strength) */
		public double f;
		/** charge of one ligand (chloride -1, oxalate -2, neutral 0) */
		public int charge;
		/** bonds one ligand makes to the metal: 1 for chloride, water and ammonia; 2 for oxalate, en and phen */
		public int denticity = 1;
	}

	public Map<String, Metal> metals;
	public Map<String, Ligand> ligands;
	public List<String> tetrahedral_chlorides;
	public Map<String, String> colors;
	public Map<String, String> fails;

	private static Chemistry instance;

	/** The table in use: a data pack's chemistry.json once the server has loaded it, otherwise the jar's copy. */
	public static synchronized Chemistry get() {
		if (instance == null) {
			instance = fromJar();
		}
		return instance;
	}

	/** Puts a loaded table in use (from a data pack reload); null goes back to the jar's copy. */
	public static synchronized void use(Chemistry chem) {
		instance = chem != null ? chem : fromJar();
	}

	/** The chemistry.json shipped in the jar. Pure Java, so unit tests read the same table the game does. */
	public static Chemistry fromJar() {
		try (InputStream in = Chemistry.class.getResourceAsStream("/data/ligand_lab/chemistry/chemistry.json");
				Reader r = new InputStreamReader(in, StandardCharsets.UTF_8)) {
			return parse(r);
		} catch (Exception e) {
			throw new IllegalStateException("Ligand Lab: can't read chemistry.json", e);
		}
	}

	/** Reads a chemistry table, filling in empty lists for missing sections; throws if it has no metals or ligands. */
	public static Chemistry parse(Reader r) {
		Chemistry c = new Gson().fromJson(r, Chemistry.class);
		if (c == null || c.metals == null || c.metals.isEmpty() || c.ligands == null || c.ligands.isEmpty()) {
			throw new IllegalArgumentException("chemistry.json needs at least one metal and one ligand");
		}
		if (c.tetrahedral_chlorides == null) {
			c.tetrahedral_chlorides = List.of();
		}
		if (c.colors == null) {
			c.colors = Map.of();
		}
		if (c.fails == null) {
			c.fails = Map.of();
		}
		for (var e : c.metals.entrySet()) {
			if (e.getValue() == null || e.getValue().symbol == null) {
				throw new IllegalArgumentException("metal " + e.getKey() + " needs a symbol");
			}
		}
		for (var e : c.ligands.entrySet()) {
			if (e.getValue() == null || e.getValue().formula == null) {
				throw new IllegalArgumentException("ligand " + e.getKey() + " needs a formula");
			}
		}
		return c;
	}

	public static final String DEFAULT_METAL = "cu_ii";
	public static final String DEFAULT_LIGAND = "water";

	/** The metal, or a default when the name isn't in the table (bad custom data, or a changed chemistry.json). */
	public String metalKey(String metal) {
		if (metal != null && metals.containsKey(metal)) {
			return metal;
		}
		return metals.containsKey(DEFAULT_METAL) ? DEFAULT_METAL : metals.keySet().iterator().next();
	}

	/** The ligand, or a default when the name isn't in the table. */
	public String ligandKey(String ligand) {
		if (ligand != null && ligands.containsKey(ligand)) {
			return ligand;
		}
		return ligands.containsKey(DEFAULT_LIGAND) ? DEFAULT_LIGAND : ligands.keySet().iterator().next();
	}

	public static String key(String metal, String ligand) {
		return metal + "+" + ligand;
	}
}
