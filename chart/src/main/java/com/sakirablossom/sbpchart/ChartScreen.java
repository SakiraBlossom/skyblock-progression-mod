package com.sakirablossom.sbpchart;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** The quest book: your next steps or the NPC quests on the left, the whole tree on the right. */
public final class ChartScreen extends Screen {
	private static final int COL = 112, LANE = 58, ROW = 23, TRUNK = 26;
	private static final String[] TIERS = {"Meadow", "Ocean", "Frost", "Amethyst", "Honey", "Ember", "Blossom Night", "Dragon", "Starlight"};
	/** A fitting item for every stage. */
	private static final Map<String, String> ICONS = new HashMap<>();
	static {
		for (String p : ("start grass_block,hub compass,f1 wheat,f2 emerald,f3 diamond_hoe,f4 leather_chestplate,f5 clock,f6 golden_carrot,m1 iron_pickaxe,m2 furnace,m3 amethyst_shard,m4 blue_ice,m5 diamond_pickaxe,"
			+ "s1 rotten_flesh,s2 spider_eye,s3 bone,s4 ender_pearl,s5 magma_block,s6 blaze_powder,s7 netherite_sword,d1 skeleton_skull,d2 wither_skeleton_skull,d3 nether_star,d4 dragon_head,d5 golden_helmet,"
			+ "w1 fishing_rod,w2 oak_sapling,w3 lead,w4 tropical_fish,r1 redstone,e1 firework_rocket,p1 gold_ingot,p2 egg,p3 book,z1 experience_bottle,z2 golden_apple,z3 beacon,"
			+ "a1 chest,a2 paper,a3 iron_sword,a4 bow,a5 pumpkin,a6 iron_ingot,a7 lava_bucket,a8 slime_ball,pt1 rabbit_foot,pt2 iron_nugget,pt3 stone_sword,pt4 diamond_sword,pt5 oak_log,pt6 cod,pt7 enchanted_book").split(",")) ICONS.put(p.split(" ")[0], p.split(" ")[1]);
	}

	private record Line(FormattedCharSequence text, int color, int indent) {}
	private record Hit(int x, int y, int w, int h, Runnable click) { boolean has(double mx, double my) { return mx >= x && my >= y && mx < x + w && my < y + h; } }

	private final Data data = ChartMod.data();
	private final Progress pro = ChartMod.progress();
	private final Map<String, ItemStack> items = new HashMap<>();
	private final List<Hit> hits = new ArrayList<>();
	private EditBox search;
	private int leftW, rightX, rightW, top, bottom;
	private boolean quests = false;
	private int listScroll = 0, sideScroll = 0, listMax = 0, sideMax = 0;
	private float zoom = 1, panX = 0, panY = 0;
	private boolean placed = false, dragging = false;
	private Data.Stage stage, peek;
	private int peekReady = 0;
	private Data.Step step;

	public ChartScreen() { super(Component.literal("Quest book")); }

	@Override
	protected void init() {
		top = 12; bottom = height - 6;
		leftW = Math.clamp(width * 34L / 100, 168, 216);
		rightX = 4 + leftW + 3; rightW = width - rightX - 4;
		String text = search == null ? "" : search.getValue();
		search = new EditBox(font, 18, top + 74, leftW - 30, 10, Component.literal("Search"));
		search.setBordered(false);
		search.setHint(Component.literal("Search all steps...").withColor(0xA79FB0));
		search.setValue(text);
		search.setResponder(s -> listScroll = 0);
		addRenderableWidget(search);
		int half = (leftW - 22 - 21) / 2;
		addRenderableWidget(new SkinButton(leftW - 27 + 3, top + 46, 20, Skin.Icon.TRAVEL, "Map", () -> minecraft.gui.setScreen(new MapScreen(this, ""))));
		addRenderableWidget(new SkinButton(15, top + 47, half - 1, 19, () -> (quests ? "" : "> ") + "Next", () -> { quests = false; listScroll = 0; }));
		addRenderableWidget(new SkinButton(15 + half + 1, top + 47, half - 1, 19, () -> (quests ? "> " : "") + "Quests", () -> { quests = true; listScroll = 0; }));
		if (!placed) { placed = true; zoom = width < 560 ? .7f : .8f; panX = 14; panY = 24; }
	}

	/** For the automatic screenshots. */
	public void show(String stepId, String stageId) { step = stepId == null ? null : data.byId.get(stepId); stage = stageId == null ? null : data.stages.stream().filter(s -> s.id.equals(stageId)).findFirst().orElse(null); sideScroll = 0; }

	private String query() { return search.getValue().toLowerCase(Locale.ROOT).trim(); }

	// ---------- drawing ----------

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float a) {
		g.fillGradient(0, 0, width, height, 0xB0100C16, 0xD0100C16);
		hits.clear();
		peek = null;
		tree(g, mx, my);
		left(g, mx, my);
		if (step != null || stage != null) side(g, mx, my);
		if (peek != null) peek(g, mx, my);
	}

	/** A quick look at a stage: what it is and what you can do there next. */
	private void peek(GuiGraphicsExtractor g, int mx, int my) {
		Skin k = Skin.now();
		List<Data.Step> next = new ArrayList<>();
		for (Data.Step s : peek.steps) if (next.size() < 5 && !pro.done.contains(s.id) && !s.optional && pro.open(s)) next.add(s);
		int w = 186, h = 40 + Math.max(1, next.size()) * 11 + (peekReady > 5 ? 11 : 0), x = Math.min(mx + 10, width - w - 5), y = Math.clamp(my + 10, 5, height - h - 5);
		g.nextStratum();
		g.fill(x + 3, y + 3, x + w - 3, y + h - 3, k.dark ? 0xFF1E1624 : 0xFFF2E0BD);
		k.soft(g, x, y, w, h);
		text(g, cut(peek.name, w - 20), x + 10, y + 8, k.accent);
		small(g, Math.round(pro.part(peek) * 100) + "% done, " + data.branch.get(peek.branch).name, x + 10, y + 19, k.soft);
		int yy = y + 30;
		if (next.isEmpty()) text(g, pro.part(peek) >= 1 ? "All done!" : "Still locked", x + 10, yy, k.text);
		for (Data.Step s : next) { text(g, cut("! " + s.title, w - 20), x + 10, yy, k.text); yy += 11; }
		if (peekReady > 5) text(g, "and " + (peekReady - 5) + " more", x + 10, yy, k.soft);
	}

	private void text(GuiGraphicsExtractor g, String s, int x, int y, int c) { g.text(font, s, x, y, c, Skin.now().dark); }
	private String cut(String s, int w) { return font.width(s) <= w ? s : font.plainSubstrByWidth(s, w - font.width("...")) + "..."; }
	private void ribbon(GuiGraphicsExtractor g, int x, int w, int y, String t) {
		Skin k = Skin.now();
		String s = cut(t, w - 50);
		int rw = Math.max(84, font.width(s) + 30), rx = x + (w - rw) / 2;
		k.plate(g, rx, y, rw);
		g.text(font, s, x + (w - font.width(s)) / 2, y + 4, k.ribbonText(), false);
	}
	private static void bar(GuiGraphicsExtractor g, int x, int y, int w, float p, int rgb) {
		g.fill(x, y, x + w, y + 5, 0xFF1C1622);
		int f = Math.round((w - 2) * p);
		if (f > 0) { g.fill(x + 1, y + 1, x + 1 + f, y + 4, 0xFF000000 | rgb); g.fill(x + 1, y + 1, x + 1 + f, y + 2, 0xFF000000 | Skin.mix(rgb, 0xFFFFFF, .4f)); }
	}

	private void left(GuiGraphicsExtractor g, int mx, int my) {
		Skin k = Skin.now();
		k.panel(g, 4, top, leftW, bottom - top);
		ribbon(g, 4, leftW, top - 6, "Quest book");
		// your rank, the way to the next one and what it unlocks
		int r = pro.rank(), x = 16, w = leftW - 24;
		String pct = pro.percent() + "%";
		text(g, data.rankName(r), x, top + 15, k.dark ? 0xFF000000 | data.rankColor(r) : 0xFF000000 | Skin.mix(data.rankColor(r), 0x301820, .45f));
		text(g, pct, x + w - font.width(pct), top + 15, k.text);
		double from = data.rankFrom(r), to = r < 9 ? data.rankFrom(r + 1) : 100;
		bar(g, x, top + 26, w, r >= 9 ? 1 : (float) Math.clamp((pro.percent() - from) / (to - from), 0, 1), data.rankColor(r));
		String goal = r < 9 ? pro.toNextRank() + " steps to " + data.rankName(r + 1) + ": " + TIERS[r] + " theme" : "You finished the whole chart!";
		text(g, cut(goal, w), x, top + 34, k.soft);
		// search box
		g.fill(14, top + 71, 4 + leftW - 11, top + 85, search.isFocused() ? k.accent : 0xFF000000 | Skin.mix(k.soft & 0xFFFFFF, 0, .45f));
		g.fill(15, top + 72, 4 + leftW - 12, top + 84, 0xFF1C1622);

		int y0 = top + 89, y1 = bottom - (pro.severalProfiles() ? 26 : 11);
		if (pro.severalProfiles()) {
			String p = "Profile: " + pro.profile();
			boolean hot = mx >= 14 && mx < 4 + leftW - 11 && my >= bottom - 25 && my < bottom - 9;
			k.button(g, 14, bottom - 25, leftW - 21, 16, hot);
			text(g, p, 4 + (leftW - font.width(p)) / 2, bottom - 21, k.text);
			hits.add(new Hit(14, bottom - 25, leftW - 21, 16, pro::nextProfile));
		}
		List<Object> rows = rows();
		listMax = Math.max(0, rows.stream().mapToInt(o -> o instanceof String ? 13 : ROW).sum() - (y1 - y0));
		listScroll = Math.clamp(listScroll, 0, listMax);
		g.enableScissor(8, y0, leftW, y1);
		int y = y0 - listScroll;
		boolean in = my >= y0 && my < y1;
		for (Object o : rows) {
			if (o instanceof String head) { if (y > y0 - 13 && y < y1) text(g, cut(head, w), x, y + 3, k.accent); y += 13; continue; }
			Data.Step s = (Data.Step) o;
			if (y > y0 - ROW && y < y1) {
				boolean hot = in && mx >= 14 && mx < 14 + leftW - 21 && my >= y && my < y + ROW - 2, ok = pro.done.contains(s.id), can = pro.open(s);
				k.button(g, 14, y, leftW - 21, ROW - 2, hot || s == step);
				int c = color(s);
				g.fill(17, y + 3, 20, y + ROW - 5, 0xFF000000 | c);
				if (ok) icon(g, Skin.Icon.CHECK, 14 + leftW - 21 - 15, y + 5, 11);
				else if (!can) icon(g, Skin.Icon.LOCK, 14 + leftW - 21 - 15, y + 5, 11);
				else if (s.id.equals(pro.tracked())) icon(g, Skin.Icon.TRAVEL, 14 + leftW - 21 - 15, y + 5, 11);
				int tw = leftW - 21 - 26;
				text(g, cut(s.title, tw), 24, y + 3, ok || !can ? k.soft : k.text);
				small(g, cut2(under(s), tw), 24, y + 13, k.soft);
				if (y + ROW > y0) hits.add(new Hit(14, Math.max(y, y0), leftW - 21, Math.min(y + ROW - 2, y1) - Math.max(y, y0), () -> pick(s)));
			}
			y += ROW;
		}
		if (rows.isEmpty()) text(g, quests || !query().isEmpty() ? "Nothing found." : "Everything done!", x, y0 + 6, k.soft);
		g.disableScissor();
		scrollbar(g, 4 + leftW - 9, y0, y1, listScroll, listMax);
	}

	private void scrollbar(GuiGraphicsExtractor g, int x, int y0, int y1, int at, int max) {
		if (max <= 0) return;
		int h = y1 - y0, b = Math.max(12, h * h / (h + max));
		g.fill(x, y0, x + 2, y1, 0x40000000);
		g.fill(x, y0 + (h - b) * at / max, x + 2, y0 + (h - b) * at / max + b, Skin.now().accent);
	}

	private void small(GuiGraphicsExtractor g, String s, int x, int y, int c) {
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(.75f, .75f);
		g.text(font, s, 0, 0, c, false);
		g.pose().popMatrix();
	}
	private String cut2(String s, int w) { return cut(s, w * 4 / 3); }
	private void icon(GuiGraphicsExtractor g, Skin.Icon i, int x, int y, int size) {
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(size / 16f, size / 16f);
		Skin.icon(g, i, 0, 0);
		g.pose().popMatrix();
	}

	private int color(Data.Step s) { return s.stage == null ? 0xFF6B74 : data.branch.get(s.stage.branch).rgb(); }
	private String under(Data.Step s) { return s.stage != null ? data.branch.get(s.stage.branch).name + ": " + s.stage.title : s.npc + ", " + s.place; }

	/** Headings (text) and steps for the list on the left. */
	private List<Object> rows() {
		String q = query();
		List<Object> out = new ArrayList<>();
		if (!q.isEmpty()) {
			for (Data.Step s : data.byId.values()) if ((quests == (s.npc != null)) && (s.title.toLowerCase(Locale.ROOT).contains(q) || under(s).toLowerCase(Locale.ROOT).contains(q))) out.add(s);
			return out.size() > 80 ? out.subList(0, 80) : out;
		}
		if (!quests) {
			Data.Step t = data.byId.get(pro.tracked());
			if (t != null) { out.add("Tracked"); out.add(t); }
			if (!pro.next().isEmpty()) out.add("You can do these now");
			for (Data.Step s : pro.next()) if (s != t) out.add(s);
			return out;
		}
		Map<String, List<Data.Step>> by = new LinkedHashMap<>();
		for (Data.Step s : data.quests) by.computeIfAbsent(s.place, k -> new ArrayList<>()).add(s);
		by.forEach((p, l) -> { out.add(p + " (" + l.stream().filter(s -> pro.done.contains(s.id)).count() + "/" + l.size() + ")"); out.addAll(l); });
		return out;
	}

	// ---------- the tree ----------

	private float sx(float x) { return rightX + panX + x * zoom; }
	private float sy(float y) { return top + panY + y * zoom; }

	private void tree(GuiGraphicsExtractor g, int mx, int my) {
		Skin k = Skin.now();
		k.panel(g, rightX, top, rightW, bottom - top);
		int x0 = rightX + 7, y0 = top + 7, x1 = rightX + rightW - 7, y1 = bottom - 7;
		panX = Math.clamp(panX, Math.min(14, rightW - 20 - (8 * COL + TRUNK + 40) * zoom), 14);
		panY = Math.clamp(panY, Math.min(24, bottom - top - 14 - (data.lanes.size() * LANE + 8) * zoom), 24);
		g.enableScissor(x0, y0, x1, y1);
		g.pose().pushMatrix();
		g.pose().translate(rightX + panX, top + panY);
		g.pose().scale(zoom, zoom);
		boolean hub = pro.part(data.lanes.getFirst().getLast()) >= 1;
		int dim = 0xFF000000 | Skin.mix(k.soft & 0xFFFFFF, k.dark ? 0x201828 : 0xD9BD8E, .55f), lit = k.accent;
		// from "Hub" down to every branch
		int lastLane = data.lanes.size() - 1;
		int first = 11 + COL + 11;
		wire(g, first, 38, first, LANE - 14, hub ? lit : dim);
		wire(g, 0, LANE - 14, first, LANE - 14, hub ? lit : dim);
		wire(g, 0, LANE - 14, 0, lastLane * LANE + 23, hub ? lit : dim);
		for (int l = 0; l < data.lanes.size(); l++) {
			List<Data.Stage> lane = data.lanes.get(l);
			Data.Branch b = data.branch.get(lane.getFirst().branch);
			int y = l * LANE;
			if (l > 0) wire(g, 0, y + 23, 9, y + 23, hub ? lit : dim);
			g.text(font, b.name, 13, y - 1, k.dark ? 0xFF000000 | b.rgb() : 0xFF000000 | Skin.mix(b.rgb(), 0x301820, .55f), k.dark);
			for (Data.Stage s : lane) {
				int x = 11 + s.column * COL;
				float p = pro.part(s);
				if (s.column > 0) wire(g, x - 7, y + 23, x - 2, y + 23, pro.part(lane.get(s.column - 1)) >= 1 ? 0xFF000000 | b.rgb() : dim);
			}
			for (Data.Stage s : lane) {
				int x = 11 + s.column * COL;
				float p = pro.part(s);
				float hx = sx(x), hy = sy(y + 10);
				boolean in = mx >= x0 && my >= y0 && mx < x1 && my < y1 && !covered(mx), hot = in && mx >= hx - 2 && my >= hy && mx < hx + (COL - 6) * zoom && my < hy + 40 * zoom;
				k.bigSlot(g, x, y + 12, s == stage || step != null && step.stage == s || hot);
				g.item(item(s), x + 3, y + 15);
				if (p >= 1) icon(g, Skin.Icon.CHECK, x + 12, y + 23, 12);
				g.text(font, cut(s.title, COL - 34), x + 26, y + 14, k.text, k.dark);
				small(g, Math.round(p * s.steps.size()) + " of " + s.steps.size(), x + 26, y + 25, k.soft);
				bar(g, x + 26, y + 32, COL - 36, p, b.rgb());
				int ready = 0; for (Data.Step st : s.steps) if (!st.optional && !pro.done.contains(st.id) && pro.open(st)) ready++;
				if (ready > 0 && p < 1) { g.fill(x - 3, y + 8, x + 3, y + 18, 0xFF221428); g.fill(x - 2, y + 9, x + 2, y + 14, 0xFFFFD33D); g.fill(x - 2, y + 15, x + 2, y + 17, 0xFFFFD33D); g.fill(x - 2, y + 9, x, y + 14, 0xFFFFEE9A); }
				if (hot) { peek = s; peekReady = ready; }
				if (in) hits.add(new Hit((int) hx, (int) hy, (int) ((COL - 6) * zoom), (int) (40 * zoom), () -> { stage = s; step = null; sideScroll = 0; }));
			}
		}
		g.pose().popMatrix();
		g.disableScissor();
		if (step == null && stage == null) ribbon(g, rightX, rightW, top - 6, "The whole tree");
		String help = "Drag to move, scroll to zoom";
		if (step == null && stage == null) { int w = font.width(help) * 3 / 4 + 8; g.fill(rightX + rightW - w - 10, bottom - 20, rightX + rightW - 10, bottom - 10, 0xA0140F1A); small(g, help, rightX + rightW - w - 6, bottom - 18, 0xFFCFC6D8); }
	}

	private ItemStack item(Data.Stage s) { return items.computeIfAbsent(s.id, i -> new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(ICONS.getOrDefault(i, "paper"))))); }

	private static void wire(GuiGraphicsExtractor g, int x, int y, int x2, int y2, int c) {
		g.fill(x - 1, y - 1, Math.max(x, x2) + 2, Math.max(y, y2) + 2, 0x60000000);
		g.fill(x, y, Math.max(x, x2) + 1, Math.max(y, y2) + 1, c);
	}

	// ---------- details on the right ----------

	private int sideW() { return Math.clamp(rightW * 62L / 100, 190, 250); }
	private boolean covered(double mx) { return (step != null || stage != null) && mx >= width - 4 - sideW(); }

	private void side(GuiGraphicsExtractor g, int mx, int my) {
		Skin k = Skin.now();
		int w = sideW(), x = width - 4 - w, y0 = top + 14, inner = w - 28;
		g.nextStratum();
		g.fill(x - 3, top + 3, x, bottom - 3, 0x50000000);
		k.panel(g, x, top, w, bottom - top);
		ribbon(g, x, w, top - 6, step != null ? step.stage != null ? step.stage.title : step.npc : stage.title);
		hits.add(0, new Hit(x, top, w, bottom - top, () -> {}));
		boolean xHot = mx >= x + w - 24 && mx < x + w - 8 && my >= top + 8 && my < top + 24;
		icon(g, Skin.Icon.CLOSE, x + w - 22, top + (xHot ? 8 : 9), 12);
		hits.add(new Hit(x + w - 24, top + 7, 18, 17, () -> { if (step != null && step.stage != null && stage == step.stage) step = null; else { step = null; stage = null; } sideScroll = 0; }));
		if (step != null) stepSide(g, k, x + 14, y0, inner, mx, my); else stageSide(g, k, x + 14, y0, inner, mx, my);
	}

	private void stageSide(GuiGraphicsExtractor g, Skin k, int x, int y0, int w, int mx, int my) {
		Data.Branch b = data.branch.get(stage.branch);
		float p = pro.part(stage);
		text(g, cut(b.name, w - 14), x, y0, k.dark ? 0xFF000000 | b.rgb() : k.accent);
		bar(g, x, y0 + 11, w - 40, p, b.rgb());
		String n = Math.round(p * stage.steps.size()) + "/" + stage.steps.size();
		text(g, n, x + w - font.width(n), y0 + 10, k.text);
		int y = y0 + 21;
		if (!stage.about.isEmpty()) for (FormattedCharSequence l : font.split(Component.literal(stage.about), w * 4 / 3)) { g.pose().pushMatrix(); g.pose().translate(x, y); g.pose().scale(.75f, .75f); g.text(font, l, 0, 0, k.soft, false); g.pose().popMatrix(); y += 8; }
		y += 3;
		int start = y, end = bottom - 12;
		List<Object> rows = new ArrayList<>();
		String group = "";
		for (Data.Step s : stage.steps) { if (!s.group.equals(group) && !s.group.isEmpty()) rows.add(group = s.group); rows.add(s); }
		sideMax = Math.max(0, rows.stream().mapToInt(o -> o instanceof String ? 13 : 15).sum() - (end - start));
		sideScroll = Math.clamp(sideScroll, 0, sideMax);
		y -= sideScroll;
		g.enableScissor(x - 4, start, x + w + 6, end);
		for (Object o : rows) {
			if (o instanceof String head) { if (y > start - 13 && y < end) text(g, cut(head, w), x, y + 3, k.accent); y += 13; continue; }
			Data.Step s = (Data.Step) o;
			if (y > start - 15 && y < end) {
				boolean hot = mx >= x && mx < x + w && my >= Math.max(y, start) && my < Math.min(y + 14, end), ok = pro.done.contains(s.id), can = pro.open(s);
				if (hot) g.fill(x - 2, y, x + w, y + 14, 0x30FFFFFF);
				box(g, x, y + 2, ok);
				if (!ok && !can) icon(g, Skin.Icon.LOCK, x + 1, y + 3, 8);
				text(g, cut(s.title, w - 16), x + 14, y + 3, ok || !can ? k.soft : k.text);
				hits.add(new Hit(x, Math.max(y, start), w, Math.max(0, Math.min(y + 14, end) - Math.max(y, start)), () -> { step = s; sideScroll = 0; }));
			}
			y += 15;
		}
		g.disableScissor();
		scrollbar(g, x + w + 5, start, end, sideScroll, sideMax);
	}

	private static void box(GuiGraphicsExtractor g, int x, int y, boolean on) {
		g.fill(x, y, x + 10, y + 10, Skin.now().accent);
		g.fill(x + 1, y + 1, x + 9, y + 9, 0xFF1C1622);
		if (on) { g.pose().pushMatrix(); g.pose().translate(x, y - 1); g.pose().scale(.68f, .68f); Skin.icon(g, Skin.Icon.CHECK, 0, 0); g.pose().popMatrix(); }
	}

	/** "1. Do this. 2. Do that. You get: ..." becomes one line per point. */
	private List<Line> lines(String note, int w, Skin k) {
		List<Line> out = new ArrayList<>();
		for (String part : note.split("(?<=[.!?)]) (?=\\d+\\. )|(?<=[.!?)]) (?=You get:)")) {
			boolean get = part.startsWith("You get:"), point = part.matches("(?s)\\d+\\. .*");
			if (get && !out.isEmpty()) out.add(new Line(FormattedCharSequence.EMPTY, 0, 0));
			boolean first = true;
			for (FormattedCharSequence l : font.split(Component.literal(part), w - 10)) { out.add(new Line(l, get ? k.accent : k.text, first || !point ? 0 : 10)); first = false; }
		}
		return out;
	}

	private void stepSide(GuiGraphicsExtractor g, Skin k, int x, int y0, int w, int mx, int my) {
		boolean ok = pro.done.contains(step.id), can = pro.open(step), tracker = ok && pro.byTracker(step.id);
		int y = y0;
		for (FormattedCharSequence l : font.split(Component.literal(step.title), w - 14)) { g.text(font, l, x, y, k.accent, k.dark); y += 10; }
		String state = ok ? tracker ? "Done, found by the tracker" : "Done, ticked by you" : can ? "You can do this now" : "Locked: finish the steps below first";
		small(g, state, x, y + 1, k.soft);
		y += 12;
		int buttons = bottom - 34, start = y, end = buttons - (Guide.goal(step) != null && !ok ? 12 : 4);
		g.enableScissor(x - 4, start, x + w + 6, end);
		int yy = y - sideScroll, begin = yy;
		if (step.npc != null) { text(g, cut("Where: " + step.place, w), x, yy + 2, k.soft); yy += 13; for (FormattedCharSequence l : font.split(Component.literal(step.where), w)) { g.text(font, l, x, yy, k.text, k.dark); yy += 10; } yy += 4; }
		for (Line l : lines(step.note.isEmpty() ? "No extra tips for this one." : step.note, w, k)) { if (l.color() != 0) g.text(font, l.text(), x + l.indent(), yy + 2, l.color(), k.dark); yy += l.color() == 0 ? 5 : 11; }
		yy = links(g, k, "Needs first", step.needs, x, yy, w, start, end, mx, my);
		List<String> after = new ArrayList<>();
		for (Data.Step s : data.byId.values()) if (s.needs.contains(step.id)) after.add(s.id);
		yy = links(g, k, "Opens up", after, x, yy, w, start, end, mx, my);
		g.disableScissor();
		sideMax = Math.max(0, yy - begin - (end - start));
		sideScroll = Math.clamp(sideScroll, 0, sideMax);
		scrollbar(g, x + w + 5, start, end, sideScroll, sideMax);
		if (Guide.goal(step) != null && !ok) small(g, on(step) ? "Follow the petals when you are on this island." : "Track this to see a petal trail to it.", x, buttons - 9, k.soft);
		int half = w / 2 - 2;
		boolean on = step.id.equals(pro.tracked());
		if (!ok) button(g, k, x, buttons, half, on ? "Stop tracking" : "Track this", mx, my, () -> { pro.track(step.id); Sounds.track(); });
		if (tracker) return;
		button(g, k, ok ? x : x + half + 4, buttons, ok ? w : half, ok ? "Not done yet" : "I did this", mx, my, () -> { boolean was = pro.done.contains(step.id); int before = pro.rank(); pro.toggle(step.id); if (was) Sounds.undo(); else if (pro.rank() > before) Sounds.rankUp(); else Sounds.done(); });
	}

	private boolean on(Data.Step s) { return s.id.equals(pro.tracked()); }

	private int links(GuiGraphicsExtractor g, Skin k, String head, List<String> ids, int x, int y, int w, int start, int end, int mx, int my) {
		if (ids.isEmpty()) return y;
		text(g, head, x, y + 7, k.accent);
		y += 18;
		for (String id : ids) {
			Data.Step s = data.byId.get(id);
			if (s == null) continue;
			boolean vis = y + 14 > start && y < end;
			if (vis) {
				if (mx >= x && mx < x + w && my >= Math.max(y, start) && my < Math.min(y + 14, end)) g.fill(x - 2, y, x + w, y + 14, 0x30FFFFFF);
				box(g, x, y + 2, pro.done.contains(id));
				text(g, cut(s.title, w - 16), x + 14, y + 3, k.text);
				hits.add(new Hit(x, Math.max(y, start), w, Math.max(0, Math.min(y + 14, end) - Math.max(y, start)), () -> pick(s)));
			}
			y += 15;
		}
		return y;
	}

	private void button(GuiGraphicsExtractor g, Skin k, int x, int y, int w, String t, int mx, int my, Runnable click) {
		k.button(g, x, y, w, 20, mx >= x && my >= y && mx < x + w && my < y + 20);
		text(g, t, x + (w - font.width(t)) / 2, y + 6, k.text);
		hits.add(new Hit(x, y, w, 20, click));
	}

	/** Shows a step and moves the tree so that its stage can be seen left of the details. */
	private void pick(Data.Step s) {
		Sounds.page();
		step = s; stage = s.stage; sideScroll = 0;
		if (s.stage == null) return;
		int room = rightW - sideW();
		panX = Math.max(20, room / 2f - 40) - (11 + s.stage.column * COL) * zoom;
		panY = (bottom - top) / 2f - (s.stage.lane * LANE + 24) * zoom;
	}

	// ---------- mouse and keys ----------

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean doubled) {
		if (search.isFocused() && !search.isMouseOver(e.x(), e.y())) { search.setFocused(false); setFocused(null); }
		if (super.mouseClicked(e, doubled)) return true;
		for (Hit h : hits.reversed()) if (h.has(e.x(), e.y())) { net.minecraft.client.gui.components.AbstractWidget.playButtonClickSound(minecraft.getSoundManager()); h.click().run(); return true; }
		dragging = e.x() > rightX && !covered(e.x());
		return dragging;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent e) { dragging = false; return super.mouseReleased(e); }

	@Override
	public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
		if (!dragging) return super.mouseDragged(e, dx, dy);
		panX += (float) dx; panY += (float) dy;
		return true;
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double dx, double dy) {
		if (mx < rightX) { listScroll = Math.clamp(listScroll - (int) (dy * 24), 0, listMax); return true; }
		if (covered(mx)) { sideScroll = Math.clamp(sideScroll - (int) (dy * 24), 0, sideMax); return true; }
		float old = zoom;
		zoom = Math.clamp(zoom * (dy > 0 ? 1.15f : 1 / 1.15f), .4f, 2f);
		float tx = (float) mx - rightX, ty = (float) my - top;           // keep the point under the mouse in place
		panX = tx - (tx - panX) * zoom / old; panY = ty - (ty - panY) * zoom / old;
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent e) {
		if (search.isFocused() && e.key() != InputConstants.KEY_ESCAPE) { search.keyPressed(e); return true; }
		if (e.key() == InputConstants.KEY_J || minecraft.options.keyInventory.matches(e)) { onClose(); return true; }
		return super.keyPressed(e);
	}

	@Override public boolean isPauseScreen() { return false; }
}
