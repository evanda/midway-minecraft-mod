package org.remingtons.ligandlab.chem;

import com.google.gson.Gson;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/** The chemistry table (metals, ligands, colors), read from data/ligand_lab/chemistry/chemistry.json in the jar. */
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

	public static synchronized Chemistry get() {
		if (instance == null) {
			try (InputStream in = Chemistry.class.getResourceAsStream("/data/ligand_lab/chemistry/chemistry.json");
					Reader r = new InputStreamReader(in, StandardCharsets.UTF_8)) {
				instance = new Gson().fromJson(r, Chemistry.class);
			} catch (Exception e) {
				throw new IllegalStateException("Ligand Lab: can't read chemistry.json", e);
			}
		}
		return instance;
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
