package com.sakirablossom.sbpchart;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** What you have done: everything the tracker mod found on this PC, plus the steps you ticked in the quest book. */
final class Progress {
	/** Saved in config/skyblock-progression-chart.json. */
	static final class Saved { String profile = ""; String tracked = ""; /** Profile name -> its goal, while you are on another profile. */ Map<String, String> goals = new HashMap<>(); Map<String, Set<String>> ticks = new HashMap<>(); /** Profile name -> fairy souls you have. */ Map<String, Set<String>> souls = new HashMap<>(); /** How the way looks: 0 petals, 1 a line, 2 both. */ int way = 0; /** Help to map the roads: yes, no, or not answered yet; how often it was asked; how many blocks were sent. */ Boolean roads; int roadsAsked; double roadsSent; /** Profile name -> the last start over of the tracker (/sbp reset) that is done here too, and the ticks and souls from before it. */ Map<String, Long> resets = new HashMap<>(); Map<String, Set<String>> ticksBefore = new HashMap<>(), soulsBefore = new HashMap<>(); }

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path DIR = FabricLoader.getInstance().getConfigDir(), FILE = DIR.resolve("skyblock-progression-chart.json"), TRACKER = DIR.resolve("skyblock-progression.json");
	static final String TUTORIAL = "start:finish-the-island-tutorial-quests";

	private final Data data;
	private Saved saved = new Saved();
	/** Profile name -> steps the tracker found. */
	private final Map<String, Set<String>> found = new HashMap<>();
	private long readAt = -1;
	/** The profile the tracker saw you playing on last. The book turns to it once; after that you can still look at another one. */
	private String playing = "";
	Set<String> done = new HashSet<>();
	private List<Data.Step> next = List.of();

	Progress(Data data) {
		this.data = data;
		try { if (Files.exists(FILE)) { Saved s = GSON.fromJson(Files.readString(FILE), Saved.class); if (s != null) saved = s; } } catch (Exception e) { ChartMod.LOG.warn("Couldn't read the chart settings", e); }
		if (saved.ticks == null) saved.ticks = new HashMap<>();
		if (saved.souls == null) saved.souls = new HashMap<>();
		if (saved.resets == null) saved.resets = new HashMap<>();
		if (saved.goals == null) saved.goals = new HashMap<>();
		if (saved.ticksBefore == null) saved.ticksBefore = new HashMap<>();
		if (saved.soulsBefore == null) saved.soulsBefore = new HashMap<>();
		if (saved.profile == null) saved.profile = "";
		if (saved.tracked == null) saved.tracked = "";
		refresh();
	}

	private void save() { try { Files.writeString(FILE, GSON.toJson(saved)); } catch (Exception e) { ChartMod.LOG.warn("Couldn't save the chart settings", e); } }

	/** Reads the tracker's file again when it has changed. Only the step lists, never its sign-in key. */
	void refresh() {
		try {
			long t = Files.exists(TRACKER) ? Files.getLastModifiedTime(TRACKER).toMillis() : 0;
			if (t != readAt) {
				readAt = t;
				found.clear();
				JsonObject file = t > 0 ? JsonParser.parseString(Files.readString(TRACKER)).getAsJsonObject() : new JsonObject();
				if (file.get("profiles") instanceof JsonObject all) for (var e : all.entrySet()) {
					JsonObject p = e.getValue().getAsJsonObject();
					Set<String> ids = new HashSet<>();
					for (String k : new String[]{"sent", "queue"}) if (p.has(k)) for (JsonElement id : p.getAsJsonArray(k)) ids.add(id.getAsString());
					String name = p.has("cute") && !p.get("cute").getAsString().isEmpty() ? p.get("cute").getAsString() : "Profile";
					found.merge(name, ids, (a, b) -> a.size() >= b.size() ? a : b);
					if (p.has("reset")) startOver(name, p.get("reset").getAsLong());
				}
				String now = file.has("playing") ? file.get("playing").getAsString() : "";
				if (!now.isEmpty() && !now.equals(playing) && found.containsKey(now)) { playing = now; if (!now.equals(saved.profile)) { show(now); save(); } }
			}
		} catch (Exception e) { ChartMod.LOG.warn("Couldn't read the tracker's steps", e); }
		if (!found.containsKey(saved.profile)) saved.profile = found.entrySet().stream().max(java.util.Comparator.comparingInt(e -> e.getValue().size())).map(Map.Entry::getKey).orElse(saved.profile);
		update();
	}

	/** The tracker started this profile over (a time), or brought it back (the same with a minus): your own ticks and fairy souls go the same way. */
	private void startOver(String name, long when) {
		if (when == 0 || Math.abs(when) <= Math.abs(saved.resets.getOrDefault(name, 0L))) return;
		saved.resets.put(name, when);
		swap(saved.ticks, saved.ticksBefore, name, when > 0);
		swap(saved.souls, saved.soulsBefore, name, when > 0);
		if (when > 0 && name.equals(saved.profile)) saved.tracked = "";
		save();
	}
	private static void swap(Map<String, Set<String>> now, Map<String, Set<String>> before, String name, boolean away) {
		Set<String> had = now.computeIfAbsent(name, k -> new HashSet<>());
		if (!away) { Set<String> old = before.remove(name); if (old != null) had.addAll(old); return; }
		if (had.size() >= before.getOrDefault(name, Set.of()).size()) before.put(name, new HashSet<>(had));
		had.clear();
	}

	private Set<String> mine() { return saved.ticks.computeIfAbsent(saved.profile, k -> new HashSet<>()); }
	boolean byTracker(String id) { return data.expand(found.getOrDefault(saved.profile, Set.of())).contains(id); }

	private void update() {
		Set<String> s = new HashSet<>(found.getOrDefault(saved.profile, Set.of()));
		s.addAll(mine());
		done = data.expand(s);
		next = findNext();
		if (done.contains(saved.tracked)) saved.tracked = "";
	}

	void toggle(String id) {
		if (!mine().remove(id)) mine().add(id);
		update();
		save();
	}

	String profile() { return saved.profile.isEmpty() ? "My profile" : saved.profile; }
	/** Turns the book to this profile. Every profile keeps its own goal; one without a goal of its own takes over the one you follow now. */
	private void show(String name) {
		saved.goals.put(saved.profile, saved.tracked);
		saved.profile = name;
		saved.tracked = saved.goals.getOrDefault(name, saved.tracked);
	}
	boolean severalProfiles() { return found.size() > 1; }
	void nextProfile() {
		List<String> names = new ArrayList<>(found.keySet());
		java.util.Collections.sort(names);
		if (!names.isEmpty()) show(names.get((names.indexOf(saved.profile) + 1) % names.size()));
		update();
		save();
	}

	/** The fairy souls you have on this profile, by their place. */
	Set<String> souls() { return saved.souls.computeIfAbsent(saved.profile, k -> new HashSet<>()); }
	void toggleSoul(String key) { if (!souls().remove(key)) souls().add(key); save(); }

	Boolean roads() { return saved.roads; }
	void roads(Boolean yes) { saved.roads = yes; save(); }
	int roadsAsked() { return saved.roadsAsked; }
	void roadsAskedAgain() { saved.roadsAsked++; save(); }
	double roadsSent() { return saved.roadsSent; }
	void roadsSent(double more) { saved.roadsSent += more; save(); }
	int way() { return Math.clamp(saved.way, 0, 2); }
	void nextWay() { saved.way = (way() + 1) % 3; save(); }
	String tracked() { return saved.tracked; }
	void track(String id) { saved.tracked = saved.tracked.equals(id) ? "" : id; save(); }

	boolean open(Data.Step s) {
		if (!done.contains(TUTORIAL) && !s.id.equals(TUTORIAL)) return false;
		return done.containsAll(s.needs);
	}

	int count() { int n = 0; for (String id : data.count) if (done.contains(id)) n++; return n; }
	double percent() { return Math.round(count() * 1000.0 / data.count.size()) / 10.0; }
	int rank() { int r = 0; double p = percent(); for (int i = 0; i < data.ranks.size(); i++) if (p >= data.rankFrom(i)) r = i; return r; }
	/** Steps still missing for the next rank. */
	int toNextRank() {
		int r = rank();
		if (r + 1 >= data.ranks.size()) return 0;
		int have = count(), n = 0;
		while (Math.round((have + n) * 1000.0 / data.count.size()) / 10.0 < data.rankFrom(r + 1)) n++;
		return n;
	}

	float part(Data.Stage s) { int n = 0; for (Data.Step st : s.steps) if (done.contains(st.id)) n++; return s.steps.isEmpty() ? 0 : (float) n / s.steps.size(); }

	List<Data.Step> next() { return next; }

	/** Beginner steps first; after that one step from every branch, then the second ones, and so on. */
	private List<Data.Step> findNext() {
		List<Data.Step> out = new ArrayList<>();
		for (Data.Stage s : data.lanes.getFirst()) for (Data.Step st : s.steps) if (!done.contains(st.id) && !st.optional && open(st)) out.add(st);
		if (out.size() >= 12) return out.subList(0, 12);
		List<List<Data.Step>> per = new ArrayList<>();
		for (int i = 1; i < data.lanes.size(); i++) {
			List<Data.Step> l = new ArrayList<>();
			for (Data.Stage s : data.lanes.get(i)) for (Data.Step st : s.steps) if (l.size() < 5 && !done.contains(st.id) && !st.optional && open(st)) l.add(st);
			per.add(l);
		}
		for (int n = 0; n < 5; n++) for (List<Data.Step> l : per) if (n < l.size()) out.add(l.get(n));
		return out.size() > 50 ? out.subList(0, 50) : out;
	}
}
