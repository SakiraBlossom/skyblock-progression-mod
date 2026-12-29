/*
 * Skyblock Progression GUI. Copyright (C) 2026 SakiraBlossom.
 * Free software under the GNU General Public License, version 3; see the file LICENSE.
 */
package com.sakirablossom.sbpgui;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * Who is mayor matters for one thing here: while Paul's perk EZPZ is active, every dungeon run gets ten points more. Hypixel says so in a public
 * list that needs no key. It is read when you enter a dungeon, at most once an hour, and nothing about you is sent.
 */
public final class Mayor {
	private Mayor() {}

	private static final String LIST = "https://api.hypixel.net/v2/resources/skyblock/election";
	private static volatile boolean ezpz;
	private static volatile long next;

	static boolean ezpz() { return ezpz; }

	static void ask() {
		long now = System.currentTimeMillis();
		if (now < next || GuiMod.pretend) return;
		next = now + 600_000;                                                     // when it fails: again in ten minutes at the earliest
		HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build()
			.sendAsync(HttpRequest.newBuilder(URI.create(LIST)).timeout(Duration.ofSeconds(15)).header("User-Agent", "Skyblock-Progression-GUI").GET().build(), HttpResponse.BodyHandlers.ofString())
			.whenComplete((r, e) -> {
				if (e != null || r.statusCode() != 200) { GuiMod.LOG.info("[Skyblock Progression GUI] who is mayor could not be read"); return; }
				try { ezpz = perk(r.body(), "EZPZ"); next = System.currentTimeMillis() + 3_600_000; GuiMod.LOG.info("[Skyblock Progression GUI] Paul's ten extra points for dungeons: {}", ezpz ? "yes" : "no"); }
				catch (RuntimeException x) { GuiMod.LOG.info("[Skyblock Progression GUI] the list with the mayor looks different than before"); }
			});
	}

	/** Does the mayor or the minister have this perk right now? */
	static boolean perk(String json, String name) {
		JsonObject mayor = JsonParser.parseString(json).getAsJsonObject().getAsJsonObject("mayor");
		if (mayor == null) return false;
		if (mayor.has("perks")) for (JsonElement p : mayor.getAsJsonArray("perks")) if (name.equalsIgnoreCase(p.getAsJsonObject().get("name").getAsString())) return true;
		return mayor.has("minister") && mayor.getAsJsonObject("minister").has("perk") && name.equalsIgnoreCase(mayor.getAsJsonObject("minister").getAsJsonObject("perk").get("name").getAsString());
	}
	/** For the tests. */
	public static boolean testPerk(String json) { return perk(json, "EZPZ"); }
	public static void testPaul(boolean on) { ezpz = on; }
}
