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
	private static final Pattern ONE_PAGE = Pattern.compile("(?:\\(1/1\\) )?Pets");
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("skyblock-progression-gui-pets.json");
	private static final Map<String, ItemStack> SEEN = new LinkedHashMap<>();
	private static boolean loaded = false;
	private static long told = 0;
	/** The pets menu was open at this time; since when it shows no pet as out; the pet that was put away last. */
	private static long menuAt = 0, idleSince = 0;
	private static String left = "";
	/** How many items in your inventory have the name of the pet that is out: one more right after the pets menu = it became an item. */
	private static String heldName = "";
	private static int held = 0;

	/** Name like "[Lvl 27] Rabbit" of the pet that is out, empty if there is none or we don't know yet. */
	public static String name = "";

	private Pets() {}

	private static String clean(String s) { return s.replaceAll("\u00A7.", "").replaceAll("[\u2726\u2B50\u272B]", "").trim(); }
	private static String kind(String s) { Matcher m = NAMED.matcher(clean(s)); return m.find() ? m.group(2).trim() : clean(s); }

	private static void out(String full) {
		String k = kind(full);
		name = clean(full); left = ""; idleSince = 0;
		ItemStack st = SEEN.get(k);
		Side.pet = st == null ? ItemStack.EMPTY : st;
	}
	/** The same pet, also when one of the two names has no level ("You summoned your Bee!"). */
	private static boolean same(String a, String b) { return NAMED.matcher(a).find() && NAMED.matcher(b).find() ? a.equals(b) : kind(a).equals(kind(b)); }
	private static void none() { if (!name.isEmpty()) left = name; name = ""; Side.pet = ItemStack.EMPTY; }
	/** Gone without a message in the chat, for example when a pet is turned into an item. The player list lags, so it may not bring it back. */
	private static void gone() { none(); told = System.currentTimeMillis(); idleSince = 0; }

	/** The pets menu shows them all; the one that is out says "Click to despawn". */
	static void menu(String title, ChestMenu menu) {
		if (!title.matches("(?:\\(\\d+/\\d+\\) )?Pets.*")) return;
		load();
		boolean fresh = false, any = false, out = false, nobody = false;
		menuAt = System.currentTimeMillis();
		for (int i = 0; i < menu.getRowCount() * 9; i++) {
			ItemStack st = menu.getSlot(i).getItem();
			if (st.isEmpty()) continue;
			if (!NAMED.matcher(clean(Items.name(st))).find()) { nobody |= Items.lore(st).stream().anyMatch(l -> clean(l).equals("Selected pet: None")); continue; }
			any = true;
			String k = kind(Items.name(st));
			boolean active = Items.lore(st).stream().anyMatch(l -> l.contains("Click to despawn"));
			ItemStack old = SEEN.get(k);
			if (old == null || active && !ItemStack.isSameItemSameComponents(old, st)) { SEEN.put(k, st.copy()); fresh = true; }
			if (active) { out = true; out(Items.name(st)); told = System.currentTimeMillis(); }
		}
		if (fresh) save();
		// All pets are on this one page and none of them is out. (With more pages or a search it can be somewhere else.) The items come one after the other, so wait a moment.
		if (out || name.isEmpty() || !(nobody || any && ONE_PAGE.matcher(clean(title)).matches())) { idleSince = 0; return; }
		if (idleSince == 0) idleSince = System.currentTimeMillis();
		else if (System.currentTimeMillis() - idleSince > 600) gone();
	}

	/** A pet that is turned into an item lands in your inventory, and the chat says nothing about "despawned". */
	static void items(Minecraft mc) {
		if (mc.player == null) return;
		int n = 0;
		if (!name.isEmpty()) for (int i = 0; i < 36; i++) { ItemStack st = mc.player.getInventory().getItem(i); if (!st.isEmpty() && NAMED.matcher(clean(Items.name(st))).find() && same(clean(Items.name(st)), name)) n++; }
		boolean more = name.equals(heldName) && n > held;
		heldName = name; held = n;
		if (more && System.currentTimeMillis() - menuAt < 10_000) gone();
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
		if (t.equals("No pet selected")) { none(); return; }
		if (!left.isEmpty() && NAMED.matcher(t).find() && same(t, left) && System.currentTimeMillis() - told < 30_000) return;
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
	public static void testReload() { SEEN.clear(); loaded = false; none(); told = 0; left = ""; idleSince = 0; }
}
