package com.sakirablossom.sbpchart;

import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.Command;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.ScoreHolder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Path;

/** Skyblock Progression Chart: the chart from the website as an in-game quest book. It only shows things. The one thing it can send are the roads you walk, and only after you said yes (see Walks). */
public final class ChartMod implements ClientModInitializer {
	static final Logger LOG = LoggerFactory.getLogger("skyblock-progression-chart");
	private static Data data;
	private static Progress progress;
	private static boolean openSoon = false, askSoon = false;
	private static int tick = 0;

	static Data data() { if (data == null) data = Data.load(); return data; }
	static Progress progress() { if (progress == null) progress = new Progress(data()); return progress; }

	@Override
	public void onInitializeClient() {
		KeyMapping.Category keys = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("skyblock-progression-chart", "main"));
		KeyMapping key = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.skyblock-progression-chart.open", InputConstants.KEY_J, keys));
		KeyMapping map = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.skyblock-progression-chart.map", InputConstants.KEY_M, keys));
		Mapping.pause = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.skyblock-progression-chart.map-pause", InputConstants.KEY_N, keys));
		Mapping.undo = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.skyblock-progression-chart.map-undo", InputConstants.KEY_U, keys));
		Mapping.delete = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.skyblock-progression-chart.map-delete", InputConstants.KEY_DELETE, keys));
		net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.addLast(net.minecraft.resources.Identifier.fromNamespaceAndPath("skyblock-progression-chart", "way"), (g, t) -> { Guide.hud(g); Mapping.hud(g); });
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			while (map.consumeClick()) {
				// In a dungeon the only map is the dungeon's own: the GUI mod shows it big in the middle of the screen, if it is installed.
				if (inDungeon(mc)) { for (Runnable big : FabricLoader.getInstance().getEntrypoints("skyblock-progression:dungeon-map", Runnable.class)) big.run(); continue; }
				theme(); progress().refresh(); mc.gui.setScreen(new MapScreen(null, "")); Sounds.open();
			}
			while (key.consumeClick()) openSoon = true;
			if (openSoon) { openSoon = false; open(); }
			if (++tick % 40 == 0 && mc.level != null) lookForNews(mc);
			if (mc.level != null) Guide.tick(mc, data().byId.get(progress().tracked()));
			Walks.tick(mc, Pads.flown);
			Mapping.tick(mc);
			if (!Mapping.on()) Pads.flown = null;
			if (askSoon) { askSoon = false; askRoads(); }
			PathNote.tick(mc);
		});
		ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> { if (!overlay) { Souls.chat(message.getString(), Minecraft.getInstance()); } return true; });
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, ctx) -> dispatcher.register(
			ClientCommands.literal("sbpchart").executes(c -> { openSoon = true; return Command.SINGLE_SUCCESS; })
				.then(ClientCommands.literal("path").executes(c -> { PathNote.start(Minecraft.getInstance()); return Command.SINGLE_SUCCESS; }))
				.then(ClientCommands.literal("roads").executes(c -> { askSoon = true; return Command.SINGLE_SUCCESS; }))
				.then(ClientCommands.literal("map").executes(c -> { Mapping.toggle(Minecraft.getInstance()); return Command.SINGLE_SUCCESS; }))));
	}

	/** Are you in a dungeon run? Hypixel's sidebar says "The Catacombs" then. */
	private static boolean inDungeon(Minecraft mc) {
		if (mc.level == null) return false;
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

	/** The tracker may have found new steps while you play. A new rank gets a sound and a line in your own chat. */
	private static void lookForNews(Minecraft mc) {
		int before = progress().rank();
		String profile = progress().profile();
		progress().refresh();
		int r = progress().rank();
		if (r <= before || !profile.equals(progress().profile()) || mc.player == null) return;
		Sounds.rankUp();
		mc.player.sendSystemMessage(Component.literal("Rank up! You are now " + data().rankName(r) + " on the chart. A new theme is waiting in the GUI settings.").withStyle(ChatFormatting.GOLD));
	}

	/** Uses the theme picked in the GUI mod, if that is installed. */
	private static void theme() {
		try {
			Path f = FabricLoader.getInstance().getConfigDir().resolve("skyblock-progression-gui.json");
			if (Files.exists(f)) Skin.use(Skin.valueOf(JsonParser.parseString(Files.readString(f)).getAsJsonObject().get("skin").getAsString()));
		} catch (Exception e) { /* no theme picked yet: Blossom */ }
	}

	// ---------- what other Skyblock Progression mods can ask for ----------

	public static void open() { theme(); progress().refresh(); Minecraft.getInstance().gui.setScreen(new ChartScreen()); Sounds.open(); }
	/** "Help us map the roads?" */
	static void askRoads() { theme(); Minecraft.getInstance().gui.setScreen(new RoadsAsk()); Sounds.page(); }
	/** The quest book, open at the step you track (or at your next one when you track none). */
	public static void openTracked() {
		open();
		Data.Step s = data().byId.get(progress().tracked());
		if (s == null && !progress().next().isEmpty()) s = progress().next().getFirst();
		if (s != null && Minecraft.getInstance().gui.screen() instanceof ChartScreen c) c.show(s.id, null);
	}
	/** For the automatic screenshots: track a step and act as if we were on that island. */
	public static void testGuide(String step, String area) { if (!progress().tracked().equals(step)) progress().track(step); Guide.pretend = area; }
	public static void testMap(String island, String npc, double zoom) { MapScreen m = new MapScreen(null, island); Minecraft.getInstance().gui.setScreen(m); if (npc != null) m.show(npc, zoom); }
	public static String testPlaces() { int all = 0, have = 0; StringBuilder no = new StringBuilder(); for (Data.Step s : data().quests) { all++; if (!Guide.spots(s).isEmpty()) have++; else no.append(s.id).append(" | "); } int st = 0, sh = 0; for (Data.Step s : data().byId.values()) if (s.npc == null) { st++; if (!Guide.spots(s).isEmpty()) sh++; } return have + " of " + all + " quests, " + sh + " of " + st + " steps; without: " + no; }
	/** For the tests: the way to a place, and leading there for the pictures. */
	public static String testWay(int x, int y, int z) { return Guide.test(Minecraft.getInstance(), new net.minecraft.core.BlockPos(x, y, z)); }
	public static String testLine() { return Guide.testLine(Minecraft.getInstance()); }
	public static void testGo(int x, int y, int z) { Way.forget(); Guide.go("Test", Guide.pretend, x, y, z); }
	public static int testPaintings() { return Guide.testPaintings(); }
	public static String testJump() { return Guide.testJump(); }
	public static String testPads() { return Pads.testPads(); }
	public static void testNoPads() { Pads.testForget(); }
	public static java.util.List<String> testMapping() { return Mapping.test(); }
	public static void testMappingShow(double x, double y, double z) { Mapping.testShow(x, y, z); }
	public static void testMappingToggle() { Mapping.toggle(Minecraft.getInstance()); }
	public static String testMappingSum() { return Mapping.sum(); }
	public static void testMappingOff() { Mapping.testClose(); }
	public static java.util.List<String> testWalks() { return Walks.test(); }
	public static String testWalksState() { return Walks.testState(); }
	public static String testWalksSent() { Walks.testSendNow(); return Walks.testSent; }
	public static void testAuto(boolean on, String to) { Walks.testAuto = on; Walks.testTo = to; }
	public static void testRoads(Boolean yes) { progress().roads(yes); }
	public static void testAsk() { askRoads(); }
	public static String testRoadsState() { return progress().roads() + " " + Math.round(progress().roadsSent()); }
	public static String testSaid() { return Guide.testSaid(); }
	public static boolean testEnded() { return Guide.testEnded(); }
	public static void testNote() { PathNote.start(Minecraft.getInstance()); }
	public static void testStop() { Guide.stop(); }
	public static void testArea(String area) { Guide.pretend = area; }
	/** 0 = Novice ... 9 = Superior. */
	public static Object rank() { return progress().rank(); }
	public static Object tracked() { Data.Step s = data().byId.get(progress().tracked()); return s == null ? "" : Souls.is(s) ? Souls.words(s, Minecraft.getInstance()) : s.title; }
	/** Where the way leads to, for a marker in the world: x, y, z, what it is, words. The GUI mod draws it. */
	public static Object wayMarks() {
		Data.Step s = data().byId.get(progress().tracked());
		Souls.Soul t = Souls.is(s) ? Souls.target() : null;
		if (t == null || !Souls.where(s, Guide.area(Minecraft.getInstance())).isEmpty()) return java.util.List.of();
		return java.util.Collections.singletonList(new Object[]{t.at()[0] + .5, t.at()[1] + .5, t.at()[2] + .5, "fairysoul", ""});
	}
	/** For the settings of the GUI mod: how the trail looks. The text of the button, what a click does, the words when you hover it. */
	public static java.util.List<Object[]> finderCells() {
		java.util.function.Supplier<String> text = () -> "Trail: " + Guide.STYLES[progress().way()];
		Runnable click = () -> progress().nextWay();
		return java.util.List.<Object[]>of(new Object[]{text, click, "How the way to your tracked step, or to somebody from the map, is shown. Petals: a trail of sparkles and petals. Line: a pink line on the ground with a frame at the goal. Or both. It only goes where you can walk."});
	}
	/** And one for its Extras: whether you help to map the roads (a click opens the question again). */
	public static java.util.List<Object[]> extraCells() {
		java.util.function.Supplier<String> help = () -> "Help map roads: " + (Boolean.TRUE.equals(progress().roads()) ? "On" : "Off");
		Runnable ask = ChartMod::askRoads;
		return java.util.List.<Object[]>of(new Object[]{help, ask, "Opens the question \"Help us map the roads?\". With On, the mod anonymously sends us where you walk on the public islands, so the trail can learn the roads."});
	}
	/** For the tests: ticks a step or a soul yourself (or not), reads the tracker's file again and says what is known. */
	public static String testBook(String tick, String soul) {
		Progress p = progress(); p.refresh();
		if (!tick.isEmpty()) p.toggle(tick);
		if (!soul.isEmpty()) p.toggleSoul(soul);
		return p.profile() + " steps " + p.count() + " souls " + p.souls().size();
	}
	/** For the tests: follows this step ("" only asks), and says which profile the book shows and what it leads to. */
	public static String testGoal(String id) { if (!id.isEmpty()) progress().track(id); return progress().profile() + " goal " + progress().tracked(); }
	public static void testTrail(int way) { while (progress().way() != way) progress().nextWay(); }
	/** For the tests. */
	public static String testSouls(String step, String area, double x, double y, double z) {
		Data.Step s = data().byId.get(step);
		Souls.forget();
		var t = Souls.next(s, area, new double[]{x, y, z});
		var left = Souls.of(s).stream().filter(i -> i.areas.contains(area)).flatMap(i -> i.all.stream()).filter(o -> o.at() != null && !Souls.has(o)).toList();
		double[] me = {x, y, z};
		var way = Souls.round(left, me);
		return Souls.count(s) + " | next " + (t == null ? "none" : t.key()) + " | " + way.size() + " in " + Math.round(Souls.length(way, me)) + " | go to " + Souls.where(s, area);
	}
	public static String testSoulLock(String step, String area, double x, double y, double z) { return Souls.testLock(data().byId.get(step), area, new double[]{x, y, z}); }
	public static void testSoulChat(String text) { Souls.chat(text, Minecraft.getInstance()); }
	public static void testSkip() { Souls.skip(); Guide.again(); }
	/** Another of our mods asks for the way to somebody: name, island, x, y, z. The trail leads there; on another island it waits for you. */
	public static void lead(Object[] to) {
		Minecraft mc = Minecraft.getInstance();
		String name = String.valueOf(to[0]), island = String.valueOf(to[1]);
		Guide.go(name, island, ((Number) to[2]).doubleValue(), ((Number) to[3]).doubleValue(), ((Number) to[4]).doubleValue());
		Sounds.track();
		if (mc.player != null) mc.player.sendSystemMessage(Component.literal(island.equals(Guide.area(mc)) ? "Follow the trail to " + name + "." : "Go to " + (island.isEmpty() ? "the right island" : island) + ": there the trail leads you to " + name + ".").withStyle(ChatFormatting.LIGHT_PURPLE));
	}
	/** Island of the tracked step when you are somewhere else, otherwise empty. */
	public static Object where() {
		Data.Step s = data().byId.get(progress().tracked());
		if (Souls.is(s)) { String to = Souls.where(s, Guide.area(Minecraft.getInstance())); if (!to.isEmpty()) return to; if (Souls.target() != null) return ""; }
		return Guide.spots(s).isEmpty() || Guide.here(s, Guide.area(Minecraft.getInstance())) != null ? "" : Guide.spots(s).getFirst().island();
	}
	/** The tracked step, or the first one that is open. */
	public static Object next() {
		Data.Step s = data().byId.get(progress().tracked());
		if (s == null && !progress().next().isEmpty()) s = progress().next().getFirst();
		return s == null ? "Everything done!" : s.title;
	}
}
