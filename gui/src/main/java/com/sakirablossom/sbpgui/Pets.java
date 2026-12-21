package com.sakirablossom.sbpgui;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Which pet is out right now. Only from what the game shows you anyway: the pets and equipment menus, the player list and the
 * messages when you or Autopet switch. The pictures of pets you have seen are remembered on this PC.
 */
public final class Pets {
	private static final Pattern NAMED = Pattern.compile("^\\[Lvl (\\d+)] (.+)$");
	private static final Pattern SUMMON = Pattern.compile("^You summoned your (?:\\[Lvl \\d+] )?(.+?)!"), AWAY = Pattern.compile("^You despawned your .+!"), AUTO = Pattern.compile("^Autopet equipped your \\[Lvl \\d+] (.+?)!");
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("skyblock-progression-gui-pets.json");
	private static final Map<String, ItemStack> SEEN = new LinkedHashMap<>();
	private static boolean loaded = false;
	private static long told = 0;

	/** Name like "[Lvl 27] Rabbit" of the pet that is out, empty if there is none or we don't know yet. */
	public static String name = "";

	private Pets() {}

	private static String clean(String s) { return s.replaceAll("\u00A7.", "").replaceAll("[\u2726\u2B50\u272B]", "").trim(); }
	private static String kind(String s) { Matcher m = NAMED.matcher(clean(s)); return m.find() ? m.group(2).trim() : clean(s); }

	private static void out(String full) {
		String k = kind(full);
		name = clean(full);
		ItemStack st = SEEN.get(k);
		Side.pet = st == null ? ItemStack.EMPTY : st;
	}
	private static void none() { name = ""; Side.pet = ItemStack.EMPTY; }

	/** The pets menu shows them all; the one that is out says "Click to despawn". */
	static void menu(String title, ChestMenu menu) {
		if (!title.matches("(?:\\(\\d+/\\d+\\) )?Pets.*")) return;
		load();
		boolean fresh = false;
		for (int i = 0; i < menu.getRowCount() * 9; i++) {
			ItemStack st = menu.getSlot(i).getItem();
			if (st.isEmpty() || !NAMED.matcher(clean(Items.name(st))).find()) continue;
			String k = kind(Items.name(st));
			boolean active = Items.lore(st).stream().anyMatch(l -> l.contains("Click to despawn"));
			ItemStack old = SEEN.get(k);
			if (old == null || active && !ItemStack.isSameItemSameComponents(old, st)) { SEEN.put(k, st.copy()); fresh = true; }
			if (active) { out(Items.name(st)); told = System.currentTimeMillis(); }
		}
		if (fresh) save();
	}

	/** The equipment menu shows the pet that is out. */
	static void equipped(ItemStack st) {
		load();
		if (st.isEmpty() || !NAMED.matcher(clean(Items.name(st))).find()) { none(); return; }
		String k = kind(Items.name(st));
		if (!SEEN.containsKey(k)) { SEEN.put(k, st.copy()); save(); }
		name = clean(Items.name(st));
		Side.pet = st;
	}

	/** A message in the chat: only read, never changed. */
	public static void chat(String text) {
		String t = clean(text);
		Matcher m;
		if ((m = AUTO.matcher(t)).find() || (m = SUMMON.matcher(t)).find()) { load(); out(m.group(1)); told = System.currentTimeMillis(); }
		else if (AWAY.matcher(t).find()) { none(); told = System.currentTimeMillis(); }
	}

	/** The player list has a line with your pet. It lags a little, so messages count more for a few seconds. */
	static void list(Minecraft mc) {
		if (mc.getConnection() == null || System.currentTimeMillis() - told < 5000) return;
		for (var p : mc.getConnection().getListedOnlinePlayers()) {
			var c = p.getTabListDisplayName();
			if (c != null) line(c.getString());
		}
	}
	/** One line of the player list. */
	public static void line(String s) {
		String t = clean(s);
		if (NAMED.matcher(t).find() && !t.equals(name)) { load(); out(t); }
	}

	private static void load() {
		var level = Minecraft.getInstance().level;
		if (loaded || level == null) return;
		loaded = true;
		try {
			if (!Files.exists(FILE)) return;
			var ops = level.registryAccess().createSerializationContext(JsonOps.INSTANCE);
			for (Map.Entry<String, JsonElement> e : JsonParser.parseString(Files.readString(FILE)).getAsJsonObject().entrySet())
				ItemStack.CODEC.parse(ops, e.getValue()).result().ifPresent(st -> SEEN.putIfAbsent(e.getKey(), st));
		} catch (Exception e) { GuiMod.LOG.warn("Couldn't read the pet pictures", e); }
	}
	private static void save() {
		var level = Minecraft.getInstance().level;
		if (level == null) return;
		try {
			var ops = level.registryAccess().createSerializationContext(JsonOps.INSTANCE);
			JsonObject o = new JsonObject();
			SEEN.forEach((k, st) -> ItemStack.CODEC.encodeStart(ops, st).result().ifPresent(j -> o.add(k, j)));
			Files.writeString(FILE, o.toString());
		} catch (Exception e) { GuiMod.LOG.warn("Couldn't save the pet pictures", e); }
	}
	/** For the automatic tests: forget everything and read the file again. */
	public static void testReload() { SEEN.clear(); loaded = false; none(); told = 0; }
}
