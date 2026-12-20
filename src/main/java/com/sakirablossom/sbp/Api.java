package com.sakirablossom.sbp;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Collection;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Talks to the website (and nothing else). Every call runs in the background and never blocks the game.
 * Endpoints: see worker.js on the website (/api/mod/...).
 */
public final class Api {
	public static final String SITE = "https://skyblockprogression.com";
	private static final Gson GSON = new Gson();
	private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
	private static final String UA = "SkyblockProgressionMod/" + SbpMod.VERSION;

	/** A website answer: HTTP status plus the JSON body (never null; empty object when unreadable). */
	public record Reply(int status, JsonObject body) {
		public boolean ok() { return status == 200 && body.has("ok") && body.get("ok").getAsBoolean(); }
		public String str(String k) { return body.has(k) && !body.get(k).isJsonNull() ? body.get(k).getAsString() : ""; }
		public int num(String k) { try { return body.has(k) ? body.get(k).getAsInt() : 0; } catch (Exception e) { return 0; } }
	}

	private static CompletableFuture<Reply> send(String method, String path, Object body, String token) {
		HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(SITE + path))
			.timeout(Duration.ofSeconds(15))
			.header("User-Agent", UA)
			.header("Accept", "application/json");
		if (token != null && !token.isEmpty()) b.header("Authorization", "Bearer " + token);
		if ("POST".equals(method)) b.header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(GSON.toJson(body == null ? Map.of() : body)));
		else b.GET();
		return HTTP.sendAsync(b.build(), HttpResponse.BodyHandlers.ofString())
			.thenApply(r -> {
				JsonObject j;
				try { j = JsonParser.parseString(r.body()).getAsJsonObject(); } catch (Exception e) { j = new JsonObject(); }
				return new Reply(r.statusCode(), j);
			})
			.exceptionally(e -> new Reply(0, new JsonObject()));
	}

	public static CompletableFuture<Reply> start(String mcUuid, String mcName) {
		return send("POST", "/api/mod/start", Map.of("mc_uuid", mcUuid, "mc_name", mcName), null);
	}
	public static CompletableFuture<Reply> finish(String request, String secret) {
		return send("POST", "/api/mod/finish", Map.of("request", request, "secret", secret), null);
	}
	public static CompletableFuture<Reply> me(String token) { return send("GET", "/api/mod/me", null, token); }
	public static CompletableFuture<Reply> signout(String token) { return send("POST", "/api/mod/signout", Map.of(), token); }
	public static CompletableFuture<Reply> ticks(String token, String mcUuid, String mcName, String profileId, String cute, Collection<String> ids) {
		return send("POST", "/api/mod/ticks", Map.of("mc_uuid", mcUuid, "mc_name", mcName, "profile_id", profileId, "cute_name", cute, "ids", ids), token);
	}
}
