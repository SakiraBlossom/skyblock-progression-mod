package com.sakirablossom.sbpgui;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.saveddata.maps.MapDecoration;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The dungeon corner under your bars: Hypixel's own map of the run, your team (alive or dead) and how the run is going.
 * Everything here is what Hypixel shows you anyway: the map item in your last hotbar slot, the sidebar and the player list.
 * Nothing is looked up in the world, and nothing is shown that those three don't say.
 */
public final class Dungeon {
	private static final Pattern MATE = Pattern.compile("^\\[\\d+] (?:\\[[^\\]]+] )?(\\w{2,16})\\b.*\\((\\w+)(?: ([IVXLCDM0-9]+))?\\)$");
	private static final Pattern SIDE = Pattern.compile("^\\[(\\w)] (\\w{2,16}) (?:([\\d,.]+[kKmM]?) ?\\u2764|(DEAD))");
	private static final Pattern PUZZLE = Pattern.compile("^(.+?): \\[(.)](?: .*)?$");
	private static final Pattern GHOST = Pattern.compile("^\\u2620 (\\w{2,16}) .*became a ghost"), REVIVED = Pattern.compile("^\\u2763 (\\w{2,16}) was revived");
	private static final Map<String, Integer> KINDS = Map.of("Healer", 0xD98BFF, "Mage", 0x6FD8F2, "Berserk", 0xFF9A4D, "Archer", 0xF2C94E, "Tank", 0x6FD070);
	private static final Map<String, String> LETTERS = Map.of("H", "Healer", "M", "Mage", "B", "Berserk", "A", "Archer", "T", "Tank");

	record Mate(String name, String kind, boolean dead, String health) {}
	private static List<Mate> team = List.of();
	private static List<String[]> puzzles = List.of();
	private static String time = "", cleared = "", secrets = "", crypts = "", deaths = "", me = "";
	private static final Map<String, Long> GHOSTS = new HashMap<>();
	/** Set by the automatic tests, so the made-up run stays. */
	private static boolean frozen = false;

	private Dungeon() {}

	private static String clean(String s) { return s.replaceAll("\u00A7.", "").replaceAll("[\\uD800-\\uDFFF\\u200B-\\u200F\\uFE0F]", "").trim(); }
	private static String after(String s) { return s.substring(s.indexOf(':') + 1).trim(); }

	static void read(Minecraft mc) {
		if (mc.getConnection() == null || mc.player == null) return;
		MapItemSavedData d = data(mc);
		if (d != null) paint(d);
		if (frozen) return;
		List<PlayerInfo> all = new ArrayList<>(mc.getConnection().getListedOnlinePlayers());
		all.sort(Comparator.comparing((PlayerInfo p) -> p.getTeam() == null ? "" : p.getTeam().getName()).thenComparing(p -> p.getProfile().name(), String.CASE_INSENSITIVE_ORDER));      // the order you see them in
		List<String> tab = new ArrayList<>();
		for (PlayerInfo p : all) if (p.getTabListDisplayName() != null) tab.add(p.getTabListDisplayName().getString());
		feed(tab, Side.lines(mc), mc.player.getGameProfile().name());
	}

	static void leave() { if (frozen) return; team = List.of(); puzzles = List.of(); time = cleared = secrets = crypts = deaths = ""; GHOSTS.clear(); last = null; }

	/** Only read, never changed: someone died or is back. The player list says the same a few seconds later. */
	public static void chat(String text) {
		String s = clean(text);
		Matcher m;
		if ((m = GHOST.matcher(s)).find()) GHOSTS.put(m.group(1).equals("You") ? me : m.group(1), System.currentTimeMillis());
		else if ((m = REVIVED.matcher(s)).find()) GHOSTS.remove(m.group(1));
	}

	static void feed(List<String> tab, List<String> side, String self) {
		me = self;
		Map<String, String> kinds = new LinkedHashMap<>(), health = new HashMap<>(), letters = new HashMap<>();
		List<String[]> pz = new ArrayList<>();
		String t = "", c = "", count = "", part = "", cr = "", dd = "";
		for (String raw : tab) {
			String l = clean(raw);
			Matcher m = MATE.matcher(l);
			if (m.find()) { kinds.put(m.group(1), m.group(2)); continue; }
			m = PUZZLE.matcher(l);
			if (m.find() && "\u2726\u2714\u2716".contains(m.group(2))) pz.add(new String[]{m.group(1).trim(), m.group(2)});
			else if (l.startsWith("Secrets Found:")) { if (l.endsWith("%")) part = after(l); else count = after(l); }
			else if (l.startsWith("Crypts:")) cr = after(l);
			else if (l.startsWith("Team Deaths:") || l.startsWith("Deaths:")) dd = after(l).replaceAll("[()]", "");
		}
		for (String raw : side) {
			String l = clean(raw);
			if (l.startsWith("Time Elapsed:")) t = after(l);
			else if (l.startsWith("Cleared:")) c = after(l).split(" ")[0];
			else { Matcher m = SIDE.matcher(l); if (m.find()) { health.put(m.group(2), m.group(4) != null ? "DEAD" : m.group(3)); letters.put(m.group(2), m.group(1)); } }
		}
		if (kinds.isEmpty()) for (String n : health.keySet()) kinds.put(n, "");
		long now = System.currentTimeMillis();
		List<Mate> out = new ArrayList<>();
		for (var e : kinds.entrySet()) {
			String n = e.getKey(), k = e.getValue(), hp = "", letter = "";
			if (n.equals(self)) continue;
			for (var h : health.entrySet()) if (h.getKey().equals(n) || n.startsWith(h.getKey()) || h.getKey().startsWith(n)) { hp = h.getValue(); letter = letters.get(h.getKey()); }
			Long ghost = GHOSTS.get(n);
			boolean dead = k.equals("DEAD") || hp.equals("DEAD") || ghost != null && now - ghost < 6000;
			if (!KINDS.containsKey(k)) k = LETTERS.getOrDefault(letter, "");
			out.add(new Mate(n, k, dead, dead ? "" : hp));
		}
		team = out; puzzles = pz; time = t; cleared = c; crypts = cr; deaths = dd;
		secrets = count.isEmpty() ? part : part.isEmpty() ? count : count + " (" + part + ")";
	}

	// ---------- Hypixel's map ----------

	private static final Identifier MAP = Identifier.fromNamespaceAndPath("skyblock-progression-gui", "dungeon_map");
	private static DynamicTexture picture;
	private static MapId last;
	private static int stamp = 0;
	private static boolean drawn = false;

	/** The map Hypixel puts in your last hotbar slot in every run. */
	private static MapItemSavedData data(Minecraft mc) {
		ItemStack st = mc.player.getInventory().getItem(8);
		MapId id = st.is(net.minecraft.world.item.Items.FILLED_MAP) ? st.get(DataComponents.MAP_ID) : null;
		if (id != null) last = id;
		return last == null || mc.level == null ? null : MapItem.getSavedData(last, mc.level);
	}

	/** Copies the picture of the map, only when it has changed. */
	private static void paint(MapItemSavedData d) {
		int h = Arrays.hashCode(d.colors);
		if (h == stamp && picture != null) return;
		stamp = h;
		if (picture == null) { picture = new DynamicTexture(() -> "Skyblock Progression dungeon map", 128, 128, true); Minecraft.getInstance().getTextureManager().register(MAP, picture); }
		NativeImage px = picture.getPixels();
		if (px == null) return;
		boolean any = false;
		for (int y = 0; y < 128; y++) for (int x = 0; x < 128; x++) {
			int col = MapColor.getColorFromPackedId(d.colors[x + y * 128]);
			px.setPixel(x, y, col);
			any |= col >>> 24 != 0;
		}
		picture.upload();
		drawn = any;
	}

	private static Identifier face(Minecraft mc, String name) {
		PlayerInfo p = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(name);
		return (p != null ? p.getSkin() : DefaultPlayerSkin.get(UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8)))).body().texturePath();
	}

	private static void head(GuiGraphicsExtractor g, Identifier face, int x, int y, int edge) {
		g.fill(x - 1, y - 1, x + 9, y + 9, edge);
		g.blit(RenderPipelines.GUI_TEXTURED, face, x, y, 8, 8, 8, 8, 8, 8, 64, 64);
		g.blit(RenderPipelines.GUI_TEXTURED, face, x, y, 40, 8, 8, 8, 8, 8, 64, 64);
	}

	/** Returns the y under the map. */
	private static int map(GuiGraphicsExtractor g, Minecraft mc, int right, int y) {
		MapItemSavedData d = data(mc);
		if (d == null || picture == null || !drawn) return y;
		int s = (int) mc.getWindow().getGuiScale(), n = Math.max(1, Math.round(s * .66f)), size = (int) Math.ceil(128f * n / s), x = right - size;
		Skin k = Skin.now();
		g.fill(x - 2, y - 2, right + 2, y + size + 2, 0x70120D18);
		g.outline(x - 3, y - 3, size + 6, size + 6, 0xB0000000 | k.soft & 0xFFFFFF);
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale((float) n / s, (float) n / s);
		g.blit(RenderPipelines.GUI_TEXTURED, MAP, 0, 0, 0, 0, 128, 128, 128, 128, 128, 128);
		g.pose().popMatrix();
		// the marks Hypixel puts on its map: you, and your teammates in the order of the player list
		int i = 0;
		List<Mate> alive = team.stream().filter(m -> !m.dead).toList();
		for (MapDecoration m : d.getDecorations()) {
			float px = (m.x() / 2f + 64) * n / s, py = (m.y() / 2f + 64) * n / s;
			if (px < 0 || py < 0 || px > size || py > size) continue;
			int cx = x + Math.round(px), cy = y + Math.round(py);
			boolean self = m.type().value().equals(MapDecorationTypes.FRAME.value());
			Mate mate = self || i >= alive.size() ? null : alive.get(i++);
			String name = self ? me : mate == null ? "" : mate.name;
			int edge = self ? 0xFFFFFFFF : 0xFF000000 | (mate == null ? 0x8C8494 : KINDS.getOrDefault(mate.kind, 0xBFB6C8));
			if (name.isEmpty()) { g.fill(cx - 2, cy - 2, cx + 2, cy + 2, edge); continue; }
			double a = Math.toRadians(m.rot() * 22.5);
			int tx = cx + (int) Math.round(-Math.sin(a) * 7), ty = cy + (int) Math.round(Math.cos(a) * 7);
			g.fill(tx - 1, ty - 1, tx + 1, ty + 1, edge);                  // which way they look
			head(g, face(mc, name), cx - 4, cy - 4, edge);
		}
		// what an add-on knows about the rooms (how many secrets), in the top left corner of the room
		float half = Math.max(1, Math.round(s * .5f)) / (float) s;
		for (Object[] l : Extras.labels()) {
			float lx = ((Number) l[0]).floatValue() * n / s, ly = ((Number) l[1]).floatValue() * n / s;
			if (lx < 0 || ly < 0 || lx > size - 3 || ly > size - 4) continue;
			g.pose().pushMatrix();
			g.pose().translate(x + lx, y + ly);
			g.pose().scale(half, half);
			g.text(mc.font, String.valueOf(l[2]), 0, 0, (Integer) l[3], true);
			g.pose().popMatrix();
		}
		return y + size + 7;
	}

	// ---------- the corner ----------

	static void draw(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		Config c = GuiMod.config();
		if (mc.player == null || !Side.dungeon || mc.gui.screen() instanceof SbScreen<?>) return;
		int right = g.guiWidth() - 8, y = c.style.hearts() ? 54 : 68, low = g.guiHeight() - 60;
		if (c.dungeonMap && !BossBars.fighting) y = map(g, mc, right, y);
		if (!c.dungeonInfo) return;
		Font f = mc.font;
		for (Mate m : team) {
			if (y + 10 > low) return;
			String v = m.dead ? "DEAD" : m.health.isEmpty() ? "" : m.health + "\u2764", tag = m.kind.isEmpty() ? "" : m.kind.substring(0, 1);
			int room = 150 - 20 - f.width(v) - 6;
			String name = f.width(m.name) <= room ? m.name : f.plainSubstrByWidth(m.name, room - 4) + "..";
			int x = right - Math.max(96, 20 + f.width(name) + 6 + f.width(v));
			head(g, face(mc, m.name), x, y, 0xFF000000 | KINDS.getOrDefault(m.kind, 0x8C8494));
			if (m.dead) g.fill(x, y, x + 8, y + 8, 0xB0140E1A);
			g.text(f, tag, x + 12, y, 0xFF000000 | KINDS.getOrDefault(m.kind, 0xBFB6C8), true);
			g.text(f, name, x + 20, y, m.dead ? 0xFF8C8494 : 0xFFFFFFFF, true);
			g.text(f, v, right - f.width(v), y, m.dead ? 0xFFFF5F5F : 0xFFFF9A9A, true);
			y += 11;
		}
		if (!team.isEmpty()) y += 2;
		for (Object[] l : Extras.lines()) y = small(g, f, String.valueOf(l[0]), right, y, (Integer) l[1], low);      // the room you are in
		y = small(g, f, join(time, cleared.isEmpty() ? "" : "Cleared " + cleared), right, y, 0xFFEDE4F4, low);
		y = small(g, f, join(secrets.isEmpty() ? "" : "Secrets " + secrets, crypts.isEmpty() ? "" : "Crypts " + crypts, deaths.isEmpty() ? "" : "Deaths " + deaths), right, y, 0xFFCFC4DA, low);
		for (String[] p : puzzles) {
			int col = p[1].equals("\u2714") ? 0xFF8FE36A : p[1].equals("\u2716") ? 0xFFFF7A6E : 0xFFFFD86B;
			y = small(g, f, p[1] + " " + p[0], right, y, col, low);
		}
	}

	private static String join(String... parts) {
		StringBuilder b = new StringBuilder();
		for (String p : parts) if (!p.isEmpty()) b.append(b.isEmpty() ? "" : "  \u00B7  ").append(p);
		return b.toString();
	}

	/** One line of small print, ending at the right edge. */
	private static int small(GuiGraphicsExtractor g, Font f, String s, int right, int y, int color, int low) {
		if (s.isEmpty() || y + 8 > low) return y;
		float k = Skin.fine();
		g.pose().pushMatrix();
		g.pose().translate(right - (float) Math.ceil(f.width(s) * k), y);
		g.pose().scale(k, k);
		g.text(f, s, 0, 0, color, true);
		g.pose().popMatrix();
		return y + 8;
	}

	/** For the automatic tests: a made-up run. */
	public static void testFeed(List<String> tab, List<String> side, String self) { frozen = false; feed(tab, side, self); frozen = true; }
	public static void testEnd() { frozen = false; leave(); }
	public static String testTeam() { StringBuilder b = new StringBuilder(); for (Mate m : team) b.append(m.name).append(':').append(m.kind).append(':').append(m.dead ? "dead" : m.health).append(' '); return b.toString().trim() + " | " + time + " | " + cleared + " | " + secrets + " | " + crypts + " | " + deaths + " | " + puzzles.size(); }
	public static boolean testMap() { return drawn; }
}
