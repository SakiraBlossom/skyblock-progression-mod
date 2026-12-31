package com.sakirablossom.sbpchart;

import com.google.gson.Gson;
import com.google.gson.annotations.SerializedName;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** The chart itself: the same stages, steps and step IDs as on skyblockprogression.com (made by tools/export-chart.js). */
final class Data {
	static final class Branch { String id, name, color; int rgb() { return Integer.parseInt(color.substring(1), 16); } }
	static final class Step {
		String id;
		@SerializedName("t") String title;
		@SerializedName("n") String note;
		@SerializedName("g") String group;
		@SerializedName("r") List<String> needs = List.of();
		@SerializedName("o") boolean optional;
		/** Only for NPC quests: island, person and a hint where to find them. */
		@SerializedName("p") String place;
		@SerializedName("npc") String npc;
		@SerializedName("w") String where;
		transient Stage stage;
	}
	static final class Stage { String id; @SerializedName("b") String branch; String name, title; @SerializedName("d") String about; int tier; List<Step> steps; transient int lane, column; }

	List<List<Object>> ranks;
	List<Branch> branches;
	List<Stage> stages;
	List<Step> quests;
	/** Steps that count for the percentage and the rank. */
	List<String> count;
	List<List<String>> aliases;
	Map<String, List<String>> legacy;
	/** A done step that proves another one: [done, so this is done too]. */
	List<List<String>> proves;
	transient final Map<String, Step> byId = new LinkedHashMap<>();
	transient final Map<String, Branch> branch = new HashMap<>();
	/** Rows of the tree, each a list of stages from left to right. */
	transient final List<List<Stage>> lanes = new ArrayList<>();

	static Data load() {
		try (var in = new InputStreamReader(Data.class.getResourceAsStream("/chart.json"), StandardCharsets.UTF_8)) {
			Data d = new Gson().fromJson(in, Data.class);
			for (Branch b : d.branches) d.branch.put(b.id, b);
			for (Step q : d.quests) d.byId.put(q.id, q);
			for (Stage s : d.stages) for (Step st : s.steps) { st.stage = s; d.byId.put(st.id, st); }
			for (Branch b : d.branches) {
				List<Stage> lane = new ArrayList<>();
				for (Stage s : d.stages) if (s.branch.equals(b.id)) { s.lane = d.lanes.size(); s.column = lane.size(); lane.add(s); }
				if (!lane.isEmpty()) d.lanes.add(lane);
			}
			return d;
		} catch (Exception e) { throw new IllegalStateException("chart.json is broken", e); }
	}

	String rankName(int i) { return String.valueOf(ranks.get(i).get(1)); }
	int rankColor(int i) { return Integer.parseInt(String.valueOf(ranks.get(i).get(2)).substring(1), 16); }
	double rankFrom(int i) { return ((Number) ranks.get(i).get(0)).doubleValue(); }

	/** Some steps are listed twice or were split up later; ticking one ticks its twins, just like on the website. */
	Set<String> expand(Set<String> ticks) {
		Set<String> s = new HashSet<>(ticks);
		legacy.forEach((old, kids) -> { if (s.contains(old) && kids.stream().noneMatch(s::contains)) s.addAll(kids); });
		for (List<String> p : aliases) { if (s.contains(p.get(0))) s.add(p.get(1)); else if (s.contains(p.get(1))) s.add(p.get(0)); }
		if (proves != null) for (List<String> p : proves) if (s.contains(p.get(0))) s.add(p.get(1));
		return s;
	}
}
