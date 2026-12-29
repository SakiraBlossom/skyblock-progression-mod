package com.sakirablossom.sbpgui;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.GZIPInputStream;

/**
 * Every SkyBlock item and every way to get it: crafting, the forge, sellers, trades, Kat, what drops it. The list is made from the NotEnoughUpdates
 * repository (MIT licence, see recipes-licence.txt and tools/recipes) and comes with the mod, so nothing is asked from the internet.
 * It is read once, on another thread, the first time it is needed.
 */
public final class Recipes {
	private Recipes() {}

	enum Group {
		ALL("Everything", "NETHER_STAR"), WEAPONS("Weapons", "ASPECT_OF_THE_END"), TOOLS("Tools", "DIAMOND_PICKAXE"), ARMOR("Armor and equipment", "DIAMOND_CHESTPLATE"), ACCESSORIES("Accessories", "SPEED_TALISMAN"),
		PETS("Pets", "WOLF;4"), MINIONS("Minions", "COBBLESTONE_GENERATOR_1"), BOOKS("Enchantments and potions", "SHARPNESS;5"), OTHER("Materials and everything else", "ENCHANTED_DIAMOND");
		final String label, icon;
		Group(String label, String icon) { this.label = label; this.icon = icon; }
	}

	/** So many of one item. */
	record Part(String id, double n) {
		static Part of(String s) { int i = s.lastIndexOf(':'); return new Part(s.substring(0, i), Double.parseDouble(s.substring(i + 1))); }
		boolean coins() { return id.equals("SKYBLOCK_COIN"); }
	}

	/** One way to get an item. c = craft, f = forge, s = a seller, t = trade, k = Kat, d = dropped by, b = two books in an anvil, w = in the item's own words. */
	static final class Way {
		final char kind;
		/** What it takes. For crafting nine places, some of them null. */
		Part[] in = {};
		int count = 1, seconds;
		long coins;
		String who = "", words = "";
		Way(char kind) { this.kind = kind; }
		/** Everything it takes, each item once. */
		Map<String, Double> needs() {
			Map<String, Double> all = new LinkedHashMap<>();
			for (Part p : in) if (p != null) all.merge(p.id(), p.n(), Double::sum);
			return all;
		}
	}

	static final class Item {
		String id, name, plain, base, own, head, page, need; int color; boolean glint; String[] lore = {};
		List<Way> ways = List.of();
		Group group = Group.OTHER;
		private ItemStack stack; private boolean dressed;
		/** The recipe for a crafting grid, or null. */
		Way craft() { for (Way w : ways) if (w.kind == 'c') return w; return null; }
		/** Its name in a list; a pet with its rarity, since that is all that sets it apart from the others. */
		String called() { if (group != Group.PETS) return plain; Rarity r = Items.rarity(stack()); return r == null ? plain : r.label + " " + plain; }
		/** The last line of its text: how rare it is and what it is. */
		String kind() { return lore.length == 0 ? "" : plain(lore[lore.length - 1]); }
		ItemStack stack() {
			if (stack == null || !dressed && !own.isEmpty() && has(own)) stack = build(this);
			return stack;
		}
	}
	/** Where somebody stands, or where a monster lives. */
	record Place(String island, double x, double y, double z, int level) {}

	private static volatile boolean ready = false, started = false;
	private static Map<String, Item> items = Map.of();
	private static List<Item> sorted = List.of();
	private static Map<String, List<Item>> uses = Map.of();
	static Map<String, Place> people = Map.of(), mobs = Map.of();

	private static String plain(String s) { return s.replaceAll("\u00A7.", "").trim(); }
	/** Signs that only Hypixel's own resource pack can draw have no place in a name. */
	private static String bare(String s) { return s.replaceAll("[\\uE000-\\uF8FF] ?", ""); }

	/** True when the list is there; the first call starts reading it. */
	static boolean ready() {
		if (!started) { started = true; Thread t = new Thread(Recipes::read, "Skyblock Progression recipes"); t.setDaemon(true); t.start(); }
		return ready;
	}
	static Item get(String id) { return ready() ? items.get(id) : null; }
	/** An item by the name people read, like "Lapis Lazuli": the first one that has it (the plain item, not a builder's copy). */
	static Item named(String name) {
		if (!ready()) return null;
		Item best = null;
		for (Item i : sorted) if (i.plain.equalsIgnoreCase(name) && (best == null || i.id.length() < best.id.length())) best = i;
		return best;
	}
	/** What can be made with it. */
	static List<Item> uses(String id) { return uses.getOrDefault(id, List.of()); }
	static int size() { return sorted.size(); }

	private static void read() {
		try (var in = new InputStreamReader(new GZIPInputStream(Recipes.class.getResourceAsStream("/recipes.json.gz")), StandardCharsets.UTF_8)) {
			JsonObject all = JsonParser.parseReader(in).getAsJsonObject();
			Map<String, Item> byId = new HashMap<>(12000);
			List<Item> list = new ArrayList<>();
			for (JsonElement e : all.getAsJsonArray("items")) {
				JsonArray a = e.getAsJsonArray();
				Item i = new Item();
				i.id = a.get(0).getAsString(); i.name = bare(a.get(1).getAsString()); i.plain = plain(i.name); i.base = a.get(2).getAsString(); i.own = a.get(3).getAsString(); i.head = a.get(4).getAsString();
				i.color = a.get(5).getAsInt(); i.glint = a.get(6).getAsInt() != 0; i.lore = a.get(7).getAsString().split("\n", -1); i.page = a.get(8).getAsString(); i.need = a.get(9).getAsString();
				i.group = group(i);
				byId.put(i.id, i); list.add(i);
			}
			Map<String, List<Item>> made = new HashMap<>();
			for (var e : all.getAsJsonObject("ways").entrySet()) {
				Item i = byId.get(e.getKey());
				i.ways = new ArrayList<>();
				for (JsonElement w : e.getValue().getAsJsonArray()) i.ways.add(way(w.getAsJsonArray()));
				i.ways.sort(Comparator.comparingInt((Way w) -> "cftksbdw".indexOf(w.kind)).thenComparingDouble(w -> w.kind == 'd' ? -chance(w.words) : 0));
				for (Way w : i.ways) for (String id : w.needs().keySet()) { List<Item> l = made.computeIfAbsent(id, k -> new ArrayList<>()); if (l.isEmpty() || l.getLast() != i) l.add(i); }
			}
			Map<String, Place> who = new HashMap<>(), what = new HashMap<>();
			for (var e : all.getAsJsonObject("people").entrySet()) { JsonArray a = e.getValue().getAsJsonArray(); who.put(e.getKey(), new Place(a.get(0).getAsString(), a.get(1).getAsDouble(), a.get(2).getAsDouble(), a.get(3).getAsDouble(), 0)); }
			for (var e : all.getAsJsonObject("mobs").entrySet()) { JsonArray a = e.getValue().getAsJsonArray(); what.put(e.getKey(), new Place(a.get(0).getAsString(), 0, 0, 0, a.get(1).getAsInt())); }
			Comparator<Item> order = Comparator.comparing((Item i) -> i.group).thenComparing(i -> key(i.plain)).thenComparing(i -> i.id);
			list.sort(order);
			for (List<Item> l : made.values()) l.sort(order);
			items = byId; sorted = list; uses = made; people = who; mobs = what;
			ready = true;
		} catch (Exception e) { GuiMod.LOG.warn("Couldn't read the recipes", e); }
	}

	private static Way way(JsonArray a) {
		Way w = new Way(a.get(0).getAsString().charAt(0));
		switch (w.kind) {
			case 'c' -> { JsonArray g = a.get(1).getAsJsonArray(); w.in = new Part[9]; for (int i = 0; i < 9; i++) { String s = g.get(i).getAsString(); w.in[i] = s.isEmpty() ? null : Part.of(s); } w.count = a.get(2).getAsInt(); }
			case 'f' -> { w.in = parts(a.get(1)); w.count = a.get(2).getAsInt(); w.seconds = a.get(3).getAsInt(); }
			case 's' -> { w.who = a.get(1).getAsString(); w.in = parts(a.get(2)); w.count = a.get(3).getAsInt(); }
			case 't' -> { w.in = parts(a.get(1)); w.count = a.get(2).getAsInt(); }
			case 'k' -> { Part[] more = parts(a.get(2)); w.in = new Part[more.length + 1]; w.in[0] = new Part(a.get(1).getAsString(), 1); System.arraycopy(more, 0, w.in, 1, more.length); w.coins = a.get(3).getAsLong(); w.seconds = a.get(4).getAsInt(); }
			case 'd' -> { w.who = a.get(1).getAsString(); w.words = a.get(2).getAsString(); }
			case 'b' -> w.in = new Part[]{new Part(a.get(1).getAsString(), 2)};
			default -> w.words = a.get(1).getAsString();
		}
		return w;
	}
	private static Part[] parts(JsonElement e) { JsonArray a = e.getAsJsonArray(); Part[] p = new Part[a.size()]; for (int i = 0; i < p.length; i++) p[i] = Part.of(a.get(i).getAsString()); return p; }
	private static double chance(String s) { try { return Double.parseDouble(s.replaceAll("[^\\d.]", "")); } catch (NumberFormatException e) { return -1; } }

	private static final Pattern LAST = Pattern.compile(" ([IVX]+|\\d+)$");
	/** Names in order, and "Minion X" after "Minion IX". */
	private static String key(String name) {
		Matcher m = LAST.matcher(name);
		return m.find() ? name.substring(0, m.start()).toLowerCase(Locale.ROOT) + String.format(" %04d", number(m.group(1))) : name.toLowerCase(Locale.ROOT);
	}
	private static int number(String s) {
		if (Character.isDigit(s.charAt(0))) return Math.min(9999, Integer.parseInt(s.length() > 4 ? "9999" : s));
		int n = 0, last = 0;
		for (int i = s.length() - 1; i >= 0; i--) { int v = switch (s.charAt(i)) { case 'I' -> 1; case 'V' -> 5; default -> 10; }; n += v < last ? -v : v; last = Math.max(last, v); }
		return n;
	}

	private static final Pattern WEAPON = Pattern.compile("\\b(SWORD|LONGSWORD|DAGGER|BOW|ARROW|WAND|STAFF|DEPLOYABLE|FISHING WEAPON)\\b"), TOOL = Pattern.compile("\\b(PICKAXE|DRILL|AXE|SHOVEL|HOE|GAUNTLET|SHEARS|CHISEL|VACUUM|TOOL|FISHING ROD|LASSO|WATERING CAN|ROD PART)\\b"),
		WORN = Pattern.compile("\\b(HELMET|CHESTPLATE|LEGGINGS|BOOTS|NECKLACE|CLOAK|BELT|GLOVES|BRACELET)\\b"), CHARM = Pattern.compile("\\b(ACCESSORY|HATCESSORY)\\b"), TIER = Pattern.compile("(?:.* )?(?:COMMON|UNCOMMON|RARE|EPIC|LEGENDARY|MYTHIC|DIVINE|SPECIAL|SUPREME|ULTIMATE)\\b.*");
	private static Group group(Item i) {
		if (i.id.contains("_GENERATOR_") && !i.id.contains("UPGRADE")) return Group.MINIONS;
		if (i.id.matches("[A-Z_]+;[0-9]") && i.plain.endsWith(" Pet")) return Group.PETS;
		if (i.base.equals("enchanted_book") || i.id.startsWith("POTION_")) return Group.BOOKS;
		String kind = i.kind();
		if (!TIER.matcher(kind).matches()) return Group.OTHER;
		return CHARM.matcher(kind).find() ? Group.ACCESSORIES : WORN.matcher(kind).find() ? Group.ARMOR : TOOL.matcher(kind).find() ? Group.TOOLS : WEAPON.matcher(kind).find() ? Group.WEAPONS : Group.OTHER;
	}

	// ---------- the item as the game shows it ----------

	/** Is this picture there? Hypixel's own pictures come with the resource pack of the server. */
	private static boolean has(String model) {
		Identifier i = Identifier.tryParse(model);
		return i != null && Minecraft.getInstance().getResourceManager().getResource(Identifier.fromNamespaceAndPath(i.getNamespace(), "items/" + i.getPath() + ".json")).isPresent();
	}
	private static JsonObject line(String text) { JsonObject o = new JsonObject(); o.addProperty("text", text); o.addProperty("italic", false); o.addProperty("color", "white"); return o; }
	private static ItemStack build(Item i) {
		var level = Minecraft.getInstance().level;
		if (level == null) return ItemStack.EMPTY;
		JsonObject c = new JsonObject(), o = new JsonObject();
		c.add("minecraft:custom_name", line(i.name));
		JsonArray lore = new JsonArray();
		for (String l : i.lore) lore.add(line(l));
		c.add("minecraft:lore", lore);
		JsonObject id = new JsonObject(); id.addProperty("id", i.id); c.add("minecraft:custom_data", id);
		if (i.color >= 0) c.addProperty("minecraft:dyed_color", i.color);
		if (i.glint) c.addProperty("minecraft:enchantment_glint_override", true);
		if (!i.head.isEmpty() && i.base.equals("player_head")) {
			String skin = "{\"textures\":{\"SKIN\":{\"url\":\"http://textures.minecraft.net/texture/" + i.head + "\"}}}";
			JsonObject p = new JsonObject(), t = new JsonObject(); JsonArray ps = new JsonArray();
			t.addProperty("name", "textures"); t.addProperty("value", Base64.getEncoder().encodeToString(skin.getBytes(StandardCharsets.UTF_8))); ps.add(t); p.add("properties", ps);
			c.add("minecraft:profile", p);
		}
		JsonObject hide = new JsonObject(); JsonArray hidden = new JsonArray();
		for (String h : new String[]{"attribute_modifiers", "dyed_color", "potion_contents", "jukebox_playable", "map_id", "enchantments", "stored_enchantments", "fireworks"}) hidden.add("minecraft:" + h);
		hide.add("hidden_components", hidden); c.add("minecraft:tooltip_display", hide);
		i.dressed = !i.own.isEmpty() && has(i.own);
		if (i.dressed) c.addProperty("minecraft:item_model", i.own);
		Identifier base = Identifier.withDefaultNamespace(i.base);
		o.addProperty("id", BuiltInRegistries.ITEM.containsKey(base) ? base.toString() : "minecraft:paper"); o.addProperty("count", 1); o.add("components", c);
		var made = ItemStack.CODEC.parse(level.registryAccess().createSerializationContext(JsonOps.INSTANCE), o);
		if (made.error().isPresent() && !warned) { warned = true; GuiMod.LOG.warn("An item of the recipe book can't be shown: {}: {}", i.id, made.error().get().message()); }
		return made.result().orElseGet(() -> new ItemStack(BuiltInRegistries.ITEM.getValue(BuiltInRegistries.ITEM.containsKey(base) ? base : Identifier.withDefaultNamespace("paper"))));
	}
	private static boolean warned = false;

	// ---------- what you have ----------

	private static final Pattern ID = Pattern.compile("(?<![A-Za-z_])id:\"([A-Za-z0-9_:;.-]+)\""), PET = Pattern.compile("\"type\":\"([A-Z_]+)\".*?\"tier\":\"([A-Z]+)\"|\"tier\":\"([A-Z]+)\".*?\"type\":\"([A-Z_]+)\""), ENCHANT = Pattern.compile("enchantments:\\{\"?([a-z_]+)\"?:(\\d+)\\}");
	private static final List<String> TIERS = List.of("COMMON", "UNCOMMON", "RARE", "EPIC", "LEGENDARY", "MYTHIC");
	/** The item's SkyBlock name as the list writes it. */
	static String id(ItemStack st) {
		if (st.isEmpty()) return "";
		String data = String.valueOf(st.get(DataComponents.CUSTOM_DATA));
		Matcher m = ID.matcher(data);
		if (!m.find()) return BuiltInRegistries.ITEM.getKey(st.getItem()).getPath().toUpperCase(Locale.ROOT);
		String id = m.group(1);
		if (id.equals("PET")) { Matcher p = PET.matcher(data.replace("\\\"", "\"")); if (p.find()) { String type = p.group(1) != null ? p.group(1) : p.group(4), tier = p.group(2) != null ? p.group(2) : p.group(3); return type + ";" + Math.max(0, TIERS.indexOf(tier)); } }
		if (id.equals("ENCHANTED_BOOK")) { Matcher b = ENCHANT.matcher(data); if (b.find()) return b.group(1).toUpperCase(Locale.ROOT) + ";" + b.group(2); }
		return id.replace(':', '-');
	}

	private static Map<String, Long> have = Map.of();
	private static long counted = 0;
	/** The names of the items on a remembered page, so they are read only once. */
	private static final Map<List<ItemStack>, String[]> NAMES = new IdentityHashMap<>();
	/** Everything you have: with you, in your storage and in your sacks (as far as you had them open once). Counted again about once a second. */
	static Map<String, Long> have() {
		long now = System.currentTimeMillis();
		if (now - counted < 900 && now >= counted) return have;
		counted = now;
		Map<String, Long> all = new HashMap<>();
		var me = Minecraft.getInstance().player;
		if (me == null) return have = all;
		for (int i = 0; i < 36; i++) { ItemStack st = me.getInventory().getItem(i); if (!st.isEmpty()) all.merge(id(st), (long) st.getCount(), Long::sum); }
		if (NAMES.size() > 200) NAMES.clear();
		for (Vault.Kind kind : Vault.Kind.values()) for (Vault.Page p : Vault.pages(kind)) {
			String[] ids = NAMES.computeIfAbsent(p.items, l -> l.stream().map(Recipes::id).toArray(String[]::new));
			for (int i = 0; i < ids.length && i < p.items.size(); i++) {
				long n = kind == Vault.Kind.SACKS ? i < p.amounts.size() ? p.amounts.get(i) : 0 : p.items.get(i).getCount();
				if (!ids[i].isEmpty() && n > 0) all.merge(ids[i], n, Long::sum);
			}
		}
		return have = all;
	}
	/** Do you have everything for one of its crafting recipes? */
	static boolean can(Item i) {
		Map<String, Long> have = have();
		ways:
		for (Way w : i.ways) {
			if (w.kind != 'c') continue;
			for (var e : w.needs().entrySet()) if (have.getOrDefault(e.getKey(), 0L) < e.getValue()) continue ways;
			return true;
		}
		return false;
	}

	// ---------- the list, as you search it: the window beside the crafting grid and the book share it ----------

	static String query = "";
	static Group group = Group.ALL;
	static boolean onlyCan = false;
	static int page = 0;
	private static List<Item> found = List.of();
	private static String asked = null;

	static List<Item> list() {
		if (!ready()) return List.of();
		String now = query + "\n" + group + "\n" + onlyCan + (onlyCan ? System.currentTimeMillis() / 1500 : "");
		if (now.equals(asked)) return found;
		asked = now;
		String q = query.toLowerCase(Locale.ROOT).trim();
		List<Item> first = new ArrayList<>(), then = new ArrayList<>(), last = new ArrayList<>();
		for (Item i : sorted) {
			if (group != Group.ALL && i.group != group || onlyCan && !can(i)) continue;
			if (q.isEmpty()) { first.add(i); continue; }
			String n = i.plain.toLowerCase(Locale.ROOT);
			if (n.startsWith(q)) first.add(i); else if (n.contains(q) || i.id.toLowerCase(Locale.ROOT).contains(q.replace(' ', '_'))) then.add(i);
			else if (q.length() > 2) for (String l : i.lore) if (plain(l).toLowerCase(Locale.ROOT).contains(q)) { last.add(i); break; }
		}
		first.addAll(then); first.addAll(last);
		return found = first;
	}

	/** 12, 1.5k, 2.5M: for prices and amounts. */
	static String brief(double n) { return n < 10_000 ? n == Math.rint(n) ? String.format(Locale.ROOT, "%,d", (long) n) : String.format(Locale.ROOT, "%.1f", n) : Vault.brief((long) n); }
	/** 20h, 5 days, 45m */
	static String time(int s) { return s >= 172_800 ? s / 86_400 + " days" : s >= 3600 ? s / 3600 + "h" + (s % 3600 >= 60 ? " " + s % 3600 / 60 + "m" : "") : s >= 60 ? s / 60 + "m" : s + "s"; }

	// ---------- for the tests ----------

	public static boolean testReady() { return ready(); }
	/** Builds every item once: how many there are, how many have a way, how many can't be shown, which pictures the game doesn't know. */
	public static String testAll() {
		int ways = 0, bad = 0; var unknown = new java.util.TreeSet<String>();
		for (Item i : sorted) {
			if (!i.ways.isEmpty()) ways++;
			if (!BuiltInRegistries.ITEM.containsKey(Identifier.withDefaultNamespace(i.base))) unknown.add(i.base);
			if (i.stack().isEmpty() || !Items.name(i.stack()).equals(i.plain)) bad++;
		}
		int missing = 0; for (Item i : sorted) for (Way w : i.ways) for (Part p : w.in) if (p != null && !p.coins() && !items.containsKey(p.id())) missing++;
		return sorted.size() + " items, " + ways + " with a way, " + bad + " can't be shown, " + missing + " unknown parts, unknown pictures " + unknown;
	}
	public static String testFind(String q, String g, boolean can) { query = q; group = Group.valueOf(g); onlyCan = can; asked = null; counted = 0; List<Item> l = list(); String s = l.size() + ": " + l.stream().limit(5).map(i -> i.plain).toList(); return s; }
	public static String testId(ItemStack st) { return id(st); }
}
