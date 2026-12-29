/*
 * Skyblock Progression Secrets
 * Copyright (C) 2026 SakiraBlossom
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the
 * GNU General Public License as published by the Free Software Foundation, version 3.
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without
 * even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * General Public License for more details: the file LICENSE, or <https://www.gnu.org/licenses/>.
 *
 * The room and secret files this mod reads come from Skyblocker and the Dungeon Rooms Mod,
 * see assets/skyblock-progression-secrets/dungeons/catacombs/NOTICE.md.
 */
package com.sakirablossom.sbpsecrets;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.Command;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.block.AbstractSkullBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.LidBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.saveddata.maps.MapDecoration;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.ScoreHolder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.ObjectInputStream;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.InflaterInputStream;

/**
 * Finds out which dungeon room you are standing in and shows where its secrets are.
 * <p>
 * How it knows the room: Hypixel's own dungeon map (the item in your last hotbar slot) says which squares belong to the
 * room, and the blocks right around you are compared with the room files. Only the room you are in is looked at, and only
 * the blocks close to you. The places of the secrets are fixed spots from those files; nothing is searched for in the world.
 * <p>
 * It draws nothing by itself except sparkles: the marks, the lines and the numbers go to the Skyblock Progression GUI mod.
 * For three dungeon puzzles that need the room's plan (Quiz, Ice Path, Water Board) it also works out hints, see Puzzles.
 */
public final class SecretsMod implements ClientModInitializer {
	public static final Logger LOG = LoggerFactory.getLogger("skyblock-progression-secrets");
	private static final String BASE = "/assets/skyblock-progression-secrets/dungeons/catacombs/";
	private static final Path OFF = FabricLoader.getInstance().getConfigDir().resolve("skyblock-progression-secrets-off.txt");
	/** The numbers the room files use for blocks; the place in this list is the number. It is part of the file format. */
	private static final String[] NAMES = {"", "stone", "diorite", "polished_diorite", "andesite", "polished_andesite", "grass_block", "dirt", "coarse_dirt", "cobblestone", "bedrock", "oak_leaves",
		"gray_wool", "double_stone_slab", "mossy_cobblestone", "clay", "stone_bricks", "mossy_stone_bricks", "chiseled_stone_bricks", "gray_terracotta", "cyan_terracotta", "black_terracotta"};
	private static final Map<Block, Integer> IDS = new IdentityHashMap<>();
	/** These count for Hypixel's "3/5 Secrets". The other kinds are helpers: where to go in, which lever to pull. */
	private static final Set<String> COUNTED = Set.of("chest", "item", "bat", "wither");
	private static final Pattern FOUND = Pattern.compile("(\\d{1,2})/(\\d{1,2}) Secrets");
	/** Colors of the squares on Hypixel's map: a normal room, a puzzle, a trap, a miniboss, and the green entrance. */
	private static final int ROOM = 63, PUZZLE = 66, TRAP = 62, MINIBOSS = 74, ENTRANCE = 30;
	/** The color of the check mark Hypixel draws on a room when every secret in it is found, no matter who found them. (A white one only says that its mobs are dead.) */
	private static final int GREEN = 30;

	record Secret(String name, String kind, int x, int y, int z) {}
	record Plan(String id, String name, int[] blocks, List<Secret> secrets) {}
	enum Dir { NW, NE, SW, SE }

	private static final class Cand {
		final Plan plan; final Dir dir; final int cx, cz; int miss;
		Cand(Plan plan, Dir dir, int cx, int cz) { this.plan = plan; this.dir = dir; this.cx = cx; this.cz = cz; }
	}
	private static final class Mark {
		final Secret secret; final int x, y, z; boolean done;
		/** What the world shows of it: where exactly it was seen, when last, for how many looks it has been missing, how a lever stood at first (0 not known, 1 off, 2 on), and when a bat near it was gone. */
		BlockPos at; boolean there; long seenAt, hintAt; int missing, lever;
		/** You clicked it at this time. That alone says nothing: a chest can be locked. */
		long triedAt;
		/** It was seen there a moment ago, so nobody has taken it. */
		boolean surelyThere() { return !done && System.currentTimeMillis() - seenAt < 900; }
		/** What a way in, a wall or a lever leads to: the secrets with the same number in front of their name. */
		List<Mark> leads = List.of();
		Mark(Secret secret, int x, int y, int z) { this.secret = secret; this.x = x; this.y = y; this.z = z; }
		boolean counted() { return COUNTED.contains(secret.kind()); }
		double far(double px, double py, double pz) { double a = x + .5 - px, b = y + .5 - py, c = z + .5 - pz; return Math.sqrt(a * a + b * b + c * c); }
	}
	private static final class Room {
		final Set<Long> cells; final int minI, minJ, maxI, maxJ; final String shape;
		List<Cand> cands; final LongOpenHashSet seen = new LongOpenHashSet(); int checked; boolean failed, visited;
		Plan plan; Dir dir; int cx, cz; List<Mark> marks = List.of(); int found = -1, total = -1;
		/** Hypixel's count may include secrets this list can't name; and when it went up, the moment and place to look who it was. */
		int unnamed; long dueAt; double dueX, dueY, dueZ;
		int named() { int n = 0; for (Mark m : marks) if (m.done && m.counted()) n++; return n; }
		/** All its secrets are found: Hypixel's map has the green check mark on it. And how many looks in a row it was seen there. */
		boolean green; int greens;
		int farTries;                                        // how often it was looked at from afar without an answer; after three times no more
		Room(Set<Long> cells, String shape) {
			this.cells = cells; this.shape = shape;
			int a = Integer.MAX_VALUE, b = Integer.MAX_VALUE, c = Integer.MIN_VALUE, d = Integer.MIN_VALUE;
			for (long k : cells) { int i = (int) (k >> 32), j = (int) k; a = Math.min(a, i); b = Math.min(b, j); c = Math.max(c, i); d = Math.max(d, j); }
			minI = a; minJ = b; maxI = c; maxJ = d;
		}
		int counted() { int n = 0; for (Secret s : plan.secrets()) if (COUNTED.contains(s.kind())) n++; return n; }
		/** How many secrets the room has: Hypixel's own number once it showed it, the list's until then. */
		int all() { return total >= 0 ? total : counted(); }
		/** How many of them are found: Hypixel's own number, or what the world shows when that is more (it only counts for the room you are in). */
		int got() { return green ? all() : Math.min(all(), Math.max(found, named())); }
	}

	private static long cell(int i, int j) { return (long) i << 32 | j & 0xFFFFFFFFL; }

	// ---------- the room files ----------

	private static final Map<String, List<String>> INDEX = new HashMap<>();
	private static final Map<String, List<Plan>> PLANS = new ConcurrentHashMap<>();
	private static final Set<String> LOADING = ConcurrentHashMap.newKeySet();

	private static InputStream res(String path) { return SecretsMod.class.getResourceAsStream(BASE + path); }

	private static synchronized List<String> index(String shape) {
		if (INDEX.isEmpty()) try (BufferedReader r = new BufferedReader(new InputStreamReader(res("index.txt"), StandardCharsets.UTF_8))) {
			for (String l; (l = r.readLine()) != null; ) { int i = l.indexOf('/'); if (i > 0) INDEX.computeIfAbsent(l.substring(0, i), k -> new ArrayList<>()).add(l.substring(i + 1)); }
		} catch (Exception e) { LOG.warn("Couldn't read the list of rooms", e); }
		return INDEX.getOrDefault(shape, List.of());
	}

	private static Plan load(String shape, String id) {
		try (ObjectInputStream in = new ObjectInputStream(new InflaterInputStream(res(shape + "/" + id + ".skeleton"))); Reader r = new InputStreamReader(res(shape + "/" + id + ".json"), StandardCharsets.UTF_8)) {
			int[] blocks = (int[]) in.readObject();
			JsonObject o = JsonParser.parseReader(r).getAsJsonObject();
			List<Secret> s = new ArrayList<>();
			if (o.has("secrets")) for (JsonElement e : o.getAsJsonArray("secrets")) {
				JsonObject j = e.getAsJsonObject();
				s.add(new Secret(j.get("secretName").getAsString(), j.get("category").getAsString(), j.get("x").getAsInt(), j.get("y").getAsInt(), j.get("z").getAsInt()));
			}
			return new Plan(id, o.getAsJsonObject("info").get("name").getAsString(), blocks, s);
		} catch (Exception e) { LOG.warn("Couldn't read the room {}", id, e); return null; }
	}

	private static List<Plan> loadAll(String shape) {
		List<Plan> out = new ArrayList<>();
		for (String id : index(shape)) { Plan p = load(shape, id); if (p != null) out.add(p); }
		return out;
	}

	/** All rooms of one shape. They are read in the background the first time; until then this is null. */
	private static List<Plan> plans(String shape) {
		List<Plan> p = PLANS.get(shape);
		if (p != null) return p;
		if (LOADING.add(shape)) {
			Thread t = new Thread(() -> { PLANS.put(shape, loadAll(shape)); LOADING.remove(shape); }, "Skyblock Progression rooms");
			t.setDaemon(true);
			t.start();
		}
		return null;
	}

	// ---------- turning a room: the files know every room in one direction only ----------

	private static int relX(Dir d, int cx, int cz, int x, int z) { return switch (d) { case NW -> x - cx; case NE -> z - cz; case SW -> cz - z; case SE -> cx - x; }; }
	private static int relZ(Dir d, int cx, int cz, int x, int z) { return switch (d) { case NW -> z - cz; case NE -> cx - x; case SW -> x - cx; case SE -> cz - z; }; }
	private static int actX(Dir d, int cx, int cz, int rx, int rz) { return switch (d) { case NW -> cx + rx; case NE -> cx - rz; case SW -> cx + rz; case SE -> cx - rx; }; }
	private static int actZ(Dir d, int cx, int cz, int rx, int rz) { return switch (d) { case NW -> cz + rz; case NE -> cz + rx; case SW -> cz - rx; case SE -> cz - rz; }; }

	// ---------- this run ----------

	private static Object level;
	private static final Map<Long, Room> ROOMS = new HashMap<>();
	private static final Map<Long, Integer> VOTES = new HashMap<>();
	private static Room current;
	private static int size, phaseX, phaseY, originX, originY, votes, ticks;
	private static boolean anchored, on = true;
	private static float[] testMarker;
	private static volatile List<Object[]> marksOut = List.of(), linesOut = List.of(), labelsOut = List.of(), hintsOut = List.of();
	private static String forcedRoom;
	private static Puzzles.Turn forcedTurn;

	private static void reset() {
		ROOMS.clear(); VOTES.clear(); PLANS.clear(); current = null; size = 0; votes = 0; anchored = false; level = null;
		marksOut = List.of(); linesOut = List.of(); labelsOut = List.of(); hintsOut = List.of(); BATS.clear();
		Puzzles.reset();
	}

	/** The way a room's plan lies in your world: its first corner and how it is turned. */
	private static Puzzles.Turn turn(Dir d, int cx, int cz) {
		return new Puzzles.Turn() {
			@Override public BlockPos at(int x, int y, int z) { return new BlockPos(actX(d, cx, cz, x, z), y, actZ(d, cx, cz, x, z)); }
			@Override public int planX(int x, int z) { return relX(d, cx, cz, x, z); }
			@Override public int planZ(int x, int z) { return relZ(d, cx, cz, x, z); }
		};
	}

	@Override
	public void onInitializeClient() {
		on = !Files.exists(OFF);
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			try { if (level != null) Puzzles.fast(mc); } catch (RuntimeException e) { LOG.warn("Couldn't look at the levers", e); }
			if (++ticks % 5 != 0) return;
			try { tick(mc); } catch (RuntimeException e) { LOG.warn("Couldn't look at the room", e); reset(); }
		});
		ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> { if (overlay) count(message.getString()); else if (level != null) { said(message.getString()); Puzzles.chat(message.getString()); } return true; });
		UseBlockCallback.EVENT.register((player, world, hand, hit) -> { if (world.isClientSide()) { used(hit.getBlockPos()); Puzzles.used(Minecraft.getInstance(), hit.getBlockPos()); } return InteractionResult.PASS; });
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, ctx) -> dispatcher.register(ClientCommands.literal("secrets").executes(c -> {
			on = !on;
			try { if (on) Files.deleteIfExists(OFF); else Files.writeString(OFF, "Dungeon secrets are switched off. Delete this file or type /secrets to switch them on again.\n"); } catch (Exception e) { LOG.warn("Couldn't save the switch", e); }
			if (!on) reset();
			var p = Minecraft.getInstance().player;
			if (p != null) p.sendSystemMessage(Component.literal("[Secrets] Dungeon secrets are " + (on ? "on." : "off.")));
			return Command.SINGLE_SUCCESS;
		})));
	}

	/** The sidebar says where you are. */
	private static boolean inDungeon(Minecraft mc) {
		var sb = mc.level.getScoreboard();
		Objective obj = sb.getDisplayObjective(DisplaySlot.SIDEBAR);
		if (obj == null) return false;
		for (ScoreHolder h : sb.getTrackedPlayers()) {
			if (!sb.listPlayerScores(h).containsKey(obj)) continue;
			PlayerTeam team = sb.getPlayersTeam(h.getScoreboardName());
			String t = team == null ? h.getScoreboardName() : team.getPlayerPrefix().getString() + team.getPlayerSuffix().getString();
			if (t.replaceAll("\u00A7.", "").contains("The Catacombs")) return true;
		}
		return false;
	}

	private static void tick(Minecraft mc) {
		if (!on || mc.level == null || mc.player == null || !inDungeon(mc)) { if (level != null) reset(); return; }
		if (level != mc.level) { reset(); level = mc.level; }
		if (forcedRoom != null) { hintsOut = Puzzles.hints(mc, forcedRoom, forcedTurn); return; }
		ItemStack st = mc.player.getInventory().getItem(8);
		MapId id = st.is(Items.FILLED_MAP) ? st.get(DataComponents.MAP_ID) : null;
		MapItemSavedData map = id == null ? null : MapItem.getSavedData(id, mc.level);
		if (map == null || size == 0 && !grid(map.colors)) { current = null; hintsOut = Puzzles.hints(mc, null, null); publish(mc, false); return; }     // no map: you are at the boss
		int pitch = size + 4;
		double x = mc.player.getX(), z = mc.player.getZ();
		int i = Math.floorDiv((int) Math.floor(x + 8.5), 32), j = Math.floorDiv((int) Math.floor(z + 8.5), 32);
		// Where your own mark is on the map tells which square is which room. It is a little late when you run, so the most common answer counts.
		float[] me = testMarker;
		if (me == null) for (MapDecoration m : map.getDecorations()) if (m.type().value().equals(MapDecorationTypes.FRAME.value())) me = new float[]{m.x() / 2f + 64, m.y() / 2f + 64};
		if (me != null) {
			double ex = me[0] + (i * 32 - 8 - x) * pitch / 32.0, ey = me[1] + (j * 32 - 8 - z) * pitch / 32.0;
			int ox = phaseX + (int) Math.round((ex - phaseX) / pitch) * pitch - i * pitch, oy = phaseY + (int) Math.round((ey - phaseY) / pitch) * pitch - j * pitch;
			int n = VOTES.merge(cell(ox, oy), 1, Integer::sum);
			if (n > votes || !anchored) { votes = n; originX = ox; originY = oy; anchored = true; }
		}
		current = anchored ? room(map.colors, i, j, pitch) : null;
		Room r = current;
		if (r != roomWas) { roomWas = r; roomAt = System.currentTimeMillis(); later = null; }
		if (later != null && System.currentTimeMillis() - roomAt >= 1500) count(later);
		if (r != null && r.plan == null && !r.failed) scan(mc, r);
		if (r != null && r.plan != null) { r.visited = true; reached(mc, r); }
		if (anchored && ticks % 20 == 0) far(mc, map.colors, pitch);
		if (anchored) checks(mc, map.colors, pitch);
		hintsOut = r != null && r.plan != null ? Puzzles.hints(mc, r.plan.id(), turn(r.dir, r.cx, r.cz)) : Puzzles.hints(mc, null, null);
		watch(mc);
		publish(mc, true);
	}

	/**
	 * The green check marks on the map: in such a room everything is found, by whoever it was, so nothing is left to show there. The mark is drawn in the
	 * middle of one of the room's squares. It must be there for three looks in a row, in case the map was not lined up yet. When the player list says that all secrets of the run are found, every room is done.
	 */
	private static void checks(Minecraft mc, byte[] c, int pitch) {
		boolean every = false;
		if (ticks % 20 == 0 && mc.getConnection() != null) for (var p : mc.getConnection().getListedOnlinePlayers()) {
			var name = p.getTabListDisplayName();
			Matcher m = name == null ? null : PERCENT.matcher(name.getString().replaceAll("\u00A7.", ""));
			if (m != null && m.find() && Double.parseDouble(m.group(1)) >= 100) every = true;
		}
		for (Room r : ROOMS.values()) {
			if (r.green) continue;
			boolean mark = every;
			for (long k : r.cells) {
				int px = originX + (int) (k >> 32) * pitch + size / 2, py = originY + (int) k * pitch + size / 2;
				for (int o = 0; o < size / 2 && !mark; o++) if (px >= 0 && py >= 0 && px < 128 && py + o < 128 && c[px + (py + o) * 128] == GREEN) mark = true;
			}
			r.greens = mark ? r.greens + 1 : 0;
			if (r.greens >= (every ? 1 : 3)) green(r);
		}
	}
	private static final Pattern PERCENT = Pattern.compile("Secrets Found: (\\d+(?:\\.\\d+)?)%");
	private static void green(Room r) {
		r.green = true;
		int open = 0;
		for (Mark m : r.marks) if (!m.done) { m.done = true; if (m.counted()) open++; }
		if (r.plan != null) LOG.info("{}: all secrets are found (green check mark on the map), {} of them were still marked", r.plan.name(), open);
	}

	/** The green entrance is always on the map: its top edge tells how big the squares are and where the grid starts. */
	private static boolean grid(byte[] c) {
		for (int y = 0; y < 112; y++) for (int x = 0; x < 112; x++) {
			if (c[x + y * 128] != ENTRANCE || x > 0 && c[x - 1 + y * 128] == ENTRANCE || y > 0 && c[x + (y - 1) * 128] == ENTRANCE) continue;
			int n = 0;
			while (x + n < 128 && c[x + n + y * 128] == ENTRANCE) n++;
			if (n == 16 || n == 18) { size = n; phaseX = x % (n + 4); phaseY = y % (n + 4); return true; }
		}
		return false;
	}

	/** The room of this square: every square next to it that the map joins to it without a door belongs to it. */
	private static Room room(byte[] c, int i, int j, int pitch) {
		int px = originX + i * pitch, py = originY + j * pitch;
		if (px < 0 || py < 0 || px + size > 128 || py + size > 128) return null;
		int color = c[px + py * 128];
		if (color != ROOM && color != PUZZLE && color != TRAP && color != MINIBOSS) return null;
		Set<Long> cells = new HashSet<>();
		ArrayDeque<int[]> open = new ArrayDeque<>();
		cells.add(cell(i, j));
		open.add(new int[]{i, j});
		while (!open.isEmpty() && cells.size() <= 4) {
			int[] k = open.poll();
			int cx = originX + k[0] * pitch, cy = originY + k[1] * pitch;
			int[][] gaps = {{cx - 1, cy, k[0] - 1, k[1]}, {cx, cy - 1, k[0], k[1] - 1}, {cx + size, cy, k[0] + 1, k[1]}, {cx, cy + size, k[0], k[1] + 1}};
			for (int[] g : gaps) if (g[0] >= 0 && g[1] >= 0 && g[0] < 128 && g[1] < 128 && c[g[0] + g[1] * 128] == color && cells.add(cell(g[2], g[3]))) open.add(new int[]{g[2], g[3]});
		}
		if (cells.size() > 4) return null;
		long key = Long.MAX_VALUE;
		for (long k : cells) key = Math.min(key, k);
		Room old = ROOMS.get(key);
		if (old != null && old.cells.equals(cells)) return old;
		Room r = new Room(cells, color == PUZZLE ? "puzzle" : color == TRAP ? "trap" : color == MINIBOSS ? "miniboss" : "");
		int w = r.maxI - r.minI + 1, h = r.maxJ - r.minJ + 1, n = cells.size();
		String shape = !r.shape.isEmpty() ? r.shape : n == 1 ? "1x1" : n == 2 ? "1x2" : n == 3 ? (w == 2 && h == 2 ? "l-shape" : "1x3") : w == 2 && h == 2 ? "2x2" : "1x4";
		Room made = new Room(cells, shape);
		ROOMS.values().removeIf(o -> { for (long k : o.cells) if (cells.contains(k)) return true; return false; });      // the map showed more of the room: start again
		ROOMS.put(key, made);
		return made;
	}

	private static List<Cand> cands(Room r) {
		List<Plan> plans = plans(r.shape);
		if (plans == null) return null;
		int x0 = r.minI * 32 - 8, z0 = r.minJ * 32 - 8, x1 = r.maxI * 32 - 8 + 30, z1 = r.maxJ * 32 - 8 + 30;
		List<Dir> dirs = switch (r.shape) {
			case "1x2", "1x3", "1x4" -> r.maxI > r.minI ? List.of(Dir.NW, Dir.SE) : List.of(Dir.NE, Dir.SW);
			case "l-shape" -> !r.cells.contains(cell(r.minI, r.minJ)) ? List.of(Dir.SW) : !r.cells.contains(cell(r.minI, r.maxJ)) ? List.of(Dir.SE) : !r.cells.contains(cell(r.maxI, r.minJ)) ? List.of(Dir.NW) : List.of(Dir.NE);
			default -> List.of(Dir.values());
		};
		List<Cand> out = new ArrayList<>();
		for (Dir d : dirs) for (Plan p : plans) out.add(new Cand(p, d, d == Dir.NW || d == Dir.SW ? x0 : x1, d == Dir.NW || d == Dir.NE ? z0 : z1));
		return out;
	}

	/** The room is known: this plan, turned this way. */
	private static void settle(Room r, Cand best) {
		r.plan = best.plan; r.dir = best.dir; r.cx = best.cx; r.cz = best.cz;
		List<Mark> marks = new ArrayList<>();
		for (Secret s : best.plan.secrets()) marks.add(new Mark(s, actX(best.dir, best.cx, best.cz, s.x(), s.z()), s.y(), actZ(best.dir, best.cx, best.cz, s.x(), s.z())));
		for (Mark m : marks) if (!m.counted()) {
			List<Mark> to = new ArrayList<>();
			Set<String> mine = numbers(m.secret);
			for (Mark o : marks) if (o != m && (o.counted() && !java.util.Collections.disjoint(mine, numbers(o.secret)) || o.secret.kind().equals("fairysoul") && !m.secret.kind().equals("fairysoul") && m.secret.name().startsWith("Fairy Soul"))) to.add(o);
			m.leads = to;
		}
		r.marks = marks; r.cands = null; r.seen.clear();
		if (r.green) for (Mark m : marks) m.done = true;
	}

	private static final Map<String, int[]> HEIGHTS = new ConcurrentHashMap<>();       // for each shape of room: the lowest and highest layer its plans know

	/**
	 * Rooms that your team has opened are on Hypixel's map in their color, also when you have not been inside. When such a room is near
	 * enough for all of it to be loaded, it is compared with the plans in one go: every third column of blocks over the whole room.
	 * One room each time. A room nobody has opened is not on the map in its color and is never looked at.
	 */
	private static void far(Minecraft mc, byte[] colors, int pitch) {
		Room pick = null;
		double near = Double.MAX_VALUE;
		int first = Math.floorDiv(-originX, pitch) - 1, firstJ = Math.floorDiv(-originY, pitch) - 1;
		for (int a = 0; a < 9; a++) for (int b = 0; b < 9; b++) {
			Room r = room(colors, first + a, firstJ + b, pitch);
			if (r == null || r == current || r.plan != null || r.failed || r.farTries >= 3) continue;
			boolean loaded = true;
			for (long k : r.cells) {
				int x0 = (int) (k >> 32) * 32 - 8, z0 = (int) k * 32 - 8;
				if (!mc.level.hasChunk(x0 >> 4, z0 >> 4) || !mc.level.hasChunk(x0 + 30 >> 4, z0 >> 4) || !mc.level.hasChunk(x0 >> 4, z0 + 30 >> 4) || !mc.level.hasChunk(x0 + 30 >> 4, z0 + 30 >> 4)) loaded = false;
			}
			if (!loaded) continue;
			double dx = (r.minI + r.maxI) * 16 + 7 - mc.player.getX(), dz = (r.minJ + r.maxJ) * 16 + 7 - mc.player.getZ(), d = dx * dx + dz * dz;
			if (d < near) { near = d; pick = r; }
		}
		if (pick == null) return;
		Room r = pick;
		List<Cand> cands = cands(r);
		if (cands == null) return;                                                      // the plans are still being read
		r.farTries++;
		if (cands.isEmpty()) return;
		int[] high = HEIGHTS.computeIfAbsent(r.shape, k -> {
			int lo = 255, hi = 0;
			for (Cand c : cands) for (int v : c.plan.blocks()) { int y = v >> 16 & 255; lo = Math.min(lo, y); hi = Math.max(hi, y); }
			return new int[]{lo, hi};
		});
		BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
		int checked = 0;
		for (long k : r.cells) {
			int x0 = (int) (k >> 32) * 32 - 8, z0 = (int) k * 32 - 8;
			for (int gx = 1; gx < 31; gx += 3) for (int gz = 1; gz < 31; gz += 3) for (int wy = high[0]; wy <= high[1]; wy++) {
				int wx = x0 + gx, wz = z0 + gz;
				BlockState s = mc.level.getBlockState(p.set(wx, wy, wz));
				if (s.isAir()) continue;
				int id = id(s.getBlock());
				if (id == 0) continue;
				checked++;
				for (Cand c : cands) {
					int rx = relX(c.dir, c.cx, c.cz, wx, wz), rz = relZ(c.dir, c.cx, c.cz, wx, wz);
					if (rx < 0 || rz < 0 || rx > 127 || rz > 255 || Arrays.binarySearch(c.plan.blocks(), rx << 24 | wy << 16 | rz << 8 | id) < 0) c.miss++;
				}
			}
		}
		if (checked < 120) return;
		Cand best = null, next = null;
		for (Cand c : cands) { if (best == null || c.miss < best.miss) { next = best; best = c; } else if (next == null || c.miss < next.miss) next = c; }
		if (best.miss <= 3 + checked / 40 && (next == null || next.miss >= best.miss + 12 + checked / 50)) {
			settle(r, best);
			LOG.info("A room your team opened is {} ({}, turned {}), {} misses in {} blocks", best.plan.name(), best.plan.id(), best.dir, best.miss, checked);
		} else { r.farTries = 3; LOG.info("Couldn't tell from afar which {} room that is: the best answer has {} misses in {} blocks", r.shape, best.miss, checked); }
	}

	private static int id(Block b) {
		return IDS.computeIfAbsent(b, k -> { String n = BuiltInRegistries.BLOCK.getKey(k).toString(); for (int i = 1; i < NAMES.length; i++) if (n.equals("minecraft:" + NAMES[i])) return i; return 0; });
	}

	/**
	 * Compares the blocks close to you with every room of this shape, in every direction it can be turned. A block that a room
	 * file doesn't have at that spot is a miss. The room is known when one answer has almost no misses and all others have many.
	 */
	private static void scan(Minecraft mc, Room r) {
		if (r.cands == null) { r.cands = cands(r); if (r.cands == null) return; }
		if (r.cands.isEmpty()) { r.failed = true; return; }
		int bx = mc.player.getBlockX(), by = mc.player.getBlockY(), bz = mc.player.getBlockZ(), x0 = r.minI * 32 - 8, z0 = r.minJ * 32 - 8;
		BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
		for (int dx = -6; dx <= 6; dx++) for (int dz = -6; dz <= 6; dz++) {
			int wx = bx + dx, wz = bz + dz, gx = wx - x0, gz = wz - z0;
			if (gx < 0 || gz < 0) continue;
			int a = r.minI + gx / 32, b = r.minJ + gz / 32;
			// only inside this room; the last row of a square is the doorway to the next room, unless that is this room too
			if (!r.cells.contains(cell(a, b)) || gx % 32 == 31 && !r.cells.contains(cell(a + 1, b)) || gz % 32 == 31 && !r.cells.contains(cell(a, b + 1))) continue;
			for (int dy = -5; dy <= 7; dy++) {
				int wy = by + dy;
				if (wy < 0 || wy > 255 || !r.seen.add(BlockPos.asLong(wx, wy, wz))) continue;
				BlockState s = mc.level.getBlockState(p.set(wx, wy, wz));
				if (s.isAir()) continue;
				int id = id(s.getBlock());
				if (id == 0) continue;
				r.checked++;
				for (Cand k : r.cands) {
					int rx = relX(k.dir, k.cx, k.cz, wx, wz), rz = relZ(k.dir, k.cx, k.cz, wx, wz);
					if (rx < 0 || rz < 0 || rx > 127 || rz > 255 || Arrays.binarySearch(k.plan.blocks(), rx << 24 | wy << 16 | rz << 8 | id) < 0) k.miss++;
				}
			}
		}
		if (r.checked < 120) return;
		Cand best = null, next = null;
		for (Cand k : r.cands) { if (best == null || k.miss < best.miss) { next = best; best = k; } else if (next == null || k.miss < next.miss) next = k; }
		if (best.miss <= 3 + r.checked / 40 && (next == null || next.miss >= best.miss + 12 + r.checked / 50)) {
			settle(r, best);
			LOG.info("This room is {} ({}, turned {}), {} misses in {} blocks", best.plan.name(), best.plan.id(), best.dir, best.miss, r.checked);
			return;
		}
		int cut = best.miss + 80 + r.checked / 10;
		r.cands.removeIf(k -> k.miss > cut);
		if (r.checked > 8000) { r.failed = true; r.cands = null; r.seen.clear(); LOG.info("Couldn't tell which {} room this is: the best answer has {} misses in {} blocks", r.shape, best.miss, r.checked); }
	}

	// ---------- which secrets are done ----------

	/** Ways in are done when you are there. What you have to take, open, blow up or pull is not: that is done when the world or Hypixel shows it. */
	private static void reached(Minecraft mc, Room r) {
		double x = mc.player.getX(), y = mc.player.getY() + 1, z = mc.player.getZ();
		for (Mark m : r.marks) {
			String k = m.secret.kind();
			if (m.done || m.counted() || k.equals("lever") || k.equals("fairysoul") || m.surelyThere()) continue;
			if (k.equals("superboom") ? !m.there && m.missing >= 2 && m.far(x, y, z) < 2.5 : m.far(x, y, z) < 1.7) m.done = true;      // a wall that is open already is just a way in
		}
	}

	/** You clicked a chest or a wither essence, or pulled a lever. A chest stays until its lid goes up or Hypixel counts it: it can be locked. */
	private static void used(BlockPos at) {
		for (Room r : ROOMS.values()) for (Mark m : r.marks) {
			String k = m.secret.kind();
			if (m.done || !(k.equals("chest") || k.equals("wither") || k.equals("lever")) || Math.abs(m.x - at.getX()) > 1 || Math.abs(m.y - at.getY()) > 1 || Math.abs(m.z - at.getZ()) > 1) continue;
			if (k.equals("lever")) m.done = true; else m.triedAt = System.currentTimeMillis();
		}
	}
	/** "That chest is locked!": you still need it. And a fairy soul is done when the chat says that you have it. */
	private static void said(String text) {
		String t = text.replaceAll("\u00A7.", "").trim();
		if (t.startsWith("This chest has already been searched")) {                      // the one you just clicked: someone else had it before you
			Room of = null; Mark last = null;
			for (Room o : ROOMS.values()) for (Mark m : o.marks) if (m.secret.kind().equals("chest") && System.currentTimeMillis() - m.triedAt < 5000 && (last == null || m.triedAt > last.triedAt)) { last = m; of = o; }
			if (last != null && !last.done) { taken(of, last, "it was searched before"); of.unnamed = Math.max(0, of.found - of.named()); }
			return;
		}
		Room r = current;
		var me = Minecraft.getInstance().player;
		if (r == null || r.plan == null || me == null) return;
		if (t.startsWith("That chest is locked")) for (Mark m : r.marks) m.triedAt = 0;
		if (t.startsWith("SOUL! You") || t.startsWith("You have already found that Fairy Soul")) {
			Mark near = null;
			for (Mark m : r.marks) if (!m.done && m.secret.kind().equals("fairysoul") && m.far(me.getX(), me.getY() + 1, me.getZ()) < 8 && (near == null || m.far(me.getX(), me.getY() + 1, me.getZ()) < near.far(me.getX(), me.getY() + 1, me.getZ()))) near = m;
			if (near != null) taken(r, near, "the chat says so");
		}
	}

	/** Hypixel's own count above the hotbar: "3/5 Secrets" for the room you are in. */
	private static void count(String text) {
		if (!text.contains("Secrets")) return;
		// Right after a door Hypixel's number can still be about the room you came from: then it waits until it is surely about this one.
		if (System.currentTimeMillis() - roomAt < 1500) { later = text; return; }
		later = null;
		Room r = current;
		Matcher m = FOUND.matcher(text.replaceAll("\u00A7.", ""));
		Minecraft mc = Minecraft.getInstance();
		if (r == null || r.plan == null || mc.player == null || !m.find()) return;
		int found = Integer.parseInt(m.group(1)), total = Integer.parseInt(m.group(2));
		if (r.found < 0) r.unnamed = Math.max(0, found - r.named());
		else if (found > r.found && r.dueAt == 0) { r.dueAt = System.currentTimeMillis() + 1000; r.dueX = mc.player.getX(); r.dueY = mc.player.getY() + 1; r.dueZ = mc.player.getZ(); }
		r.found = found; r.total = total;
		if (found >= total) for (Mark k : r.marks) k.done = true;
	}

	/**
	 * One more was found, and a second later the world still hasn't shown which one it was. Then it was the one whose bat just died, or else the
	 * open one right next to you. One that can still be seen in its place is never it.
	 */
	private static long roomAt;
	private static Room roomWas;
	private static String later;
	private static void settleCount(Room r) {
		long now = System.currentTimeMillis();
		if (r.dueAt != 0 && now >= r.dueAt) {
			r.dueAt = 0;
			while (r.named() < r.found - r.unnamed) {
				Mark near = null;
				boolean bat = false;
				for (Mark k : r.marks) {
					boolean tried = now - k.triedAt < 5000;                              // you clicked it just before: that is the one
					if (k.done || !k.counted() || k.surelyThere() && !tried) continue;
					boolean b = tried || now - k.hintAt < 5000;
					double far = k.far(r.dueX, r.dueY, r.dueZ);
					if ((b || far < (k.missing >= 2 ? 7 : 4.5)) && (near == null || b && !bat || b == bat && far < near.far(r.dueX, r.dueY, r.dueZ))) { near = k; bat = b; }
				}
				if (near == null) break;
				taken(r, near, now - near.triedAt < 5000 ? "you clicked it and the number went up" : bat ? "the bat is gone" : "it was next to you");
			}
			r.unnamed = Math.max(0, r.found - r.named());                     // none of them: someone else took one, and only the number is known
		}
		// When the ones that can't be seen are just as many as were found, they are the found ones. Only when the list knows all secrets of the room.
		if (r == current && r.dueAt == 0 && r.found > r.named() && r.total == r.counted()) {
			List<Mark> hidden = new ArrayList<>();
			boolean sure = true;                                              // each of them was really looked for: something far away can't be seen either
			for (Mark k : r.marks) if (!k.done && k.counted() && !k.surelyThere()) { hidden.add(k); if (!k.secret.kind().equals("bat") && k.missing < 4) sure = false; }
			if (sure && hidden.size() == r.found - r.named()) { for (Mark k : hidden) taken(r, k, "all others are still there"); r.unnamed = 0; }
		}
	}

	/** Items on the ground that Hypixel counts as a secret. */
	private static final List<String> ITEMS = List.of("Candycomb", "Decoy", "Defuse Kit", "Dungeon Chest Key", "Healing VIII", "Inflatable Jerry", "Spirit Leap", "Training Weights", "Trap", "Treasure Talisman", "Revive Stone", "Architect's First Draft");
	private static final Map<Integer, Vec3> BATS = new HashMap<>();
	private static long watchedAt;

	/** What was seen to be taken, and by what sign; the log says it too. */
	private static void taken(Room r, Mark m, String how) { m.done = true; LOG.info("{}: {} is taken ({})", r.plan.name(), m.secret.name(), how); }

	private static int pickups;
	/** For the tests: how many pickups the server told of. */
	public static int testPickups() { return pickups; }
	/** Somebody picks something up near you: the server says so to everybody around. When it is one of the secret items, that secret is taken, also when it was not you. */
	public static void picked(Entity e) {
		if (level == null || !(e instanceof ItemEntity i)) return;
		pickups++;
		String n = i.getItem().getHoverName().getString();
		boolean secret = false;
		for (String k : ITEMS) if (n.contains(k)) secret = true;
		if (!secret) return;
		Room of = null; Mark near = null;
		for (Room r : ROOMS.values()) for (Mark m : r.marks) if (!m.done && m.secret.kind().equals("item") && m.far(e.getX(), e.getY(), e.getZ()) < 8 && (near == null || m.far(e.getX(), e.getY(), e.getZ()) < near.far(e.getX(), e.getY(), e.getZ()))) { near = m; of = r; }
		if (near != null) taken(of, near, "somebody picked it up");
	}

	/** The block of a secret: right at its place, or one block beside it when the list is a little off. Once it is known, only that spot is looked at. */
	private static BlockPos find(Minecraft mc, Mark m, Predicate<BlockPos> is) {
		if (m.at != null) return is.test(m.at) ? m.at : null;
		BlockPos mid = new BlockPos(m.x, m.y, m.z);
		if (is.test(mid)) return m.at = mid;
		for (BlockPos p : BlockPos.betweenClosed(m.x - 1, m.y - 1, m.z - 1, m.x + 1, m.y + 1, m.z + 1)) if (is.test(p)) return m.at = p.immutable();
		return null;
	}

	/**
	 * Looks at the places of the secrets in the rooms your team has opened, no matter who takes them: a chest with its lid up, an essence or an item
	 * that is gone, a bat that died, a lever that moved, a wall that was blown up. Only these places are looked at. A block can be seen from as far as the world is loaded, a lid that goes up from 64 blocks, an item only from near.
	 */
	private static void watch(Minecraft mc) {
		Vec3 me = mc.player.position();
		long now = System.currentTimeMillis();
		if (now - watchedAt > 1000) BATS.clear();                                                             // the last look is too long ago to say who has gone
		watchedAt = now;
		List<Vec3> items = new ArrayList<>(), others = new ArrayList<>();
		Map<Integer, Vec3> bats = new HashMap<>();
		for (Entity e : mc.level.entitiesForRendering()) {
			if (e instanceof ItemEntity i) { String n = i.getItem().getHoverName().getString(); boolean secret = false; for (String k : ITEMS) if (n.contains(k)) secret = true; (secret ? items : others).add(e.position()); }
			// bats that fly for a second or two come from a staff, and those nobody sees carry the blocks of a door
			else if (e.tickCount > 50 && !e.isInvisible() && !e.isVehicle() && !e.isPassenger() && BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath().equals("bat")) bats.put(e.getId(), e.position());
		}
		for (Vec3 p : bats.values()) { Mark m = batMark(p); if (m != null) m.seenAt = now; }
		for (var b : BATS.entrySet()) if (!bats.containsKey(b.getKey()) && b.getValue().distanceToSqr(me) < 30 * 30) { Mark m = batMark(b.getValue()); if (m != null) { m.hintAt = now; m.seenAt = 0; } }
		BATS.clear(); BATS.putAll(bats);
		for (Room r : ROOMS.values()) {
			if (r.plan == null) continue;
			for (Mark m : r.marks) {
				double far = m.far(me.x, me.y + 1, me.z);
				String kind = m.secret.kind(), how = "";
				if (m.done || far > 64 && kind.equals("chest") || !mc.level.hasChunk(m.x >> 4, m.z >> 4)) continue;
				boolean here;
				switch (kind) {
					case "chest" -> {
						BlockPos p = find(mc, m, q -> mc.level.getBlockEntity(q) instanceof LidBlockEntity);
						here = p != null;
						if (here && mc.level.getBlockEntity(p) instanceof LidBlockEntity lid && lid.getOpenNess(1) > 0) { taken(r, m, "its lid is up"); continue; }
						how = "the chest is gone";
					}
					case "wither" -> { here = find(mc, m, q -> mc.level.getBlockState(q).getBlock() instanceof AbstractSkullBlock) != null; how = "the essence is gone"; }
					case "superboom" -> { BlockPos q = new BlockPos(m.x, m.y, m.z); here = !mc.level.getBlockState(q).isAir(); how = "the wall is gone"; }
					case "item" -> {
						if (far > 24) { m.missing = 0; continue; }                                    // items far away are not sent to you
						here = false;
						for (Vec3 i : items) if (m.far(i.x, i.y, i.z) < 3.5) here = true;
						for (Vec3 i : others) if (m.far(i.x, i.y, i.z) < 1.8) here = true;
						how = "the item is gone";
					}
					case "lever" -> {
						BlockPos p = find(mc, m, q -> mc.level.getBlockState(q).is(Blocks.LEVER));
						if (p == null) continue;
						int stands = mc.level.getBlockState(p).getValue(BlockStateProperties.POWERED) ? 2 : 1;
						if (m.lever == 0) m.lever = stands; else if (m.lever != stands) taken(r, m, "the lever moved");
						continue;
					}
					case "bat" -> { if (r != current && now - m.hintAt < 1000) taken(r, m, "the bat is gone"); continue; }       // in the room you are in, Hypixel's count decides
					default -> { continue; }
				}
				if (here) { m.there = true; m.missing = 0; m.seenAt = now; continue; }
				m.missing++;
				if (m.there && m.missing >= (kind.equals("item") ? 6 : 2)) taken(r, m, how);          // an item can come a moment late when you run or leap back to it
				// it was never there, you are close, and Hypixel says that more was found than is known: someone took it before you came
				else if (!m.there && m.counted() && m.missing >= 8 && far < 20 && r == current && r.dueAt == 0 && r.found > r.named()) { taken(r, m, "nothing is there"); r.unnamed = Math.max(0, r.found - r.named()); }
			}
			settleCount(r);
			for (Mark m : r.marks) if (!m.done && !m.leads.isEmpty() && m.leads.stream().allMatch(o -> o.done)) m.done = true;      // nothing is left behind this way in
		}
	}

	/** The open bat secret this bat belongs to. */
	private static Mark batMark(Vec3 p) {
		Mark near = null;
		for (Room r : ROOMS.values()) if (r.plan != null) for (Mark m : r.marks) if (!m.done && m.secret.kind().equals("bat") && m.far(p.x, p.y, p.z) < 16 && (near == null || m.far(p.x, p.y, p.z) < near.far(p.x, p.y, p.z))) near = m;
		return near;
	}

	// ---------- what the GUI mod shows ----------

	private static int color(String kind) {
		return switch (kind) { case "chest" -> 0xFF7CE36A; case "item" -> 0xFFFFFFFF; case "wither" -> 0xFFC79BFF; case "bat" -> 0xFF6FD8F2; default -> 0xFFFFB45C; };
	}
	private static String label(Secret s) { int i = s.name().indexOf(" - "); return i < 0 ? s.name() : s.name().substring(i + 3); }
	private static final Pattern NUMBERS = Pattern.compile("^(\\d{1,2}(?:/\\d{1,2})*)\\b");
	/** Every number in front of a secret's name: "4/5 - Entrance" leads to number 4 and to number 5. */
	private static Set<String> numbers(Secret s) { Matcher m = NUMBERS.matcher(s.name()); return m.find() ? Set.of(m.group(1).split("/")) : Set.of(); }
	/** "2 - Lever" belongs to "2 - Chest": the number in front of a secret's name, or nothing. */
	private static String number(Secret s) { int i = s.name().indexOf(" - "); return i > 0 && i <= 2 && s.name().substring(0, i).chars().allMatch(Character::isDigit) ? s.name().substring(0, i) : ""; }

	/** run: you are among the rooms (not at the boss), so the secrets of the rooms you have been in are still worth showing. */
	private static void publish(Minecraft mc, boolean run) {
		Room r = current;
		List<Object[]> marks = new ArrayList<>(), lines = new ArrayList<>(), labels = new ArrayList<>();
		double x = mc.player.getX(), y = mc.player.getY() + 1, z = mc.player.getZ();
		if (r != null && r.plan == null) {
			if (r.failed) lines.add(new Object[]{"This room isn't in the list", 0xFF9A90A6});
			else if (r.checked > 0) lines.add(new Object[]{"Looking at this room...", 0xFF9A90A6});
		} else if (r != null) {
			List<Mark> open = new ArrayList<>();
			for (Mark m : r.marks) if (!m.done) open.add(m);
			open.sort(Comparator.comparingDouble(m -> m.far(x, y, z)));
			Mark near = null;
			for (Mark m : open) if (m.counted()) { near = m; break; }
			if (near == null && !open.isEmpty()) near = open.getFirst();
			// for the GUI mod: where it is, its color and name; and for its markers the kind, the number in front of the name, and whether it is the nearest
			for (Mark m : open) marks.add(new Object[]{m.x + .5, m.y + .5, m.z + .5, color(m.secret.kind()), label(m.secret), m.secret.kind(), number(m.secret), m == near, false});
			int all = r.all(), got = r.got();
			lines.add(new Object[]{r.plan.name() + "  \u00B7  " + (all == 0 ? "no secrets" : got + "/" + all + " secrets"), got >= all ? 0xFF8FE36A : 0xFFFFE9B8});
			if (near != null) {
				double up = near.y + .5 - y;
				lines.add(new Object[]{"Nearest: " + label(near.secret) + "  \u00B7  " + Math.round(near.far(x, y, z)) + " blocks" + (up > 2.5 ? ", up" : up < -2.5 ? ", down" : ""), color(near.secret.kind())});
			}
			// sparkles at the spots close to you
			for (Mark m : open) {
				if (m.far(x, y, z) > 28) continue;
				var type = switch (m.secret.kind()) { case "chest" -> ParticleTypes.HAPPY_VILLAGER; case "item" -> ParticleTypes.END_ROD; case "wither", "bat" -> ParticleTypes.WITCH; default -> ParticleTypes.FLAME; };
				for (int n = 0; n < 2; n++) mc.level.addParticle(type, m.x + .5 + (Math.random() - .5) * .8, m.y + .3 + Math.random() * .7, m.z + .5 + (Math.random() - .5) * .8, 0, .01, 0);
			}
		}
		// The rooms you have been in keep their marks for as long as Hypixel's count says something is left in them. Between two rooms the nearest of all is
		// the one to point at. The last value says that a mark is not in the room you stand in.
		if (run) {
			List<Mark> rest = new ArrayList<>();
			for (Room o : ROOMS.values()) if (o != r && o.visited && o.plan != null && o.got() < o.all()) for (Mark m : o.marks) if (!m.done) rest.add(m);
			rest.sort(Comparator.comparingDouble(m -> m.far(x, y, z)));
			Mark near = null;
			if (r == null) for (Mark m : rest) if (m.counted()) { near = m; break; }
			for (Mark m : rest) marks.add(new Object[]{m.x + .5, m.y + .5, m.z + .5, color(m.secret.kind()), label(m.secret), m.secret.kind(), number(m.secret), m == near, true});
		}
		// on every room of the map that is known (you have been in it, or your team opened it near you): how many secrets are still left in it, one number that counts down; a check mark at none left.
		// It stands in the middle of the room (for a room with a bend: in the square at the bend).
		if (anchored) for (Room o : ROOMS.values()) {
			if (o.plan == null) continue;
			int all = o.all(), left = all - o.got();
			// a puzzle room says which puzzle it is: the map then shows that puzzle's picture
			if (o.shape.equals("puzzle")) {
				String id = o.plan.id(), puzzle = id.contains("blaze") ? "blaze" : id.contains("boxes") ? "boulder" : id.contains("creeper") ? "creeper" : id.equals("ice-path") ? "icefill"
					: id.contains("silverfish") ? "icepath" : id.contains("teleport") ? "teleport" : id.contains("three-chests") ? "weirdos" : id.contains("tic-tac-toe") ? "tictactoe"
					: id.contains("trivia") ? "quiz" : id.contains("water") ? "water" : "";
				if (!puzzle.isEmpty()) labels.add(new Object[]{originX + o.minI * (size + 4) + 2, originY + o.minJ * (size + 4) + 2, "#" + puzzle, 0xFFFFFFFF, size});
			}
			if (all == 0) continue;
			float ci = (o.minI + o.maxI) / 2f, cj = (o.minJ + o.maxJ) / 2f;
			if (o.cells.size() != (o.maxI - o.minI + 1) * (o.maxJ - o.minJ + 1)) {
				int most = -1;
				for (long k : o.cells) {
					int i = (int) (k >> 32), j = (int) k, n = 0;
					for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) if (o.cells.contains(cell(i + d[0], j + d[1]))) n++;
					if (n > most) { most = n; ci = i; cj = j; }
				}
			}
			labels.add(new Object[]{originX + ci * (size + 4) + 2, originY + cj * (size + 4) + 2, left > 0 ? Integer.toString(left) : "\u2714", left <= 0 ? 0xFF57E05A : left < all ? 0xFFFFE96B : 0xFFFFFFFF, size});
		}
		marksOut = marks; linesOut = lines; labelsOut = labels;
	}

	/** For the compass of the GUI mod: x, y, z, color and name of every open secret in this room, nearest first. */
	public static Object marks() { return marksOut; }
	/** For the dungeon corner of the GUI mod: lines of text with their color. */
	public static Object lines() { return linesOut; }
	/** For the dungeon map of the GUI mod: x and y on Hypixel's map, the secrets still left in that room (a check mark at none), its color and the room's width. */
	public static Object labels() { return labelsOut; }
	/** One tick of the server's own clock has passed (see PingMixin). */
	public static void serverTick() { Puzzles.serverTick(); }
	/** For the puzzle helpers of the GUI mod: texts, markers and lines for the puzzle of the room you are in (see Puzzles). */
	public static Object hints() { return hintsOut; }
	/** For the tests: pretend to stand in this room, with its first corner at this place and not turned. A null room ends it. */
	public static void testRoom(String room, int cx, int cz) { forcedRoom = room; forcedTurn = room == null ? null : turn(Dir.NW, cx, cz); Puzzles.reset(); hintsOut = List.of(); }
	/** For the tests: the lines of text the puzzles hand over. */
	public static String testTexts() {
		StringBuilder all = new StringBuilder();
		for (Object[] h : hintsOut) if ("text".equals(h[0])) all.append(all.isEmpty() ? "" : " / ").append(h[1]);
		return all.toString();
	}
	/** For the tests: what the puzzles know, and how many texts, markers and lines they hand over. */
	public static String testPuzzles() {
		int texts = 0, marks = 0, lines = 0;
		for (Object[] h : hintsOut) { if ("text".equals(h[0])) texts++; else if ("mark".equals(h[0])) marks++; else lines++; }
		return Puzzles.state() + " | " + texts + " texts " + marks + " marks " + lines + " lines";
	}
	/** For the tests: the room line and the number on the map, as they show. */
	public static String testShown() {
		List<Object[]> l = linesOut, m = labelsOut;
		return (l.isEmpty() ? "" : String.valueOf(l.getFirst()[0])) + " | " + (m.isEmpty() ? "" : String.valueOf(m.getFirst()[2]));
	}

	// ---------- for the automatic test ----------

	/** Every text the map gets, sorted: the secrets left in each known room and the names of the puzzles. */
	public static String testLabels() { List<String> all = new ArrayList<>(); for (Object[] l : labelsOut) all.add(String.valueOf(l[2])); all.sort(null); return String.join(",", all); }

	public static String[] testNames() { return NAMES.clone(); }
	public static int[] testBlocks(String shape, String id) { return load(shape, id).blocks(); }
	public static int[][] testSecrets(String shape, String id) { List<Secret> s = load(shape, id).secrets(); int[][] out = new int[s.size()][]; for (int i = 0; i < out.length; i++) out[i] = new int[]{s.get(i).x(), s.get(i).y(), s.get(i).z()}; return out; }
	/** The open secrets of the room you are in: "1 Chest, 1 Entrance", with the place of each. */
	public static void testClick(int x, int y, int z) { used(new BlockPos(x, y, z)); }
	public static void testSaid(String text) { said(text); }
	public static List<Object[]> testOpen() { List<Object[]> out = new ArrayList<>(); if (current != null) for (Mark m : current.marks) if (!m.done) out.add(new Object[]{m.secret.name(), m.secret.kind(), m.x, m.y, m.z}); return out; }
	public static void testMarker(float x, float y) { testMarker = new float[]{x, y}; }
	public static String testState() {
		Room r = current;
		if (r == null) return "no room";
		if (r.plan == null) return (r.failed ? "failed " : "looking ") + r.shape + " " + r.checked;
		int open = 0;
		for (Mark m : r.marks) if (!m.done) open++;
		Mark f = r.marks.getFirst();
		return r.plan.id() + "|" + r.dir + "|" + r.marks.size() + "|" + f.x + "," + f.y + "," + f.z + "|" + r.found + "/" + r.total + "|" + open;
	}
}
