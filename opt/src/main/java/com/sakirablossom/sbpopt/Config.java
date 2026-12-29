package com.sakirablossom.sbpopt;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

/** What is switched on, kept in config/skyblock-progression-optimizations.json. */
public final class Config {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("skyblock-progression-optimizations.json");

	/** In a crowd, how many of the nearest players are drawn. 0: everyone. */
	public int players = 30;
	/** Other players' fishing lines and bobbers are not drawn. */
	/** The one line that says where the settings are has been shown. */
	public boolean greeted = false;
	public boolean hideRods = false;
	/** How many new particles a game tick may bring before the far ones are left out. 0: no limit. */
	public int particles = 150;
	/** Dungeon boost: 0 off, 1 leaves out what nobody looks at, 2 also damage numbers, far heads and most particles. */
	public int boost = 1;
	/** A small sign says who lags while it happens, and one line in the chat sums it up after a run. */
	public boolean lagSign = true, lagSummary = true;

	static Config load() {
		try {
			if (Files.exists(FILE)) { Config c = GSON.fromJson(Files.readString(FILE), Config.class); if (c != null) { c.players = Math.max(0, c.players); c.particles = Math.max(0, c.particles); c.boost = Math.clamp(c.boost, 0, 2); return c; } }
		} catch (Exception e) { OptMod.LOG.warn("Could not read {}: {}", FILE, e.toString()); }
		return new Config();
	}

	void save() {
		try { Files.createDirectories(FILE.getParent()); Files.writeString(FILE, GSON.toJson(this)); }
		catch (Exception e) { OptMod.LOG.warn("Could not write {}: {}", FILE, e.toString()); }
	}
}
