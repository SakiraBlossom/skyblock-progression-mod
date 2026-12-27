package com.sakirablossom.sbpqol;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * More lines under an item's own text, in SkyBlock: what it costs and when it was made.
 *
 * Prices come from Hypixel itself and from nobody else (SakiraBlossom's choice): the Bazaar list and the list of all items with their NPC sell
 * prices, both public and without a key. Hypixel's list of all auctions is too big to load in a game (about 56 MB), so this mod's own GitHub page
 * reads it once an hour and keeps the lowest Buy It Now price of every item in one small file (tools/prices, .github/workflows/prices.yml); the mod
 * loads that file. All of it only while you are in SkyBlock and look at items: the Bazaar at most every five minutes, the auction prices at most
 * every half hour, the item list once per game. Nothing about you is sent.
 *
 * The date is the one every SkyBlock item carries in its own data ("timestamp"). A name is not stored on ordinary items, so none is shown;
 * /sbpqol item writes down what the item in your hand carries, so names can be added for the kinds of items that do store one.
 */
public final class Tips {
	private Tips() {}

	private static final String BAZAAR = "https://api.hypixel.net/v2/skyblock/bazaar", ITEMS = "https://api.hypixel.net/v2/resources/skyblock/items",
		BIDS = "https://raw.githubusercontent.com/SakiraBlossom/skyblock-progression-mod/prices/lowest-bids.json";
	/** A pet's price hangs on its kind and rarity, which stand in a text of their own inside the item. */
	private static final Pattern PET = Pattern.compile("petInfo:(.{10,600})"), PET_TYPE = Pattern.compile("\\\\*\"type\\\\*\":\\\\*\"([A-Z0-9_]+)"), PET_TIER = Pattern.compile("\\\\*\"tier\\\\*\":\\\\*\"([A-Z]+)");
	private static final Pattern ID = Pattern.compile("(?<![A-Za-z_])id:\"([A-Za-z0-9_:;-]+)\""), STAMP = Pattern.compile("(?<![A-Za-z_])timestamp:(\\d{10,14})L?(?![0-9])"), OLD_STAMP = Pattern.compile("(?<![A-Za-z_])timestamp:\"([^\"]{4,30})\"");
	/** A book with one enchantment: the Bazaar lists it under the enchantment's own name. */
	private static final Pattern BOOK = Pattern.compile("enchantments:\\{\"?([a-z_]+)\"?:(\\d+)\\}");
	private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);
	private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

	/** Bazaar: what you pay to buy one at once, and what you get for selling one at once. */
	private static volatile Map<String, double[]> bazaar = Map.of();
	private static volatile Map<String, Double> npc = Map.of();
	/** The lowest Buy It Now price at the Auction House, and when Hypixel's list was read for it. */
	private static volatile Map<String, Double> bids = Map.of();
	private static volatile long bidsFrom = 0, bidsAt = 0;
	private static volatile long bazaarAt = 0, npcAt = 0, triedAt = 0;
	private static volatile boolean busy = false;

	static void add(ItemStack stack, List<Component> lines) {
		Config c = QolMod.config();
		if (stack.isEmpty() || !(c.prices || c.obtained) || !QolMod.onSkyblock()) return;
		String data = String.valueOf(stack.get(DataComponents.CUSTOM_DATA));
		Matcher m = ID.matcher(data);
		if (!m.find()) return;
		String id = m.group(1);
		if (c.prices) {
			want();
			int n = stack.getCount();
			double[] b = bazaar.get(name(id, data));
			if (b != null) lines.add(Component.literal("\u00A77Bazaar: \u00A76buy " + coins(b[0]) + " \u00A78\u00B7 \u00A7asell " + coins(b[1]) + (n > 1 ? " \u00A78(x" + n + ": " + coins(b[1] * n) + ")" : "")));
			Double low = b != null ? null : bids.get(name(id, data));
			if (low != null) {
				long hours = (System.currentTimeMillis() - bidsFrom) / 3_600_000L;
				lines.add(Component.literal("\u00A77Lowest BIN: \u00A76" + coins(low) + (n > 1 ? " \u00A78(x" + n + ": " + coins(low * n) + ")" : "") + (hours >= 3 ? " \u00A78(" + (hours < 48 ? hours + " h" : hours / 24 + " days") + " old)" : "")));
			}
			Double sell = npc.get(id);
			if (sell != null && sell > 0) lines.add(Component.literal("\u00A77NPC sell: \u00A7e" + coins(sell) + (n > 1 ? " \u00A78(x" + n + ": " + coins(sell * n) + ")" : "")));
		}
		if (c.obtained && lines.stream().noneMatch(l -> l.getString().contains("Click the chest below to purchase"))) {       // in a reward chest it is not yours yet
			Matcher t = STAMP.matcher(data);
			if (t.find()) {
				long ms = Long.parseLong(t.group(1));
				if (ms < 100_000_000_000L) ms *= 1000;          // a few old items count in seconds
				lines.add(Component.literal("\u00A77Obtained: \u00A7d" + DAY.format(Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()))));
			} else if ((t = OLD_STAMP.matcher(data)).find()) lines.add(Component.literal("\u00A77Obtained: \u00A7d" + t.group(1)));
		}
	}

	/** The name the price list uses: the item's own, and for a pet PET:TYPE:TIER. */
	static String name(String id, String data) {
		if (id.equals("ENCHANTED_BOOK")) { Matcher b = BOOK.matcher(data); return b.find() ? "ENCHANTMENT_" + b.group(1).toUpperCase(Locale.ROOT) + "_" + b.group(2) : id; }
		if (!id.equals("PET")) return id;
		Matcher p = PET.matcher(data);
		if (!p.find()) return id;
		Matcher type = PET_TYPE.matcher(p.group(1)), tier = PET_TIER.matcher(p.group(1));
		return type.find() && tier.find() ? "PET:" + type.group(1) + ":" + tier.group(1) : id;
	}

	/** What selling this much of it brings: at the Bazaar at once, else the lowest Buy It Now price, else the NPC price. Below 0 when nobody has a price for it. */
	static double worth(String key, double amount) {
		double[] b = bazaar.get(key);
		if (b != null) return b[1] * amount;
		Double low = bids.get(key);
		if (low != null) return low * amount;
		Double sell = npc.get(key);
		return sell != null ? sell * amount : -1;
	}
	/** The name the price lists use for this item, or nothing for a button of a menu. */
	static String key(ItemStack stack) {
		String data = String.valueOf(stack.get(DataComponents.CUSTOM_DATA));
		Matcher m = ID.matcher(data);
		return m.find() ? name(m.group(1), data) : "";
	}
	static boolean ready() { return !bazaar.isEmpty() || !bids.isEmpty(); }
	/** For the tests: a Bazaar price. */
	public static void testBazaar(String id, double buy, double sell) { Map<String, double[]> m = new HashMap<>(bazaar); m.put(id, new double[]{buy, sell}); bazaar = m; }

	static String coins(double v) { return v >= 100 ? String.format(Locale.ROOT, "%,.0f", v) : String.format(Locale.ROOT, "%,.1f", v); }

	/** Fetches the lists when they are due. Only while you really are in SkyBlock, never in a test or another game. */
	static void want() {
		long now = System.currentTimeMillis();
		if (busy || !QolMod.reallyOnSkyblock() || now - triedAt < 60_000) return;
		boolean needBazaar = now - bazaarAt > 5 * 60_000, needNpc = npcAt == 0, needBids = now - bidsAt > 30 * 60_000;
		if (!needBazaar && !needNpc && !needBids) return;
		busy = true; triedAt = now;
		Thread t = new Thread(() -> {
			try {
				if (needNpc) {
					Map<String, Double> out = new HashMap<>();
					for (JsonElement e : read(ITEMS).getAsJsonArray("items")) {
						JsonObject o = e.getAsJsonObject();
						if (o.has("id") && o.has("npc_sell_price")) out.put(o.get("id").getAsString(), o.get("npc_sell_price").getAsDouble());
					}
					npc = out; npcAt = System.currentTimeMillis();
				}
				if (needBazaar) {
					Map<String, double[]> out = new HashMap<>();
					for (Map.Entry<String, JsonElement> e : read(BAZAAR).getAsJsonObject("products").entrySet()) {
						JsonObject q = e.getValue().getAsJsonObject().getAsJsonObject("quick_status");
						if (q != null && q.has("buyPrice") && q.has("sellPrice")) out.put(e.getKey(), new double[]{q.get("buyPrice").getAsDouble(), q.get("sellPrice").getAsDouble()});
					}
					bazaar = out; bazaarAt = System.currentTimeMillis();
				}
				if (needBids) {
					bidsAt = System.currentTimeMillis();                       // also when it fails: then it is tried again in half an hour, and the other prices stay
					readBids(read(BIDS));
				}
			} catch (Exception | LinkageError e) {
				QolMod.LOG.warn("[Skyblock Progression QOL] the price lists could not be read: {}", String.valueOf(e));
			} finally { busy = false; }
		}, "Skyblock Progression QOL prices");
		t.setDaemon(true);
		t.start();
	}

	private static void readBids(JsonObject list) {
		Map<String, Double> out = new HashMap<>();
		for (Map.Entry<String, JsonElement> e : list.getAsJsonObject("bids").entrySet()) out.put(e.getKey(), e.getValue().getAsDouble());
		bids = out; bidsFrom = list.get("at").getAsLong();
	}
	/** For the tests: a price list as the file has it. */
	public static void testBids(String json) { readBids(JsonParser.parseString(json).getAsJsonObject()); }
	public static void testAdd(ItemStack st, List<Component> lines) { add(st, lines); }
	public static String testLines(ItemStack st) { List<Component> l = new java.util.ArrayList<>(); add(st, l); return l.stream().map(c -> c.getString().replaceAll("\u00A7.", "")).collect(java.util.stream.Collectors.joining(" | ")); }

	private static JsonObject read(String url) throws Exception {
		HttpRequest ask = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(30)).header("User-Agent", "Skyblock-Progression-QOL").GET().build();
		HttpResponse<java.io.InputStream> got = HTTP.send(ask, HttpResponse.BodyHandlers.ofInputStream());
		try (InputStreamReader in = new InputStreamReader(got.body(), StandardCharsets.UTF_8)) {
			if (got.statusCode() != 200) throw new IllegalStateException("answer " + got.statusCode());
			return JsonParser.parseReader(in).getAsJsonObject();
		}
	}

	static String status() {
		return "prices: " + bazaar.size() + " Bazaar, " + npc.size() + " NPC, " + bids.size() + " auction" + (bazaarAt == 0 ? "" : ", read " + (System.currentTimeMillis() - bazaarAt) / 1000 + " s ago");
	}

	/** Writes what the item in your hand carries into logs/skyblock-progression-item.txt, so the facts about an item's data can be looked up, not guessed. */
	static String note(Minecraft mc) {
		if (mc.player == null) return "No player.";
		ItemStack s = mc.player.getMainHandItem();
		if (s.isEmpty()) return "Hold the item first.";
		try {
			java.nio.file.Files.writeString(net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir().resolve("logs").resolve("skyblock-progression-item.txt"),
				"Skyblock Progression QOL: the item you held.\nname: " + s.getHoverName().getString() + "\ncount: " + s.getCount() + "\ndata: " + s.get(DataComponents.CUSTOM_DATA) + "\n");
			return "Written to logs/skyblock-progression-item.txt.";
		} catch (Exception e) { return "It could not be written: " + e; }
	}
}
