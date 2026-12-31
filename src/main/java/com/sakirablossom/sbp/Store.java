package com.sakirablossom.sbp;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/** Everything the mod remembers between game sessions, saved to config/skyblock-progression.json on this PC. */
public final class Store {
	/** One SkyBlock profile ("instance"), keyed by its Hypixel profile ID (32 hex characters, no dashes). */
	public static final class Profile {
		public String cute = "";
		public String mcUuid = "";
		public String mcName = "";
		public boolean ironman = false;
		/** Facts the mod has seen: skill levels and collection tiers (lowercase keys). */
		public Map<String, Integer> skills = new HashMap<>();
		public Map<String, Integer> colls = new HashMap<>();
		/** Other things seen, as numbers: "slayer.zombie.tier" 4, "dungeon.floor" 3, "min.cobble" 11, "area.garden" 1 ... */
		public Map<String, Integer> facts = new HashMap<>();
		/** Step IDs the website already confirmed, and step IDs still waiting to be sent. */
		public Set<String> sent = new LinkedHashSet<>();
		public Set<String> queue = new LinkedHashSet<>();
		/** When this profile was started over (/sbp reset), as a time; the same with a minus when that was undone. The quest book reads it too. */
		public long reset = 0;
		/** What was known before the last start over, for the undo. */
		public Profile before = null;

		int known() { return skills.size() + colls.size() + facts.size() + sent.size() + queue.size(); }
		private void take(Profile from) { skills = from.skills; colls = from.colls; facts = from.facts; sent = from.sent; queue = from.queue; }
		/** From zero again. What was known is kept once, so a second start over by accident does not lose the real progress. */
		void startOver() {
			if (before == null || before.known() <= known()) { before = new Profile(); before.take(this); }
			take(new Profile());
			reset = Math.max(System.currentTimeMillis(), Math.abs(reset) + 1);
		}
		boolean undo() {
			if (before == null) return false;
			Profile now = new Profile(); now.take(this);
			take(before); before = null;
			// what was found since then counts as well
			now.skills.forEach((k, v) -> skills.merge(k, v, Math::max)); now.colls.forEach((k, v) -> colls.merge(k, v, Math::max)); now.facts.forEach((k, v) -> facts.merge(k, v, Math::max));
			sent.addAll(now.sent); for (String id : now.queue) if (!sent.contains(id)) queue.add(id);
			reset = -Math.max(System.currentTimeMillis(), Math.abs(reset) + 1);
			return true;
		}
		private void fix() {
			if (skills == null) skills = new HashMap<>();
			if (colls == null) colls = new HashMap<>();
			if (facts == null) facts = new HashMap<>();
			if (sent == null) sent = new LinkedHashSet<>();
			if (queue == null) queue = new LinkedHashSet<>();
			if (cute == null) cute = "";
			if (mcUuid == null) mcUuid = "";
			if (mcName == null) mcName = "";
			if (before != null) { before.before = null; before.fix(); }
		}
	}

	/** The mod's private key for the website (set after "Sign in with browser"). Empty when signed out. */
	public String token = "";
	public String signedInAs = "";
	public boolean debug = false;
	/** The one hello in the chat, with the way to the website for whoever wants it, was shown. */
	public boolean greeted = false;
	/** The name of the profile you are playing on right now (or played on last). The quest book shows this one. */
	public String playing = "";
	public Map<String, Profile> profiles = new HashMap<>();
	/** "<minecraft uuid>|<profile name lowercase>" -> profile ID, so a known profile is recognized from the tab list alone. */
	public Map<String, String> cuteToId = new HashMap<>();

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("skyblock-progression.json"); }

	public static Store load() {
		try {
			Path f = file();
			if (Files.exists(f)) {
				Store s = GSON.fromJson(Files.readString(f, StandardCharsets.UTF_8), Store.class);
				if (s != null) { s.fix(); return s; }
			}
		} catch (Exception e) {
			SbpMod.LOG.warn("[Skyblock Progression] couldn't read the saved settings, starting fresh", e);
		}
		Store s = new Store();
		s.fix();
		return s;
	}

	private void fix() {
		if (token == null) token = "";
		if (signedInAs == null) signedInAs = "";
		if (profiles == null) profiles = new HashMap<>();
		if (cuteToId == null) cuteToId = new HashMap<>();
		if (playing == null) playing = "";
		for (Profile p : profiles.values()) p.fix();
	}

	private boolean dirty = false;
	public void markDirty() { dirty = true; }

	/** Writes the file if something changed (called every few seconds and when leaving a server). */
	public void saveIfDirty() {
		if (!dirty) return;
		dirty = false;
		try {
			Path f = file(), tmp = f.resolveSibling(f.getFileName() + ".tmp");
			Files.createDirectories(f.getParent());
			Files.writeString(tmp, GSON.toJson(this), StandardCharsets.UTF_8);
			try { Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
			catch (IOException atomicNotSupported) { Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING); }
		} catch (IOException e) {
			SbpMod.LOG.warn("[Skyblock Progression] couldn't save settings", e);
		}
	}

	public Profile profile(String id) { return profiles.computeIfAbsent(id, k -> new Profile()); }
}
