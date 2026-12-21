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

	public int v;
	public List<SkillRule> skills = new ArrayList<>();
	public List<AvgRule> skillAvg = new ArrayList<>();
	public List<Coll> collections = new ArrayList<>();
	public List<CollRule> collRules = new ArrayList<>();
	public List<CollAll> collAll = new ArrayList<>();
	public Map<String, List<String>> items = new HashMap<>();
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
		collByName = new HashMap<>();
		for (Coll c : collections) collByName.put(norm(c.name), c.key);
		// A few names the game writes differently from the website
		alias("oak wood", "oak"); alias("oak log", "oak"); alias("melon", "melon"); alias("cocoa", "cocoa"); alias("raw fish", "rawcod");
		alias("red mushroom", "mushroom"); alias("brown mushroom", "mushroom"); alias("enderstone", "endstone"); alias("slime ball", "slimeball");
	}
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
		for (CollAll r : collAll) {
			boolean all = collections.stream().filter(c -> r.cat.isEmpty() || r.cat.equals(c.cat))
				.allMatch(c -> p.colls.getOrDefault(c.key, -1) >= c.max);
			if (all) out.addAll(r.ids);
		}
		return out;
	}
}
