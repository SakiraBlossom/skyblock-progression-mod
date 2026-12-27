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
	}

	/** The mod's private key for the website (set after "Sign in with browser"). Empty when signed out. */
	public String token = "";
	public String signedInAs = "";
	public boolean debug = false;
	/** The one hello in the chat, with the way to the website for whoever wants it, was shown. */
	public boolean greeted = false;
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
		for (Profile p : profiles.values()) {
			if (p.skills == null) p.skills = new HashMap<>();
			if (p.colls == null) p.colls = new HashMap<>();
			if (p.facts == null) p.facts = new HashMap<>();
			if (p.sent == null) p.sent = new LinkedHashSet<>();
			if (p.queue == null) p.queue = new LinkedHashSet<>();
			if (p.cute == null) p.cute = "";
			if (p.mcUuid == null) p.mcUuid = "";
			if (p.mcName == null) p.mcName = "";
		}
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
