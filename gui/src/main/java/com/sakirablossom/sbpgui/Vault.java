package com.sakirablossom.sbpgui;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.world.item.ItemStack;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * What the pages of your storage and your sacks held when you last had them open, remembered on this PC for each SkyBlock profile.
 * The mod only writes down what you open yourself; it never opens anything on its own. What goes into and out of your sacks
 * in between is read from Hypixel's "[Sacks]" messages.
 */
public final class Vault {
	enum Kind { STORAGE, SACKS }

	/** One ender chest page, one backpack, or one sack. */
	static final class Page {
		final Kind kind; final String key;
		String name = "";
		int order;
		ItemStack icon = ItemStack.EMPTY;
		boolean seen = false;
		/** Everything in it, free places included. For a sack also how many of each there are (kinds you have none of stay in the list with 0). */
		List<ItemStack> items = new ArrayList<>();
		List<Long> amounts = new ArrayList<>();
		Page(Kind kind, String key) { this.kind = kind; this.key = key; }
		int filled() { int n = 0; for (ItemStack s : items) if (!s.isEmpty()) n++; return n; }
		long total() { long n = 0; for (long a : amounts) n += a; return n; }
	}

	static final Pattern ENDER = Pattern.compile("Ender Chest(?: \\((\\d+)/\\d+\\))?"), BACKPACK = Pattern.compile(".*Backpack.*\\((?:Slot #)?(\\d+)(?:/\\d+)?\\)"),
		OVERVIEW = Pattern.compile("Storage(?: \\(\\d+/\\d+\\))?"), SACK = Pattern.compile("(?:\\(\\d+/\\d+\\) )?([\\w' -]+) Sacks?(?: \\(\\d+/\\d+\\))?");
	private static final Pattern STORED = Pattern.compile("(?:Stored|Amount): ([\\d,]+)"), GEMS = Pattern.compile("(?:Rough|Flawed|Fine): ([\\d,]+)"), CHANGE = Pattern.compile("([+-])([\\d,]+) (.+?) \\(([^()]*)\\)");
	private static final Pattern SIZE = Pattern.compile("^(?:Beginner|Small|Medium|Large|Greater|Giant|Massive|Bronze|Silver) ");

	private static final Map<Kind, Map<String, Page>> PAGES = new EnumMap<>(Kind.class);
	private static String place = null;

	private Vault() {}

	/** The sort of menu this title belongs to, or null: not one of these. */
	static Kind kind(String title, int size) {
		if (size < 18) return null;
		if (title.equals("Sack of Sacks")) return Kind.SACKS;
		if (OVERVIEW.matcher(title).matches() || ENDER.matcher(title).matches() || BACKPACK.matcher(title).matches()) return Kind.STORAGE;
		return SACK.matcher(title).matches() && size >= 36 ? Kind.SACKS : null;
	}

	/** Which page this menu is; null when it is the overview of all of them. */
	static String key(String title) {
		if (title.equals("Sack of Sacks") || OVERVIEW.matcher(title).matches()) return null;
		Matcher m = ENDER.matcher(title);
		if (m.matches()) return "E" + (m.group(1) == null ? "1" : m.group(1));
		if ((m = BACKPACK.matcher(title)).matches()) return "B" + m.group(1);
		return sack(title);
	}

	/** Sacks of one kind share what is in them, whatever their size: "Large Combat Sack" and "Combat Sack" are the same thing. */
	static String sack(String name) {
		String s = name.replaceAll("\\([^)]*\\)", "").trim();
		Matcher m = SIZE.matcher(s);
		// the trophy sacks are the exception: bronze and silver are two different sacks
		if (m.find() && !s.contains("Trophy")) s = s.substring(m.end());
		s = s.replaceAll("(?i) sacks?$", "").trim();
		return s.toLowerCase(Locale.ROOT).replaceAll("s$", "").replaceAll("[^a-z0-9]+", "-");
	}

	static int order(String key) {
		try { return (key.charAt(0) == 'E' ? 0 : 100) + Integer.parseInt(key.substring(1)); } catch (RuntimeException e) { return 999; }
	}

	/** How many of an item a sack holds, from its description; -1 when it is a button. */
	static long amount(ItemStack st) {
		if (st.isEmpty() || Items.filler(st)) return -1;
		long gems = -1;
		for (String l : Items.lore(st)) {
			Matcher m = STORED.matcher(l);
			if (m.find()) return number(m.group(1));
			if ((m = GEMS.matcher(l)).find()) gems = Math.max(0, gems) + number(m.group(1));
		}
		return gems;
	}
	private static long number(String s) { try { return Long.parseLong(s.replace(",", "")); } catch (NumberFormatException e) { return 0; } }

	/** 950, 1.2k, 45k, 3.4M */
	static String brief(long n) {
		if (n < 1000) return Long.toString(n);
		double v = n < 1_000_000 ? n / 1e3 : n / 1e6;
		String s = v < 10 ? String.format(Locale.ROOT, "%.1f", Math.floor(v * 10) / 10) : Long.toString((long) v);
		return (s.endsWith(".0") ? s.substring(0, s.length() - 2) : s) + (n < 1_000_000 ? "k" : "M");
	}

	// ---------- the pages ----------

	static List<Page> pages(Kind kind) {
		load();
		List<Page> out = new ArrayList<>(PAGES.computeIfAbsent(kind, k -> new LinkedHashMap<>()).values());
		out.sort(Comparator.comparingInt((Page p) -> p.order).thenComparing(p -> p.name));
		return out;
	}

	static Page page(Kind kind, String key) {
		load();
		return PAGES.computeIfAbsent(kind, k -> new LinkedHashMap<>()).computeIfAbsent(key, k -> {
			Page p = new Page(kind, key);
			p.order = kind == Kind.STORAGE ? order(key) : 0;
			p.name = kind == Kind.STORAGE ? (key.startsWith("E") ? "Ender Chest " : "Backpack ") + key.substring(1) : key;
			return p;
		});
	}

	/** Only these are still there: a backpack or a sack you took out is forgotten. */
	static void only(Kind kind, java.util.Set<String> keys) {
		var all = PAGES.get(kind);
		if (all == null) return;
		for (var it = all.keySet().iterator(); it.hasNext(); ) {
			String k = it.next();
			if (keys.contains(k)) continue;
			it.remove();
			try { Files.deleteIfExists(file(kind, k)); } catch (Exception e) { GuiMod.LOG.warn("Couldn't forget a page of the storage", e); }
		}
	}

	/** Writes down what a page holds right now. Returns whether something was different. */
	static boolean keep(Page p, List<ItemStack> items, List<Long> amounts) {
		boolean same = p.seen && items.size() == p.items.size() && amounts.equals(p.amounts);
		for (int i = 0; same && i < items.size(); i++) if (!ItemStack.matches(items.get(i), p.items.get(i))) same = false;
		if (same) return false;
		p.items = new ArrayList<>();
		for (ItemStack st : items) p.items.add(st.copy());
		p.amounts = new ArrayList<>(amounts);
		p.seen = true;
		return true;
	}

	// ---------- "[Sacks] +56 items" ----------

	/** Hypixel lists what went in and out in the text you see when you point at the message: "+56 Enchanted Bone (Combat Sack)". */
	static void chat(Component message) {
		if (!message.getString().replaceAll("\u00A7.", "").startsWith("[Sacks]")) return;
		var seen = new java.util.HashSet<String>();
		List<Component> open = new ArrayList<>(List.of(message));
		for (int i = 0; i < open.size() && i < 200; i++) {
			Component c = open.get(i);
			open.addAll(c.getSiblings());
			if (c.getStyle().getHoverEvent() instanceof HoverEvent.ShowText t && seen.add(t.value().getString())) changed(t.value().getString().replaceAll("\u00A7.", ""));
		}
	}

	static void changed(String text) {
		for (String line : text.split("\n")) {
			Matcher m = CHANGE.matcher(line);
			if (!m.find()) continue;
			long n = number(m.group(2)) * (m.group(1).equals("-") ? -1 : 1);
			for (String sack : m.group(4).split(", ?")) {
				Page p = PAGES.getOrDefault(Kind.SACKS, Map.of()).get(sack(sack));
				if (p == null || !p.seen) continue;
				for (int i = 0; i < p.items.size() && i < p.amounts.size(); i++) if (Items.name(p.items.get(i)).equals(m.group(3).trim())) { p.amounts.set(i, Math.max(0, p.amounts.get(i) + n)); dirty.add(p); }
			}
		}
	}
	private static final java.util.Set<Page> dirty = new java.util.HashSet<>();
	/** Now and then, not at every message: the changed sacks go to the disk. */
	static void tick(long ticks) { if (ticks % 600 == 0 && !dirty.isEmpty()) { for (Page p : dirty) save(p); dirty.clear(); } }

	// ---------- on the disk: one small file for each page ----------

	/** One folder for each player and SkyBlock profile; the profile's name stands in the player list. */
	private static String where() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) return null;
		String profile = "";
		if (mc.getConnection() != null) for (var p : mc.getConnection().getOnlinePlayers()) {
			if (p.getTabListDisplayName() == null) continue;
			String s = p.getTabListDisplayName().getString().replaceAll("\u00A7.", "").trim();
			if (s.startsWith("Profile: ")) { profile = s.substring(9).replaceAll("[^A-Za-z]", "").toLowerCase(Locale.ROOT); break; }
		}
		if (profile.isEmpty()) return place != null ? place : mc.player.getUUID() + "/profile";      // the list is not there yet: stay where we are
		return mc.player.getUUID() + "/" + profile;
	}
	private static Path root() { return FabricLoader.getInstance().getConfigDir().resolve("skyblock-progression-gui-storage"); }
	private static Path file(Kind kind, String key) { return root().resolve(place).resolve(kind.name().toLowerCase(Locale.ROOT) + "-" + key.replaceAll("[^A-Za-z0-9-]", "_") + ".json"); }

	private static void load() {
		var level = Minecraft.getInstance().level;
		String now = where();
		if (level == null || now == null || now.equals(place)) return;
		place = now;
		PAGES.clear(); dirty.clear();
		Path dir = root().resolve(place);
		if (!Files.isDirectory(dir)) return;
		var ops = level.registryAccess().createSerializationContext(JsonOps.INSTANCE);
		try (var all = Files.list(dir)) {
			for (Path f : all.filter(x -> x.toString().endsWith(".json")).toList()) {
				try {
					JsonObject o = JsonParser.parseString(Files.readString(f)).getAsJsonObject();
					Page p = new Page(Kind.valueOf(o.get("kind").getAsString()), o.get("key").getAsString());
					p.name = o.get("name").getAsString(); p.order = o.get("order").getAsInt(); p.seen = o.get("seen").getAsBoolean();
					p.icon = stack(ops, o.get("icon"));
					for (JsonElement e : o.getAsJsonArray("items")) p.items.add(stack(ops, e));
					for (JsonElement e : o.getAsJsonArray("amounts")) p.amounts.add(e.getAsLong());
					PAGES.computeIfAbsent(p.kind, k -> new LinkedHashMap<>()).put(p.key, p);
				} catch (RuntimeException | java.io.IOException e) { GuiMod.LOG.warn("Couldn't read {}", f.getFileName(), e); }
			}
		} catch (java.io.IOException e) { GuiMod.LOG.warn("Couldn't read the remembered storage", e); }
	}
	private static ItemStack stack(com.mojang.serialization.DynamicOps<JsonElement> ops, JsonElement e) {
		return e == null || !e.isJsonObject() ? ItemStack.EMPTY : ItemStack.CODEC.parse(ops, e).result().orElse(ItemStack.EMPTY);
	}

	static void save(Page p) {
		var level = Minecraft.getInstance().level;
		if (level == null || place == null) return;
		try {
			var ops = level.registryAccess().createSerializationContext(JsonOps.INSTANCE);
			JsonObject o = new JsonObject();
			o.addProperty("kind", p.kind.name()); o.addProperty("key", p.key); o.addProperty("name", p.name); o.addProperty("order", p.order); o.addProperty("seen", p.seen);
			o.add("icon", json(ops, p.icon));
			JsonArray items = new JsonArray(), amounts = new JsonArray();
			for (ItemStack st : p.items) items.add(json(ops, st));
			for (long n : p.amounts) amounts.add(n);
			o.add("items", items); o.add("amounts", amounts);
			Path f = file(p.kind, p.key);
			Files.createDirectories(f.getParent());
			Files.writeString(f, o.toString());
		} catch (Exception e) { GuiMod.LOG.warn("Couldn't remember a page of the storage", e); }
	}
	private static JsonElement json(com.mojang.serialization.DynamicOps<JsonElement> ops, ItemStack st) {
		return st.isEmpty() ? JsonNull.INSTANCE : ItemStack.CODEC.encodeStart(ops, st).result().orElse(JsonNull.INSTANCE);
	}

	/** For the tests: forget what is in memory and read the files again; and what is known. */
	public static void testReload() { place = null; PAGES.clear(); load(); }
	public static String testState() {
		StringBuilder b = new StringBuilder();
		for (Kind k : Kind.values()) for (Page p : pages(k)) b.append(b.isEmpty() ? "" : " | ").append(p.key).append(' ').append(p.seen ? k == Kind.STORAGE ? p.filled() + "/" + p.items.size() : p.total() : "?");
		return b.toString();
	}
	public static void testChat(String hover) { changed(hover); }
}
