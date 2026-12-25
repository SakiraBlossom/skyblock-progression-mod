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
 * prices, both public and without a key. An item that is only sold at the Auction House gets no price. The lists are fetched only while you are
 * in SkyBlock and look at items: the Bazaar at most every five minutes, the item list once per game. Nothing about you is sent.
 *
 * The date is the one every SkyBlock item carries in its own data ("timestamp"). A name is not stored on ordinary items, so none is shown;
 * /sbpqol item writes down what the item in your hand carries, so names can be added for the kinds of items that do store one.
 */
final class Tips {
	private Tips() {}

	private static final String BAZAAR = "https://api.hypixel.net/v2/skyblock/bazaar", ITEMS = "https://api.hypixel.net/v2/resources/skyblock/items";
	private static final Pattern ID = Pattern.compile("(?<![A-Za-z_])id:\"([A-Za-z0-9_:;-]+)\""), STAMP = Pattern.compile("(?<![A-Za-z_])timestamp:(\\d{10,14})L?(?![0-9])"), OLD_STAMP = Pattern.compile("(?<![A-Za-z_])timestamp:\"([^\"]{4,30})\"");
	private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);
	private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

	/** Bazaar: what you pay to buy one at once, and what you get for selling one at once. */
	private static volatile Map<String, double[]> bazaar = Map.of();
	private static volatile Map<String, Double> npc = Map.of();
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
			double[] b = bazaar.get(id);
			if (b != null) lines.add(Component.literal("\u00A77Bazaar: \u00A76buy " + coins(b[0]) + " \u00A78\u00B7 \u00A7asell " + coins(b[1]) + (n > 1 ? " \u00A78(x" + n + ": " + coins(b[1] * n) + ")" : "")));
			Double sell = npc.get(id);
			if (sell != null && sell > 0) lines.add(Component.literal("\u00A77NPC sell: \u00A7e" + coins(sell) + (n > 1 ? " \u00A78(x" + n + ": " + coins(sell * n) + ")" : "")));
		}
		if (c.obtained) {
			Matcher t = STAMP.matcher(data);
			if (t.find()) {
				long ms = Long.parseLong(t.group(1));
				if (ms < 100_000_000_000L) ms *= 1000;          // a few old items count in seconds
				lines.add(Component.literal("\u00A77Obtained: \u00A7d" + DAY.format(Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()))));
			} else if ((t = OLD_STAMP.matcher(data)).find()) lines.add(Component.literal("\u00A77Obtained: \u00A7d" + t.group(1)));
		}
	}

	static String coins(double v) { return v >= 100 ? String.format(Locale.ROOT, "%,.0f", v) : String.format(Locale.ROOT, "%,.1f", v); }

	/** Fetches the lists when they are due. Only while you really are in SkyBlock, never in a test or another game. */
	private static void want() {
		long now = System.currentTimeMillis();
		if (busy || !QolMod.reallyOnSkyblock() || now - triedAt < 60_000) return;
		boolean needBazaar = now - bazaarAt > 5 * 60_000, needNpc = npcAt == 0;
		if (!needBazaar && !needNpc) return;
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
			} catch (Exception | LinkageError e) {
				QolMod.LOG.warn("[Skyblock Progression QOL] the price lists could not be read: {}", String.valueOf(e));
			} finally { busy = false; }
		}, "Skyblock Progression QOL prices");
		t.setDaemon(true);
		t.start();
	}

	private static JsonObject read(String url) throws Exception {
		HttpRequest ask = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(30)).header("User-Agent", "Skyblock-Progression-QOL").GET().build();
		HttpResponse<java.io.InputStream> got = HTTP.send(ask, HttpResponse.BodyHandlers.ofInputStream());
		try (InputStreamReader in = new InputStreamReader(got.body(), StandardCharsets.UTF_8)) {
			if (got.statusCode() != 200) throw new IllegalStateException("answer " + got.statusCode());
			return JsonParser.parseReader(in).getAsJsonObject();
		}
	}

	static String status() {
		return "prices: " + bazaar.size() + " Bazaar, " + npc.size() + " NPC" + (bazaarAt == 0 ? "" : ", read " + (System.currentTimeMillis() - bazaarAt) / 1000 + " s ago");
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
