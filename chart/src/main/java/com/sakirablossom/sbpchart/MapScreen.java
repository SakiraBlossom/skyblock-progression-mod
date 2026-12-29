package com.sakirablossom.sbpchart;

import com.google.gson.Gson;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The map page (key M): our own drawings of the islands with their characters. You have to open it; nothing stays on the screen while you play.
 * It shows fixed positions and yourself, never other players, mobs or anything read from the world.
 */
public final class MapScreen extends Screen {
	static final class Island {
		String id, name, area;
		double s, ox, oy;
		double[] box;
		List<List<Object>> zones, npcs;
		double u(double x) { return ox + x * s; }
		double v(double z) { return oy + z * s; }
		boolean has(double x, double z) { return x >= box[0] - 40 && z >= box[1] - 40 && x <= box[2] + 40 && z <= box[3] + 40; }
	}
	private record Hit(int x, int y, int w, int h, Runnable click) { boolean has(double mx, double my) { return mx >= x && my >= y && mx < x + w && my < y + h; } }
	private record Pin(String name, double x, double y, double z, boolean quest) {}

	private static Island[] islands;
	private static Island last;
	private static final int LIST = 138;

	private final List<Hit> hits = new ArrayList<>();
	private final Screen before;
	private Island isl;
	private EditBox search;
	private double zoom = 1, cx = .5, cy = .5;
	private boolean dragging = false;
	private int listScroll = 0, listMax = 0;
	private Pin picked;
	/** The area whose people are listed under its button, from A to Z; how far that small window is scrolled; where it is; and who the mouse points at in it. */
	private Island open;
	private int peopleScroll = 0, peopleMax = 0;
	private int[] peopleBox;
	private boolean reveal = false;
	private Pin point;

	static Island[] all() {
		if (islands == null) try (var in = new InputStreamReader(MapScreen.class.getResourceAsStream("/maps.json"), StandardCharsets.UTF_8)) { islands = new Gson().fromJson(in, Island[].class); }
		catch (Exception e) { throw new IllegalStateException("maps.json is broken", e); }
		return islands;
	}

	/** The island you are on. The farming islands share one area, so the position decides. */
	static Island here(double x, double z, String area) {
		for (Island i : all()) if (i.area.equals(area) && i.has(x, z)) return i;
		for (Island i : all()) if (i.area.equals(area)) return i;
		return null;
	}

	public MapScreen(Screen before, String islandId) {
		super(Component.literal("Map"));
		this.before = before;
		for (Island i : all()) if (i.id.equals(islandId)) isl = i;
	}

	@Override
	protected void init() {
		if (isl == null) { var p = minecraft.player; isl = p == null ? null : here(p.getX(), p.getZ(), Guide.area(minecraft)); }
		if (isl == null) isl = last != null ? last : all()[0];
		last = isl;
		String text = search == null ? "" : search.getValue();
		search = new EditBox(font, 18, 32, LIST - 26, 10, Component.literal("Search"));
		search.setBordered(false);
		search.setHint(Component.literal("Find someone...").withColor(0xA79FB0));
		search.setValue(text);
		search.setResponder(s -> { listScroll = 0; });
		addRenderableWidget(search);
	}

	private void go(Island i) { isl = last = i; zoom = 1; cx = cy = .5; picked = null; Sounds.page(); }
	/** A click on an area shows its map and opens the list of its people; another click closes the list. */
	private void area(Island i) {
		boolean close = i == open;
		if (i != isl) go(i); else Sounds.page();
		open = close || i.npcs.isEmpty() ? null : i; peopleScroll = 0; reveal = open != null;
	}
	private List<Pin> people(Island i) { List<Pin> l = pins(i); l.sort(java.util.Comparator.comparing(Pin::name, String.CASE_INSENSITIVE_ORDER)); return l; }
	private String query() { return search.getValue().toLowerCase(Locale.ROOT).trim(); }

	private static double num(Object o) { return ((Number) o).doubleValue(); }
	private List<Pin> pins(Island i) {
		List<Pin> out = new ArrayList<>();
		for (List<Object> n : i.npcs) { String name = String.valueOf(n.get(0)); out.add(new Pin(name, num(n.get(1)), num(n.get(2)), num(n.get(3)), quest(name))); }
		return out;
	}

	/** Does this character have a quest you can do right now? */
	private static boolean quest(String name) {
		Progress p = ChartMod.progress();
		for (Data.Step s : ChartMod.data().quests) if (name.equalsIgnoreCase(s.npc) && !s.optional && !p.done.contains(s.id) && p.open(s)) return true;
		return false;
	}

	// ---------- drawing ----------

	private int mapX() { return LIST + 14; }
	private int mapW() { return width - mapX() - 6; }
	private double size() { return Math.min(mapW() - 16, height - 44) * zoom; }
	private double px(double u) { return mapX() + mapW() / 2.0 + (u - cx) * size(); }
	private double py(double v) { return 20 + (height - 26) / 2.0 + (v - cy) * size(); }

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float a) {
		Skin k = Skin.now();
		hits.clear();
		g.fillGradient(0, 0, width, height, 0xF0141330, 0xF0502F63);
		for (int i = 0; i < 90; i++) { int x = (i * 7919 + 31) % width, y = (i * 5417 + 11) % (height * 3 / 4); g.fill(x, y, x + 1, y + 1, (60 + i * 37 % 150) << 24 | 0xFFF3DF); }
		map(g, k, mx, my);
		list(g, k, mx, my);
		ribbon(g, k, mapX() + mapW() / 2, 5, isl.name);
		if (picked != null) card(g, k, mx, my);
	}

	private void ribbon(GuiGraphicsExtractor g, Skin k, int mid, int y, String t) {
		int w = Math.max(90, font.width(t) + 34);
		k.plate(g, mid - w / 2, y, w);
		g.text(font, t, mid - font.width(t) / 2, y + 4, k.ribbonText(), false);
	}

	private void outlined(GuiGraphicsExtractor g, String t, int x, int y, int c) {
		for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) if (dx != 0 || dy != 0) g.text(font, t, x + dx, y + dy, 0xFF221428, false);
		g.text(font, t, x, y, c, false);
	}

	private void small(GuiGraphicsExtractor g, String t, double mid, double y, int c) {
		g.pose().pushMatrix();
		g.pose().translate((float) mid, (float) y);
		g.pose().scale(Skin.fine(), Skin.fine());
		outlined(g, t, -font.width(t) / 2, 0, c);
		g.pose().popMatrix();
	}

	private void map(GuiGraphicsExtractor g, Skin k, int mx, int my) {
		int x0 = mapX(), y0 = 14, x1 = width - 6, y1 = height - 6;
		g.enableScissor(x0, y0, x1, y1);
		int s = (int) size(), left = (int) px(0), top = (int) py(0);
		g.blit(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath("skyblock-progression-chart", "textures/map/" + isl.id + ".png"), left, top, 0, 0, s, s, 512, 512, 512, 512);
		String q = query();
		boolean in = mx >= x0 && my >= y0 && mx < x1 && my < y1 && !(picked != null && over(mx, my));
		Pin hot = null;
		double best = 7 * 7;
		List<Pin> all = pins(isl);
		if (in) for (Pin p : all) { double dx = px(isl.u(p.x())) - mx, dy = py(isl.v(p.z())) - my, d = dx * dx + dy * dy; if (d < best) { best = d; hot = p; } }
		if (!in && point != null && open == isl) hot = point;                       // you point at somebody in the list
		taken.clear();
		for (List<Object> z : isl.zones) label(g, String.valueOf(z.get(0)), (int) px(isl.u(num(z.get(1)))), (int) py(isl.v(num(z.get(2)))) - 3, 0xFFFFF1CF, true);
		for (Pin p : all) if (p.quest()) pin(g, p, p == hot || p.equals(picked), q);
		for (Pin p : all) if (!p.quest()) pin(g, p, p == hot || p.equals(picked), q);
		// your tracked step, if it has a place on this island
		Data.Step t = ChartMod.data().byId.get(ChartMod.progress().tracked());
		Guide.Spot spot = Guide.here(t, isl.area);
		double[] goal = spot == null ? null : spot.at();
		if (goal != null && isl.has(goal[0], goal[2])) {
			int gx = (int) px(isl.u(goal[0])), gy = (int) py(isl.v(goal[2])), up = (int) (2 * Math.sin(System.currentTimeMillis() / 250.0));
			Skin.icon(g, Skin.Icon.MENU, gx - 8, gy - 18 + up);
			small(g, t.title, gx, gy + 3, 0xFFFFE96B);
		}
		// you
		var me = minecraft.player;
		if (me != null && here(me.getX(), me.getZ(), Guide.area(minecraft)) == isl) {
			g.pose().pushMatrix();
			g.pose().translate((float) px(isl.u(me.getX())), (float) py(isl.v(me.getZ())));
			g.pose().rotate((float) Math.toRadians(me.getYRot() + 180));
			for (int i = 0; i < 7; i++) { g.fill(-i / 2 - 2, i - 6, i / 2 + 3, i - 5, 0xFF221428); }
			for (int i = 0; i < 6; i++) g.fill(-i / 2, i - 5, i / 2 + 1, i - 4, i < 2 ? 0xFFFFFFFF : 0xFFFF5F8F);
			g.pose().popMatrix();
			small(g, "You", px(isl.u(me.getX())), py(isl.v(me.getZ())) + 5, 0xFFFFC4DC);
		}
		if (hot != null) {
			final Pin h = hot;
			hits.add(new Hit((int) px(isl.u(h.x())) - 7, (int) py(isl.v(h.z())) - 7, 14, 14, () -> { picked = h; Sounds.page(); }));
			int hx = (int) px(isl.u(h.x())), hy = (int) py(isl.v(h.z())), w = font.width(h.name());
			int tx = Math.clamp(hx - w / 2, x0 + 4, Math.max(x0 + 4, x1 - w - 4));
			g.fill(tx - 4, hy - 20, tx + w + 4, hy - 8, 0xE8221428);
			g.fill(tx - 3, hy - 19, tx + w + 3, hy - 9, 0xFF3A2744);
			g.text(font, h.name(), tx, hy - 18, h.quest() ? 0xFFFFE27A : 0xFFFFFFFF, false);
		}
		g.disableScissor();
		String help = "Drag to move, scroll to zoom. Drawn by hand, so not exact.";
		small(g, help, x0 + mapW() / 2.0, height - 14, 0xFFD9CBE2);
	}

	/** Names never cover each other: a name that doesn't fit shows when you zoom in more or point at the pin. */
	private final List<int[]> taken = new ArrayList<>();
	private void label(GuiGraphicsExtractor g, String t, int x, int y, int c, boolean always) {
		int w = font.width(t) * 3 / 8 + 2;
		for (int[] b : taken) if (!always && x - w < b[2] && x + w > b[0] && y < b[3] && y + 8 > b[1]) return;
		taken.add(new int[]{x - w, y, x + w, y + 8});
		small(g, t, x, y, c);
	}

	/** Gold "!" for an open quest, a small white dot for everyone else. */
	private void pin(GuiGraphicsExtractor g, Pin p, boolean hot, String q) {
		int x = (int) px(isl.u(p.x())), y = (int) py(isl.v(p.z()));
		boolean hit = !q.isEmpty() && p.name().toLowerCase(Locale.ROOT).contains(q);
		if (!q.isEmpty() && !hit) { g.fill(x - 1, y - 1, x + 1, y + 1, 0x70FFFFFF); return; }
		if (p.quest()) {
			g.fill(x - 3, y - 6, x + 3, y + 5, 0xFF221428);
			g.fill(x - 2, y - 5, x + 2, y + 1, 0xFFFFD33D); g.fill(x - 2, y + 2, x + 2, y + 4, 0xFFFFD33D); g.fill(x - 2, y - 5, x, y + 1, 0xFFFFEE9A);
		} else {
			int r = hot || hit ? 3 : 2;
			g.fill(x - r, y - r + 1, x + r, y + r - 1, 0xFF221428); g.fill(x - r + 1, y - r, x + r - 1, y + r, 0xFF221428);
			g.fill(x - r + 1, y - r + 1, x + r - 1, y + r - 1, hit ? 0xFF7FF0E4 : hot ? 0xFFFF9EC4 : 0xFFFFF1DC);
		}
		if (zoom >= 2.2 || hit || p.quest() && zoom >= 1.4) label(g, p.name(), x, y + 5, hit ? 0xFF7FF0E4 : p.quest() ? 0xFFFFE27A : 0xFFFFFFFF, hot || hit);
	}

	private void list(GuiGraphicsExtractor g, Skin k, int mx, int my) {
		k.panel(g, 4, 14, LIST + 4, height - 20);
		ribbon(g, k, 6 + LIST / 2, 8, "Map");
		g.fill(14, 29, LIST - 4, 43, search.isFocused() ? k.accent : 0xFF000000 | Skin.mix(k.soft & 0xFFFFFF, 0, .45f));
		g.fill(15, 30, LIST - 5, 42, 0xFF1C1622);
		String q = query();
		int y0 = 47, y1 = height - 17, y;
		if (q.isEmpty()) {
			int row = 17;
			List<Pin> who = open == null ? List.of() : people(open);
			int line = 11, room = Math.max(4, Math.min(10, (y1 - y0) * 3 / 5 / line)), tall = open == null ? 0 : Math.min(room, who.size()) * line + 7;
			listMax = Math.max(0, all().length * row + tall - (y1 - y0));
			if (reveal) {                                                       // bring the whole small window into view
				reveal = false;
				int at = 0; while (all()[at] != open) at++;
				listScroll = Math.max(listScroll, (at + 1) * row + tall - (y1 - y0)); listScroll = Math.min(listScroll, at * row);
			}
			listScroll = Math.clamp(listScroll, 0, listMax);
			y = y0 - listScroll;
			point = null; peopleBox = null;
			g.enableScissor(8, y0, LIST + 2, y1);
			for (Island i : all()) {
				boolean hot = my >= Math.max(y, y0) && my < Math.min(y + row - 1, y1) && mx >= 14 && mx < LIST - 3;
				if (y > y0 - row && y < y1) {
					k.button(g, 14, y, LIST - 17, row - 1, hot || i == isl);
					g.text(font, i.name, 20, y + 4, i == isl ? k.accent : k.text, k.dark);
					if (!i.npcs.isEmpty()) arrow(g, LIST - 13, y + 6, i == open, i == isl ? k.accent : k.soft);
					hits.add(new Hit(14, Math.max(y, y0), LIST - 17, Math.min(y + row - 1, y1) - Math.max(y, y0), () -> area(i)));
				}
				y += row;
				if (i == open) { people(g, k, who, y, tall, line, mx, my, y0, y1); y += tall; }
			}
			g.disableScissor();
			return;
		}
		// everyone whose name fits, on every island
		record Found(Island i, Pin p) {}
		List<Found> found = new ArrayList<>();
		for (Island i : all()) for (Pin p : pins(i)) if (p.name().toLowerCase(Locale.ROOT).contains(q) && found.size() < 60) found.add(new Found(i, p));
		int row = 22;
		listMax = Math.max(0, found.size() * row - (y1 - y0));
		listScroll = Math.clamp(listScroll, 0, listMax);
		y = y0 - listScroll;
		g.enableScissor(8, y0, LIST + 2, y1);
		for (Found f : found) {
			if (y > y0 - row && y < y1) {
				boolean hot = my >= Math.max(y, y0) && my < Math.min(y + row - 1, y1) && mx >= 14 && mx < LIST - 3;
				k.button(g, 14, y, LIST - 17, row - 1, hot);
				g.text(font, cut(f.p().name(), LIST - 30), 20, y + 3, k.text, k.dark);
				g.pose().pushMatrix(); g.pose().translate(20, y + 12); g.pose().scale(Skin.fine(), Skin.fine()); g.text(font, f.i().name, 0, 0, k.soft, false); g.pose().popMatrix();
				hits.add(new Hit(14, Math.max(y, y0), LIST - 17, Math.min(y + row - 1, y1) - Math.max(y, y0), () -> { go(f.i()); picked = f.p(); cx = f.i().u(f.p().x()); cy = f.i().v(f.p().z()); zoom = 1.8; }));
			}
			y += row;
		}
		if (found.isEmpty()) g.text(font, "Nobody found.", 18, y0 + 4, k.soft, k.dark);
		g.disableScissor();
	}

	/** A small arrow: to the side when closed, down when open. */
	private static void arrow(GuiGraphicsExtractor g, int x, int y, boolean down, int c) {
		if (down) for (int i = 0; i < 3; i++) g.fill(x + i, y + 1 + i, x + 5 - i, y + 2 + i, c); else for (int i = 0; i < 3; i++) g.fill(x + 1 + i, y + i, x + 2 + i, y + 5 - i, c);
	}

	/** The small window under an area: everybody there from A to Z. A gold "!" is an open quest. A click shows the person on the map. */
	private void people(GuiGraphicsExtractor g, Skin k, List<Pin> who, int y, int tall, int line, int mx, int my, int y0, int y1) {
		int x = 17, w = LIST - 23, top = y, in = tall - 7;
		peopleMax = Math.max(0, who.size() * line - in);
		peopleScroll = Math.clamp(peopleScroll, 0, peopleMax);
		peopleBox = new int[]{x, Math.max(top, y0), x + w, Math.min(top + tall - 3, y1)};
		g.fill(x, top, x + w, top + tall - 3, 0xFF000000 | Skin.mix(k.soft & 0xFFFFFF, 0, .45f));
		g.fill(x + 1, top, x + w - 1, top + tall - 4, 0xFF1C1622);
		int a = Math.max(top + 1, y0), b = Math.min(top + 1 + in + 1, y1);
		if (b <= a) return;
		g.enableScissor(x + 1, a, x + w - 1, b);
		char before = 0;
		int yy = top + 2 - peopleScroll;
		for (Pin p : who) {
			char first = Character.toUpperCase(p.name().charAt(0));
			if (yy > a - line && yy < b) {
				boolean hot = mx >= x + 1 && mx < x + w - 1 && my >= Math.max(yy - 1, a) && my < Math.min(yy + line - 1, b), on = p.equals(picked);
				if (hot) point = p;
				if (hot || on) g.fill(x + 1, yy - 1, x + w - 1, yy + line - 1, on ? 0x40FFFFFF : 0x24FFFFFF);
				int fit = w - (p.quest() ? 20 : 12);
				boolean longName = font.width(p.name()) > fit;                           // a long name is written smaller, so that all of it can be read
				String s = longName ? cut(p.name(), (int) (fit / Skin.fine())) : p.name();
				int c = on ? k.dark ? k.accent : 0xFFFF9EC4 : hot ? 0xFFFFFFFF : 0xFFE9DDEA;
				g.pose().pushMatrix(); g.pose().translate(x + 5, longName ? yy + 1.5f : yy); if (longName) g.pose().scale(Skin.fine(), Skin.fine());
				g.text(font, s, 0, 0, c, false);
				if (first != before && !on) g.text(font, s.substring(0, 1), 0, 0, k.dark ? k.accent : 0xFFFFC766, false);      // the first one of each letter
				g.pose().popMatrix();
				if (p.quest()) g.text(font, "!", x + w - 9, yy, 0xFFFFD33D, false);
				hits.add(new Hit(x + 1, Math.max(yy - 1, a), w - 2, Math.min(yy + line - 1, b) - Math.max(yy - 1, a), () -> { picked = p; cx = isl.u(p.x()); cy = isl.v(p.z()); zoom = Math.max(zoom, 1.8); Sounds.page(); }));
			}
			before = first;
			yy += line;
		}
		g.disableScissor();
		if (peopleMax > 0) { int bar = Math.max(8, in * in / (who.size() * line)), at = top + 1 + (in - bar) * peopleScroll / peopleMax; g.enableScissor(x, a, x + w, b); g.fill(x + w - 3, at, x + w - 1, at + bar, 0xFF000000 | k.accent); g.disableScissor(); }
	}

	private String cut(String s, int w) { return font.width(s) <= w ? s : font.plainSubstrByWidth(s, w - font.width("...")) + "..."; }

	// ---------- the card of one character ----------

	private int cardW() { return 176; }
	private int cardH() { return 74 + quests().size() * 11; }
	private boolean over(double mx, double my) { return mx >= width - 12 - cardW() && my >= 26 && my < 26 + cardH(); }
	private List<Data.Step> quests() { List<Data.Step> l = new ArrayList<>(); for (Data.Step s : ChartMod.data().quests) if (picked.name().equalsIgnoreCase(s.npc) && l.size() < 6) l.add(s); return l; }

	private void card(GuiGraphicsExtractor g, Skin k, int mx, int my) {
		int w = cardW(), h = cardH(), x = width - 12 - w, y = 26;
		g.nextStratum();
		k.soft(g, x, y, w, h);
		hits.add(0, new Hit(x, y, w, h, () -> {}));
		g.text(font, cut(picked.name(), w - 34), x + 10, y + 9, k.accent, k.dark);
		g.text(font, isl.name + "  " + (int) picked.x() + ", " + (int) picked.y() + ", " + (int) picked.z(), x + 10, y + 21, k.soft, k.dark);
		int yy = y + 35;
		for (Data.Step s : quests()) {
			boolean ok = ChartMod.progress().done.contains(s.id), hot = mx >= x + 8 && mx < x + w - 8 && my >= yy - 1 && my < yy + 10;
			if (hot) g.fill(x + 7, yy - 1, x + w - 7, yy + 10, 0x30FFFFFF);
			g.text(font, (ok ? "+ " : "! ") + cut(s.title, w - 34), x + 10, yy, ok ? k.soft : k.text, k.dark);
			hits.add(new Hit(x + 8, yy - 1, w - 16, 11, () -> { var c = new ChartScreen(); minecraft.gui.setScreen(c); c.show(s.id, null); }));
			yy += 11;
		}
		boolean there = Guide.going(picked.name());
		int by = y + h - 29;
		k.button(g, x + 9, by, w - 18, 20, mx >= x + 9 && mx < x + w - 9 && my >= by && my < by + 20);
		String t = there ? "Stop the petal trail" : "Show me the way";
		g.text(font, t, x + (w - font.width(t)) / 2, by + 6, k.text, k.dark);
		hits.add(new Hit(x + 9, by, w - 18, 20, () -> { if (there) Guide.stop(); else { Guide.go(picked.name(), isl.area, picked.x(), picked.y(), picked.z()); Sounds.track(); } }));
		boolean xh = mx >= x + w - 22 && mx < x + w - 6 && my >= y + 5 && my < y + 21;
		Skin.mini(g, Skin.Icon.CLOSE, x + w - 19, y + (xh ? 7 : 8));
		hits.add(new Hit(x + w - 22, y + 5, 16, 16, () -> picked = null));
	}

	/** For the tests: the middle of a button on the left, where people are listed, and what is open. */
	public int[] testArea(String id) { int y = 47 - listScroll; for (Island i : all()) { if (i.id.equals(id)) return new int[]{60, y + 8}; y += 17; if (i == open && peopleBox != null) y += Math.min(Math.max(4, Math.min(10, (height - 17 - 47) * 3 / 5 / 11)), i.npcs.size()) * 11 + 7; } return new int[0]; }
	public int[] testPeople() { return peopleBox; }
	public String testOpen() { List<Pin> l = open == null ? List.of() : people(open); return (open == null ? "closed" : open.name + " " + l.size() + ": " + String.join(", ", l.stream().limit(3).map(Pin::name).toList())) + " | " + isl.name + " | scroll " + peopleScroll + "/" + peopleMax + " | " + (picked == null ? "nobody" : picked.name()); }
	/** For the automatic screenshots. */
	public void show(String npc, double z) { zoom = z; for (Pin p : pins(isl)) if (p.name().equals(npc)) { picked = p; cx = isl.u(p.x()); cy = isl.v(p.z()); } }

	// ---------- mouse and keys ----------

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean doubled) {
		if (search.isFocused() && !search.isMouseOver(e.x(), e.y())) { search.setFocused(false); setFocused(null); }
		if (super.mouseClicked(e, doubled)) return true;
		pressed = null; moved = 0;
		for (Hit h : hits.reversed()) if (h.has(e.x(), e.y())) { if (e.x() > mapX()) { pressed = h; break; } h.click().run(); return true; }
		return dragging = e.x() > mapX();
	}
	@Override
	public boolean mouseReleased(MouseButtonEvent e) {
		Hit h = pressed;
		pressed = null; dragging = false;
		if (h != null && moved < 4 && h.has(e.x(), e.y())) { h.click().run(); return true; }
		return super.mouseReleased(e);
	}
	/** What you pressed on. It only counts when you let go without dragging. */
	private Hit pressed;
	private double moved;



	@Override
	public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
		if (!dragging) return super.mouseDragged(e, dx, dy);
		moved += Math.abs(dx) + Math.abs(dy);
		if (pressed != null && moved < 4) return true;
		cx = Math.clamp(cx - dx / size(), 0, 1); cy = Math.clamp(cy - dy / size(), 0, 1);
		return true;
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double dx, double dy) {
		if (peopleBox != null && peopleMax > 0 && mx >= peopleBox[0] && mx < peopleBox[2] && my >= peopleBox[1] && my < peopleBox[3]) { peopleScroll = Math.clamp(peopleScroll - (int) (dy * 22), 0, peopleMax); return true; }
		if (mx < mapX()) { listScroll = Math.clamp(listScroll - (int) (dy * 20), 0, listMax); return true; }
		double u = cx + (mx - mapX() - mapW() / 2.0) / size(), v = cy + (my - 20 - (height - 26) / 2.0) / size();
		zoom = Math.clamp(zoom * (dy > 0 ? 1.2 : 1 / 1.2), 1, 6);
		cx = Math.clamp(u - (mx - mapX() - mapW() / 2.0) / size(), 0, 1); cy = Math.clamp(v - (my - 20 - (height - 26) / 2.0) / size(), 0, 1);
		if (zoom <= 1.01) cx = cy = .5;
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent e) {
		if (search.isFocused() && e.key() != InputConstants.KEY_ESCAPE) { search.keyPressed(e); return true; }
		if (e.key() == InputConstants.KEY_M || minecraft.options.keyInventory.matches(e)) { minecraft.gui.setScreen(null); return true; }
		return super.keyPressed(e);
	}

	@Override public void onClose() { minecraft.gui.setScreen(before); }
	@Override public boolean isPauseScreen() { return false; }
}
