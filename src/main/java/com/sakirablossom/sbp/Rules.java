package com.sakirablossom.sbp;

import com.google.gson.Gson;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Which facts tick which website steps. Built from the website's tree (tools/make-rules.js) and shipped inside the mod.
 * The skill and collection thresholds are the same ones the website's Hypixel Sync uses.
 */
public final class Rules {
	public static final class SkillRule { public String skill; public int min; public List<String> ids; }
	public static final class AvgRule { public int min; public List<String> ids; }
	public static final class Coll { public String key, name, cat; public int max; }
	public static final class CollRule { public String key; public int min; public List<String> ids; }
	public static final class CollAll { public String cat; public List<String> ids; }

	public static final class FactRule { public String key; public int min; public List<String> ids; }
	public static final class AllRule { public List<String> keys; public int min; public List<String> ids; }
	public static final class Minion { public String key, name, cat; public int max; }
	/** A pet on the website: the steps owning it ticks, the steps a mythic one ticks, and the skill it belongs to ("" for none). */
	public static final class Pet { public List<String> ids = new ArrayList<>(), mythic = new ArrayList<>(); public String skill = ""; }

	public int v;
	/** Slayers, dungeons, SkyBlock level and places: a number you have reached ticks these steps. */
	public List<FactRule> facts = new ArrayList<>();
	public List<AllRule> factsAll = new ArrayList<>();
	public List<Minion> minions = new ArrayList<>();
	public List<FactRule> minionRules = new ArrayList<>();
	public List<AvgRule> minionUnique = new ArrayList<>();
	public List<CollAll> minionAll = new ArrayList<>();
	private transient Map<String, String> minionByName;
	public List<SkillRule> skills = new ArrayList<>();
	public List<AvgRule> skillAvg = new ArrayList<>();
	public List<Coll> collections = new ArrayList<>();
	public List<CollRule> collRules = new ArrayList<>();
	public List<CollAll> collAll = new ArrayList<>();
	public Map<String, List<String>> items = new HashMap<>();
	/** Pets by the slug of their name in the game ("mooshroom-cow"), and the "a <skill> pet at level 100" steps by skill. */
	public Map<String, Pet> pets = new HashMap<>();
	public Map<String, List<String>> pet100 = new HashMap<>();

	/** The website's key for a pet's name in the game, or null when the site has no step for it. Every kind of wisp is the one Wisp pet. */
	public String petKey(String gameName) {
		String k = gameName.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
		if (k.endsWith("-wisp")) k = "wisp";
		return pets.containsKey(k) ? k : null;
	}
	/** Steps proven by being somewhere other than your own island (the island tutorial). */
	public List<String> leftIsland = new ArrayList<>();

	/** Collection name in the game (normalized) -> collection key on the website. */
	private transient Map<String, String> collByName;

	public static final List<String> AVG_SKILLS = List.of("farming", "mining", "combat", "foraging", "fishing", "enchanting", "alchemy", "taming", "carpentry");

	/** Highest level per skill, same as the website's Skills tab. */
	public static final Map<String, Integer> SKILL_CAP = Map.ofEntries(Map.entry("farming", 60), Map.entry("mining", 60), Map.entry("combat", 60), Map.entry("foraging", 57),
		Map.entry("fishing", 50), Map.entry("enchanting", 60), Map.entry("alchemy", 50), Map.entry("taming", 60), Map.entry("hunting", 50), Map.entry("carpentry", 50),
		Map.entry("runecrafting", 25), Map.entry("social", 25));

	public static Rules load() {
		try (InputStream in = Rules.class.getResourceAsStream("/sbp-rules.json")) {
			Rules r = new Gson().fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), Rules.class);
			r.index();
			return r;
		} catch (Exception e) {
			SbpMod.LOG.error("[Skyblock Progression] couldn't load the step rules", e);
			Rules r = new Rules();
			r.index();
			return r;
		}
	}

	private void index() {
		minionByName = new HashMap<>();
		for (Minion m : minions) minionByName.put(norm(m.name), m.key);
		collByName = new HashMap<>();
		for (Coll c : collections) collByName.put(norm(c.name), c.key);
		// A few names the game writes differently from the website
		alias("oak wood", "oak"); alias("oak log", "oak"); alias("melon", "melon"); alias("cocoa", "cocoa"); alias("raw fish", "rawcod");
		alias("red mushroom", "mushroom"); alias("brown mushroom", "mushroom"); alias("enderstone", "endstone"); alias("slime ball", "slimeball");
	}
	/** Website minion key for a minion name in the game ("Cobblestone" or "Cobblestone Minion"), or null. */
	public String minionKey(String gameName) {
		String n = norm(gameName);
		return minionByName.get(n.endsWith(" minion") ? n.substring(0, n.length() - 7) : n);
	}
	public int minionMax(String key) { for (Minion m : minions) if (m.key.equals(key)) return m.max; return 0; }

	private void alias(String gameName, String key) {
		if (collections.stream().anyMatch(c -> c.key.equals(key))) collByName.putIfAbsent(norm(gameName), key);
	}

	public static String norm(String s) { return s.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", " ").trim(); }

	/** Website collection key for a collection name shown in the game, or null. */
	public String collectionKey(String gameName) { return collByName.get(norm(gameName)); }

	/** Step IDs for an item the player owns ("Speed Artifact" also proves the Talisman and the Ring). */
	public List<String> itemSteps(String itemName) {
		String n = norm(itemName);
		List<String> hit = items.get(n);
		if (hit != null) return hit;
		// Accessories can carry one reforge word in front, e.g. "Itchy Farming Talisman"
		int sp = n.indexOf(' ');
		if (sp > 0) hit = items.get(n.substring(sp + 1));
		return hit == null ? List.of() : hit;
	}

	/** Every step the known skill levels and collection tiers prove. */
	public Set<String> fromFacts(Store.Profile p) {
		Set<String> out = new LinkedHashSet<>();
		for (SkillRule r : skills) if (p.skills.getOrDefault(r.skill, -1) >= r.min) out.addAll(r.ids);
		// Skill average needs all nine skills; counted like the website (with and without Hunting, the lower one)
		if (AVG_SKILLS.stream().allMatch(p.skills::containsKey)) {
			double sum = AVG_SKILLS.stream().mapToInt(p.skills::get).sum(), avg = sum / 9.0;
			if (p.skills.containsKey("hunting")) avg = Math.min(avg, (sum + p.skills.get("hunting")) / 10.0);
			for (AvgRule r : skillAvg) if (avg >= r.min) out.addAll(r.ids);
		}
		for (CollRule r : collRules) if (p.colls.getOrDefault(r.key, -1) >= r.min) out.addAll(r.ids);
		// The Codex on the website: the tier or level you have now (it fills in the lower ones itself)
		for (Coll c : collections) { int t = p.colls.getOrDefault(c.key, 0); if (t > 0 && t < c.max) out.add("col:" + c.key + ":" + t); }
		p.skills.forEach((skill, lvl) -> { int l = Math.min(lvl, SKILL_CAP.getOrDefault(skill, 0)); if (l > 0) out.add("skill:" + skill + ":" + l); });
		// slayers, dungeons, SkyBlock level, places
		for (FactRule r : facts) if (p.facts.getOrDefault(r.key, 0) >= r.min) out.addAll(r.ids);
		for (AllRule r : factsAll) if (r.keys.stream().allMatch(k -> p.facts.getOrDefault(k, 0) >= r.min)) out.addAll(r.ids);
		// pets: owning one, owning a mythic one, and one of a skill at level 100
		pets.forEach((key, pet) -> {
			int lvl = p.facts.getOrDefault("pet." + key, 0);
			if (lvl <= 0) return;
			out.addAll(pet.ids);
			if (p.facts.getOrDefault("petm." + key, 0) > 0) out.addAll(pet.mythic);
			if (lvl >= 100 && pet100.containsKey(pet.skill)) out.addAll(pet100.get(pet.skill));
		});
		// minions: every tier up to the one seen (the Codex on the website), counted like the website's Sync
		int unique = 0;
		for (Minion m : minions) {
			int t = Math.min(p.facts.getOrDefault("min." + m.key, 0), m.max);
			unique += t;
			for (int i = 1; i <= t; i++) out.add("min:" + m.key + ":" + i);
		}
		for (FactRule r : minionRules) if (p.facts.getOrDefault("min." + r.key, 0) >= r.min) out.addAll(r.ids);
		for (AvgRule r : minionUnique) if (unique >= r.min) out.addAll(r.ids);
		for (CollAll r : minionAll) {
			boolean all = !minions.isEmpty() && minions.stream().filter(m -> r.cat.isEmpty() || r.cat.equals(m.cat)).allMatch(m -> p.facts.getOrDefault("min." + m.key, 0) >= m.max);
			if (all) out.addAll(r.ids);
		}
		for (CollAll r : collAll) {
			boolean all = collections.stream().filter(c -> r.cat.isEmpty() || r.cat.equals(c.cat))
				.allMatch(c -> p.colls.getOrDefault(c.key, -1) >= c.max);
			if (all) out.addAll(r.ids);
		}
		return out;
	}
}
