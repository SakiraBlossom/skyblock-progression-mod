package com.sakirablossom.sbpchart;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** The whole tree, in the same shape as on skyblockprogression.com: stages on branches around the middle, groups around the stages, steps around the groups.
 *  The places come from the website itself (tools/tree/export.py). Far away you see the stages, closer the groups, then every single step. */
final class Tree {
	enum Kind { STAGE, GROUP, STEP }
	static final class Spot {
		Kind kind; float x, y; String name = "", branch = ""; int rgb; Data.Stage stage; Spot in;
		/** A step has one, groups and stages have all of theirs. */
		List<Data.Step> steps = new ArrayList<>();
		/** How far you are, looked up again a few times per second. */
		private int state, ready; private float part;
		Data.Step step() { return steps.isEmpty() ? null : steps.getFirst(); }
	}
	private record Wire(Spot a, Spot b, int kind, float[] bend) {}                          // 0 = to a group or step, 1 = one after the other, 2 = stage to stage
	record Branch(String id, String name, int rgb, float x, float y) {}

	private static final Identifier COINS = Identifier.fromNamespaceAndPath("skyblock-progression-chart", "textures/tree/tree.png"), SKY = Identifier.fromNamespaceAndPath("skyblock-progression-chart", "textures/tree/sky.png");
	static final int QUEST = 0xFF6B74;
	final List<Spot> spots = new ArrayList<>();
	private final List<Wire> wires = new ArrayList<>();
	final List<Branch> branches = new ArrayList<>();
	private final Data data;
	private final Progress pro;

	/** The camera: middle of the picture in website units, GUI pixels per unit, and where it is gliding to. */
	private static final float FAR = .0085f;
	float cx = 0, cy = 0, zoom = .05f, toX = 0, toY = 0, toZoom = .05f;
	private long last;
	/** The window it is drawn in. */
	private int x0, y0, x1, y1;
	/** So much of the top is covered by buttons: the middle of the picture lies below them. */
	int cover = 0;
	/** Zoom with which the first stage of every branch can be seen. */
	float start(int w, int h) { return Math.clamp((Math.min(w, h - cover) / 2f - 24) / 4400, .018f, .045f); }
	Spot hot;

	Tree(Data data, Progress pro) {
		this.data = data; this.pro = pro;
		List<Spot> st = new ArrayList<>(), gr = new ArrayList<>(), sp = new ArrayList<>();
		try (var in = new InputStreamReader(Tree.class.getResourceAsStream("/tree.json"), StandardCharsets.UTF_8)) {
			JsonObject o = new Gson().fromJson(in, JsonObject.class);
			for (JsonElement e : o.getAsJsonArray("s")) {
				JsonArray a = e.getAsJsonArray(); Spot s = at(Kind.STAGE, a.get(1), a.get(2)); s.name = a.get(3).getAsString(); s.branch = a.get(4).getAsString();
				String id = a.get(0).getAsString();
				s.stage = data.stages.stream().filter(q -> q.id.equals(id)).findFirst().orElse(null);
				if (s.stage != null) s.steps.addAll(s.stage.steps);
				s.rgb = s.branch.equals("quests") ? QUEST : data.branch.get(s.branch).rgb();
				st.add(s);
			}
			for (JsonElement e : o.getAsJsonArray("g")) {
				JsonArray a = e.getAsJsonArray(); Spot s = at(Kind.GROUP, a.get(0), a.get(1)); s.name = a.get(2).getAsString(); under(s, st.get(a.get(3).getAsInt()));
				for (JsonElement i : a.get(4).getAsJsonArray()) if (data.byId.get(i.getAsString()) != null) s.steps.add(data.byId.get(i.getAsString()));
				if (s.in.stage == null) s.in.steps.addAll(s.steps);
				gr.add(s);
			}
			for (JsonElement e : o.getAsJsonArray("p")) {
				JsonArray a = e.getAsJsonArray(); Spot s = at(Kind.STEP, a.get(1), a.get(2)); s.name = a.get(3).getAsString();
				int g = a.get(5).getAsInt(); under(s, g < 0 ? st.get(a.get(4).getAsInt()) : gr.get(g));
				for (JsonElement i : a.get(0).getAsJsonArray()) if (data.byId.get(i.getAsString()) != null) s.steps.add(data.byId.get(i.getAsString()));
				if (!s.steps.isEmpty()) sp.add(s); else sp.add(null);
			}
			Function<String, Spot> find = n -> (n.charAt(0) == 's' ? st : n.charAt(0) == 'g' ? gr : sp).get(Integer.parseInt(n.substring(1)));
			for (JsonElement e : o.getAsJsonArray("l")) {
				JsonArray a = e.getAsJsonArray(); Spot f = find.apply(a.get(0).getAsString()), t = find.apply(a.get(1).getAsString());
				if (f == null || t == null) continue;
				String k = a.get(2).getAsString(); float[] bend = null;
				if (a.size() > 3) { JsonArray q = a.get(3).getAsJsonArray(); bend = new float[q.size()]; for (int i = 0; i < bend.length; i++) bend[i] = q.get(i).getAsFloat(); }
				wires.add(new Wire(f, t, k.equals("chain") ? 1 : k.equals("route") || k.equals("r1to2") ? 2 : 0, bend));
			}
		} catch (Exception e) { throw new IllegalStateException("tree.json is broken", e); }
		sp.removeIf(java.util.Objects::isNull);
		spots.addAll(sp); spots.addAll(gr); spots.addAll(st);
		for (Data.Branch b : data.branches) middle(st, b.id, b.name, b.rgb());
		middle(st, "quests", "NPC quests", QUEST);
	}
	private static Spot at(Kind k, JsonElement x, JsonElement y) { Spot s = new Spot(); s.kind = k; s.x = x.getAsFloat(); s.y = y.getAsFloat(); return s; }
	private static void under(Spot s, Spot in) { s.in = in; s.stage = in.stage; s.rgb = in.rgb; s.branch = in.branch; }
	private void middle(List<Spot> st, String id, String name, int rgb) {
		List<Spot> all = st.stream().filter(s -> s.branch.equals(id)).toList();
		if (all.isEmpty()) return;
		float ax = 0, ay = 0; for (Spot s : all) { ax += s.x; ay += s.y; }
		branches.add(new Branch(id, name, rgb, ax / all.size(), ay / all.size()));
	}

	// ---------- progress ----------

	private boolean done(Data.Step s) { return pro.done.contains(s.id); }
	private long looked;
	private void look(long now) {
		if (looked != 0 && now - looked < 120_000_000L) return;
		looked = now;
		for (Spot s : spots) {
			int n = 0, d = 0, ready = 0; boolean any = false;
			for (Data.Step q : s.steps) {
				boolean ok = done(q), can = !ok && pro.open(q), counts = !q.optional || s.kind == Kind.STEP;
				if (counts) { n++; if (ok) d++; if (can) ready++; }
				any |= can;
			}
			s.part = n == 0 ? s.steps.isEmpty() ? 0 : 1 : d / (float) n; s.ready = ready; s.state = s.part >= 1 ? 2 : any ? 1 : 0;
		}
	}
	float part(Spot s) { return s.part; }
	/** 2 = done, 1 = you can do something here now, 0 = still locked. */
	int state(Spot s) { return s.state; }
	int ready(Spot s) { return s.ready; }

	// ---------- camera ----------

	void go(float x, float y, float z) { toX = x; toY = y; toZoom = z; }
	void jump(float x, float y, float z) { cx = toX = x; cy = toY = y; zoom = toZoom = z; last = 0; }
	void drag(double dx, double dy) { cx -= (float) dx / zoom; cy -= (float) dy / zoom; toX = cx; toY = cy; toZoom = zoom; }
	/** Zooms with the point under the mouse staying in place. */
	void scroll(double mx, double my, double dy) {
		float z = Math.clamp(toZoom * (float) Math.pow(1.28, dy), FAR, .62f), px = (float) mx - (x0 + x1) / 2f, py = (float) my - (y0 + cover + y1) / 2f;
		toX += px / toZoom - px / z; toY += py / toZoom - py / z; toZoom = z;
	}
	/** Everything at once, and the view you start with: the first stage of every branch around the middle. */
	void all() { go(800, -330, Math.clamp(Math.min((x1 - x0 - 24) / 33600f, (y1 - y0 - cover - 26) / 29600f), FAR, .02f)); }
	void home() { go(0, 250, start(x1 - x0, y1 - y0)); }
	void branch(Branch b) {
		float ax = 1e9f, ay = 1e9f, bx = -1e9f, by = -1e9f;
		for (Spot s : spots) if (s.branch.equals(b.id)) { ax = Math.min(ax, s.x); ay = Math.min(ay, s.y); bx = Math.max(bx, s.x); by = Math.max(by, s.y); }
		go((ax + bx) / 2, (ay + by) / 2, Math.clamp(Math.min((x1 - x0 - 60) / (bx - ax + 1), (y1 - y0 - cover - 50) / (by - ay + 1)), FAR, .4f));
	}
	Spot find(Data.Stage s) { return spots.stream().filter(q -> q.kind == Kind.STAGE && q.stage == s).findFirst().orElse(null); }
	Spot find(Data.Step s) { return spots.stream().filter(q -> q.kind == Kind.STEP && q.step() == s).findFirst().orElse(null); }

	int[] testAt(Spot s) { return new int[]{Math.round(sx(s.x)), Math.round(sy(s.y))}; }
	private float sx(float x) { return (x0 + x1) / 2f + (x - cx) * zoom; }
	private float sy(float y) { return (y0 + cover + y1) / 2f + (y - cy) * zoom; }
	private static float ramp(float v, float a, float b) { return Math.clamp((v - a) / (b - a), 0, 1); }

	// ---------- drawing ----------

	void draw(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, Function<Data.Stage, ItemStack> item, Data.Stage picked, Data.Step chosen, Data.Step goal, int mx, int my) {
		this.x0 = x0; this.y0 = y0; this.x1 = x1; this.y1 = y1;
		long now = System.nanoTime();
		float k = last == 0 ? 1 : 1 - (float) Math.exp(-(now - last) / 1e9 * 11);
		last = now;
		float z = zoom; zoom += (toZoom - zoom) * k;
		if (Math.abs(toZoom - zoom) < toZoom * .002f) zoom = toZoom;
		toX = Math.clamp(toX, -17500, 19000); toY = Math.clamp(toY, -16500, 16000);
		cx += (toX - cx) * k; cy += (toY - cy) * k;
		look(now);
		Font font = Minecraft.getInstance().font;
		Skin skin = Skin.now();
		int row = skin.ordinal() * 72;
		g.enableScissor(x0, y0, x1, y1);
		sky(g, skin);
		rings(g);
		float groups = ramp(zoom, .055f, .085f), steps = ramp(zoom, .105f, .15f), names = ramp(zoom, .2f, .26f);
		for (Wire w : wires) {
			boolean leaf = w.a.kind == Kind.STEP || w.b.kind == Kind.STEP;
			float a = w.kind == 2 ? 1 : leaf ? steps : groups;
			if (a <= .02f) continue;
			boolean lit = state(w.a) == 2 || w.kind == 0 && state(w.b) == 2;
			int c = lit ? w.b.rgb : mix(w.b.rgb, 0x5A5378, .62f);
			int argb = (int) (255 * a * (lit ? .95f : .55f)) << 24 | c;
			float t = w.kind == 2 ? 1.34f : .67f;
			if (w.bend == null) line(g, sx(w.a.x), sy(w.a.y), sx(w.b.x), sy(w.b.y), t, argb);
			else for (int i = 0; i + 3 < w.bend.length; i += 2) line(g, sx(w.bend[i]), sy(w.bend[i + 1]), sx(w.bend[i + 2]), sy(w.bend[i + 3]), t, argb);
			if (w.kind == 1 && names > 0) tip(g, w, argb);
		}
		orb(g, font, row, skin);
		hot = null;
		List<Spot> seen = new ArrayList<>();
		for (Spot s : spots) {
			float a = s.kind == Kind.STAGE ? 1 : s.kind == Kind.GROUP ? groups : steps;
			if (a <= .02f) continue;
			float px = sx(s.x), py = sy(s.y);
			if (px < x0 - 30 || px > x1 + 30 || py < y0 - 30 || py > y1 + 30) continue;
			seen.add(s);
			float r = radius(s);
			if (a > .6f && mx >= x0 && mx < x1 && my >= y0 + cover && my < y1 && Math.hypot(mx - px, my - py) < r + 2) hot = s;
		}
		float beat = .5f + .5f * (float) Math.sin(now / 1e9 * 2.6);
		for (Spot s : seen) coin(g, s, row, s.kind == Kind.STAGE ? 1 : s.kind == Kind.GROUP ? groups : steps, beat, item, s == hot || s.stage == picked && s.kind == Kind.STAGE && picked != null && chosen == null || s.kind == Kind.STEP && s.step() == chosen);
		if (goal != null) for (Spot s : seen) if (s.kind == Kind.STEP ? steps > .5f && s.step() == goal : s.kind == Kind.STAGE ? s.steps.contains(goal) : groups > .5f && s.steps.contains(goal)) corners(g, Math.round(sx(s.x)), Math.round(sy(s.y)), Math.round(radius(s)) + 2 + Math.round(beat));
		// names: the most important first, none on top of another
		List<int[]> full = new ArrayList<>();
		for (Spot s : seen) { int r = Math.round(radius(s)) - 1, px = Math.round(sx(s.x)), py = Math.round(sy(s.y)); full.add(new int[]{px - r, py - r, px + r, py + r}); }
		if (hot != null) name(g, font, skin, hot, 1, full, true);
		for (Spot s : seen) if (s != hot && s.kind == Kind.STEP && steps > .9f && s.step() != null && (s.step() == chosen || s.step() == goal)) name(g, font, skin, s, 1, full, true);
		float stages = ramp(zoom, .019f, .026f);
		for (Spot s : seen.reversed()) if (s.kind == Kind.STAGE && s != hot && stages > 0) name(g, font, skin, s, stages, full, false);
		if (zoom > .1f) for (Spot s : seen) if (s.kind == Kind.GROUP && s != hot) name(g, font, skin, s, ramp(zoom, .1f, .13f), full, false);
		if (names > 0) for (int want = 1; want >= 0; want--) for (Spot s : seen) if (s.kind == Kind.STEP && s != hot && s.step() != chosen && s.step() != goal && state(s) == 1 == (want == 1)) name(g, font, skin, s, names, full, false);
		if (stages < 1) for (Branch b : branches) branch(g, font, skin, b, 1 - stages, full);
		g.disableScissor();
	}

	/** The name of a branch: at the free place that is closest to its coins. */
	private void branch(GuiGraphicsExtractor g, Font font, Skin skin, Branch b, float a, List<int[]> full) {
		int w = Math.round(font.width(b.name) * Skin.fine()) + 6;
		float best = 1e9f, bx = 0, by = 0;
		for (Spot s : spots) if (s.kind == Kind.STAGE && s.branch.equals(b.id)) {
			float px = sx(s.x), py = sy(s.y), r = radius(s) + 2;
			for (float[] o : new float[][]{{0, r}, {0, -r - 10}, {r + w / 2f, -5}, {-r - w / 2f, -5}}) {
				float x = px + o[0], y = py + o[1], far = (float) Math.hypot(x - sx(b.x), y - sy(b.y)) + (o[0] == 0 ? 0 : 6);
				if (far >= best || x - w / 2f < x0 + 2 || x + w / 2f > x1 - 2 || y < y0 + cover || y > y1 - 12) continue;
				boolean free = true;
				for (int[] q : full) if (x - w / 2f < q[2] + 1 && x + w / 2f > q[0] - 1 && y < q[3] && y + 10 > q[1]) { free = false; break; }
				if (free) { best = far; bx = x; by = y; }
			}
		}
		if (best < 1e9f) plate(g, font, skin, b.name, bx, by, b.rgb, a, true, full, true);
	}

	float radius(Spot s) { return s.kind == Kind.STAGE ? zoom > .1f ? 18 : zoom < .0175f ? 9 : 11 : s.kind == Kind.GROUP ? zoom > .15f ? 11 : 6 : zoom > .17f ? 6 : 4; }

	/** The same night sky as behind the website's tree; it follows a little when you drag. */
	private void sky(GuiGraphicsExtractor g, Skin skin) {
		int w = x1 - x0, h = y1 - y0;
		float s = Math.max(w / 640f, h / 360f) * 1.12f;
		int W = Math.round(640 * s), H = Math.round(360 * s);
		int ox = Math.round((W - w) * Math.clamp(.5f + cx / 34000, 0, 1)), oy = Math.round((H - h) * Math.clamp(.5f + cy / 30000, 0, 1));
		g.blit(RenderPipelines.GUI_TEXTURED, SKY, x0 - ox, y0 - oy, 0, 0, W, H, 640, 360, 640, 360);
		g.fill(x0, y0, x1, y1, 0x24000000 | skin.accent & 0xFFFFFF);
		g.fillGradient(x0, y0 + h / 3, x1, y1, 0x001A1033, 0x981A1033);
	}

	/** Thin circles around the middle, like the rings on the website. */
	private void rings(GuiGraphicsExtractor g) {
		int c = 0x40A79FD0;
		for (int r : new int[]{375, 720, 1045, 1560, 4350, 6800, 9250, 11700, 14150}) {
			float q = r * zoom; if (q < 26 || r < 2000 && zoom < .055f || r > 2000 && zoom > .055f) continue;
			int n = Math.clamp((int) (q * 6.283f / 9), 24, 160);
			for (int i = 0; i < n; i++) {
				double a = Math.PI * 2 * i / n, b = a + Math.PI * 2 / n * .45;
				line(g, sx((float) (r * Math.cos(a))), sy((float) (r * Math.sin(a))), sx((float) (r * Math.cos(b))), sy((float) (r * Math.sin(b))), .67f, c);
			}
		}
	}

	private void line(GuiGraphicsExtractor g, float ax, float ay, float bx, float by, float thick, int argb) {
		if (Math.max(ax, bx) < x0 || Math.min(ax, bx) > x1 || Math.max(ay, by) < y0 || Math.min(ay, by) > y1) return;
		float dx = bx - ax, dy = by - ay, len = (float) Math.sqrt(dx * dx + dy * dy);
		if (len < .5f) return;
		g.pose().pushMatrix(); g.pose().translate(ax, ay); g.pose().rotate((float) Math.atan2(dy, dx)); g.pose().scale(len / 100, thick); g.pose().translate(0, -.5f);
		g.fill(0, 0, 100, 1, argb);
		g.pose().popMatrix();
	}
	/** Small arrow head: this step comes after that one. */
	private void tip(GuiGraphicsExtractor g, Wire w, int argb) {
		float ax = sx(w.a.x), ay = sy(w.a.y), bx = sx(w.b.x), by = sy(w.b.y), dx = bx - ax, dy = by - ay, l = (float) Math.sqrt(dx * dx + dy * dy);
		if (l < 24) return;
		dx /= l; dy /= l; float px = bx - dx * 8, py = by - dy * 8;
		line(g, px, py, px - dx * 4 - dy * 2.5f, py - dy * 4 + dx * 2.5f, .8f, argb); line(g, px, py, px - dx * 4 + dy * 2.5f, py - dy * 4 - dx * 2.5f, .8f, argb);
	}

	private void art(GuiGraphicsExtractor g, float cx, float cy, int size, int u, int v, int px, int argb) {
		g.pose().pushMatrix(); g.pose().translate(cx - size / 2f, cy - size / 2f);
		g.blit(RenderPipelines.GUI_TEXTURED, COINS, 0, 0, u, v, size, size, px, px, 512, 1024, argb);
		g.pose().popMatrix();
	}
	/** Only the lower part of a round plate: how far you are. */
	private void level(GuiGraphicsExtractor g, float cx, float cy, int size, int u, int px, float part, int argb) {
		int inner = size - 4, h = Math.round(inner * part); if (h <= 0) return;
		int top = size - 2 - h;
		g.pose().pushMatrix(); g.pose().translate(cx - size / 2f, cy - size / 2f);
		g.blit(RenderPipelines.GUI_TEXTURED, COINS, 0, top, u, top * px / size, size, h, px, h * px / size, 512, 1024, argb);
		g.pose().popMatrix();
	}

	private void coin(GuiGraphicsExtractor g, Spot s, int row, float a, float beat, Function<Data.Stage, ItemStack> item, boolean on) {
		float x = Math.round(sx(s.x)), y = Math.round(sy(s.y)), r = radius(s), part = part(s);
		int st = state(s), al = (int) (255 * a) << 24;
		int dark = 0x120D1C;
		boolean big = r == 18, mid = r == 11 || r == 9;
		int size = big ? 36 : mid ? 22 : 12, px = big ? 72 : mid ? 44 : 24, plate = big ? 288 : mid ? 360 : 404, ring = big ? 0 : mid ? 144 : 232;
		if (r == 4) size = 8; else if (r == 9) size = 18;
		if (on) art(g, x, y, size * 2, 288, big ? 80 : 208, big ? 120 : 48, al | 0xFFE9A8);
		else if (st == 1) art(g, x, y, size * 2, 288, big ? 80 : 208, big ? 120 : 48, (int) (255 * a * (.35f + .4f * beat)) << 24 | s.rgb);
		art(g, x, y, size, plate, 0, px, al | dark);
		if (s.kind != Kind.STEP) level(g, x, y, size, plate, px, part, al | mix(s.rgb, dark, .45f));
		else if (st == 2) art(g, x, y, size, plate, 0, px, al | mix(s.rgb, dark, .2f));
		art(g, x, y, size, ring + (st > 0 || on ? px : 0), row, px, al | 0xFFFFFF);
		int ix = Math.round(x), iy = Math.round(y);
		if (s.kind == Kind.STAGE) {
			g.pose().pushMatrix(); g.pose().translate(x, y); if (!big) g.pose().scale(r == 9 ? .68f : .82f, r == 9 ? .68f : .82f); g.pose().translate(-8, -8);
			if (s.stage != null) g.item(item.apply(s.stage), 0, 0); else ChartScreen.icon(g, Skin.Icon.QUESTS, 0, 0, 16);
			g.pose().popMatrix();
			if (st == 2) ChartScreen.icon(g, Skin.Icon.CHECK, ix + (big ? 5 : 2), iy + (big ? 5 : 2), big ? 11 : 9);
		} else if (s.kind == Kind.GROUP && mid) {
			Font f = Minecraft.getInstance().font; String t = st == 2 ? "" : Math.round(part * 100) + "%"; float q = Skin.fine() * (t.length() > 3 ? .8f : 1);
			if (st == 2) check(g, ix, iy, true);
			else { g.pose().pushMatrix(); g.pose().translate(x - f.width(t) * q / 2, y - 3.6f * q); g.pose().scale(q, q); g.text(f, t, 0, 0, al | 0xFFFFFF, true); g.pose().popMatrix(); }
		} else if (s.kind == Kind.STEP && r == 6) {
			if (st == 2) check(g, ix, iy, false);
			else if (st == 0) ChartScreen.icon(g, Skin.Icon.LOCK, ix - 4, iy - 4, 8);
			else { g.fill(ix - 1, iy - 2, ix + 1, iy + 2, al | s.rgb); g.fill(ix - 2, iy - 1, ix + 2, iy + 1, al | s.rgb); }
		}
		if (s.kind == Kind.STAGE && st == 1 && ready(s) > 0 && r > 9) {                       // an exclamation mark: something to do here
			int ex = ix + (big ? 12 : 7), ey = iy - (big ? 17 : 12);
			g.fill(ex - 1, ey - 1, ex + 4, ey + 9, 0xFF221428); g.fill(ex, ey, ex + 3, ey + 5, 0xFFFFD33D); g.fill(ex, ey + 6, ex + 3, ey + 8, 0xFFFFD33D); g.fill(ex, ey, ex + 1, ey + 5, 0xFFFFEE9A);
		}
	}

	/** Four golden corners: this way to the goal you track. */
	private static void corners(GuiGraphicsExtractor g, int x, int y, int r) {
		int n = Math.max(3, r / 3);
		for (int i = 0; i < 4; i++) {
			int dx = i % 2 * 2 - 1, dy = i / 2 * 2 - 1, cx = x + dx * r, cy = y + dy * r;
			for (int e = 1; e >= 0; e--) {
				int c = e == 1 ? 0xE0221428 : 0xFFFFD33D;
				g.fill(Math.min(cx, cx - dx * n) - e, cy - e, Math.max(cx, cx - dx * n) + 1 + e, cy + 1 + e, c);
				g.fill(cx - e, Math.min(cy, cy - dy * n) - e, cx + 1 + e, Math.max(cy, cy - dy * n) + 1 + e, c);
			}
			g.fill(Math.min(cx, cx - dx * n), cy, Math.max(cx, cx - dx * n) + 1, cy + 1, 0xFFFFD33D);
		}
	}
	/** White check mark with a dark edge. */
	private static void check(GuiGraphicsExtractor g, int x, int y, boolean big) {
		int[][] at = big ? new int[][]{{-4, 0}, {-3, 1}, {-2, 2}, {-1, 3}, {0, 2}, {1, 1}, {2, 0}, {3, -1}, {4, -2}} : new int[][]{{-3, 0}, {-2, 1}, {-1, 2}, {0, 1}, {1, 0}, {2, -1}};
		int up = big ? 2 : 1;
		for (int[] p : at) g.fill(x + p[0] - 1, y + p[1] - up - 1, x + p[0] + 2, y + p[1] + 2, 0xB0140A16);
		for (int[] p : at) g.fill(x + p[0], y + p[1] - up, x + p[0] + 1, y + p[1] + 1, 0xFFFFFFFF);
	}

	private void orb(GuiGraphicsExtractor g, Font font, int row, Skin skin) {
		float x = Math.round(sx(0)), y = Math.round(sy(0)), a = ramp(zoom, .08f, .1f);
		if (a <= 0) return;
		int size = zoom > .22f ? 72 : zoom > .15f ? 54 : 36, al = (int) (255 * a) << 24;
		if (x < x0 - size || x > x1 + size || y < y0 - size || y > y1 + size) return;
		int red = 0xFF4D57;
		art(g, x, y, size * 2, 288, 80, 120, (int) (120 * a) << 24 | red);
		art(g, x, y, size, 288, 0, 72, al | 0x150C16);
		float all = (float) pro.percent() / 100;
		level(g, x, y, size, 288, 72, all, al | 0x8A2A38);
		art(g, x, y, size, 72, row, 72, al | 0xFFFFFF);
		if (size < 50) return;
		String t = Math.round(all * 100) + "%", o = "Overall";
		float q = size > 60 ? 1.34f : 1;
		g.pose().pushMatrix(); g.pose().translate(x - font.width(t) * q / 2, y - 4 * q + 2); g.pose().scale(q, q); g.text(font, t, 0, 0, al | 0xFFFFFF, true); g.pose().popMatrix();
		float f = Skin.fine();
		g.pose().pushMatrix(); g.pose().translate(x - font.width(o) * f / 2, y - 6 * q - 7); g.pose().scale(f, f); g.text(font, o, 0, 0, al | 0xFF9A9F, true); g.pose().popMatrix();
	}

	private void name(GuiGraphicsExtractor g, Font font, Skin skin, Spot s, float a, List<int[]> full, boolean always) {
		String n = s.name;
		int max = always ? 400 : s.kind == Kind.STAGE ? 200 : s.kind == Kind.GROUP ? 150 : zoom > .42f ? 190 : 118;
		if (font.width(n) > max) n = font.plainSubstrByWidth(n, max - 6) + "...";
		plate(g, font, skin, n, sx(s.x), sy(s.y) + radius(s) + 2, s.rgb, a, s.kind != Kind.STEP || state(s) > 0, full, always);
	}
	private void plate(GuiGraphicsExtractor g, Font font, Skin skin, String n, float px, float y, int rgb, float a, boolean bright, List<int[]> full, boolean always) {
		float f = Skin.fine();
		int w = Math.round(font.width(n) * f) + 6, x = Math.round(px) - w / 2, h = 10, yy = Math.round(y);
		if (!always) for (int[] o : full) if (x < o[2] + 1 && x + w > o[0] - 1 && yy < o[3] && yy + h > o[1]) return;
		full.add(new int[]{x, yy, x + w, yy + h});
		int al = (int) (255 * a) << 24;
		int c = (int) (255 * a * (bright ? .8f : .4f)) << 24 | rgb;
		g.fill(x, yy, x + w, yy + h, (int) (232 * a) << 24 | 0x0D0C16);
		g.fill(x, yy, x + w, yy + 1, c); g.fill(x, yy + h - 1, x + w, yy + h, c); g.fill(x, yy + 1, x + 1, yy + h - 1, c); g.fill(x + w - 1, yy + 1, x + w, yy + h - 1, c);
		g.pose().pushMatrix(); g.pose().translate(x + 3, yy + 5 - 3.5f * f); g.pose().scale(f, f);
		g.text(font, n, 0, 0, al | (bright ? 0xF4F1FF : 0xA59FBB), false);
		g.pose().popMatrix();
	}

	private static int mix(int a, int b, float k) { int r = 0; for (int s = 0; s <= 16; s += 8) r |= Math.round((a >> s & 255) * (1 - k) + (b >> s & 255) * k) << s; return r; }
}
