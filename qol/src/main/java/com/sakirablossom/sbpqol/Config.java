package com.sakirablossom.sbpqol;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

/** What is switched on, kept in config/skyblock-progression-qol.json. */
public final class Config {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("skyblock-progression-qol.json");

	/** The zoom key works. */
	public boolean zoom = true;
	/** How many times closer things look when the zoom key goes down. The mouse wheel changes it while the key is held. */
	public double zoomTimes = 4;
	/** The buttons over the chat box that pick where you talk. */
	public boolean chatButtons = true;
	/** A small number on the slot of everything that has a level in its name. */
	public boolean slotLevels = true;
	/** The wiki key in menus. */
	public boolean wiki = true;
	/** Chat tidy-up: for each kind of line, whether it is hidden. A kind that is not in here follows its own default. */
	public java.util.Map<String, Boolean> tidy = new java.util.HashMap<>();

	static Config load() {
		try {
			if (Files.exists(FILE)) { Config c = GSON.fromJson(Files.readString(FILE), Config.class); if (c != null) { c.zoomTimes = Math.clamp(c.zoomTimes, Zoom.LEAST, Zoom.MOST); if (c.tidy == null) c.tidy = new java.util.HashMap<>(); return c; } }
		} catch (Exception e) { QolMod.LOG.warn("Could not read {}: {}", FILE, e.toString()); }
		return new Config();
	}

	void save() {
		try { Files.createDirectories(FILE.getParent()); Files.writeString(FILE, GSON.toJson(this)); }
		catch (Exception e) { QolMod.LOG.warn("Could not write {}: {}", FILE, e.toString()); }
	}
}
