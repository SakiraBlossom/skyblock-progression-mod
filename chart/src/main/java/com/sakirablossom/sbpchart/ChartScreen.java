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
	private int mid, right, rightX, rightW, top, bottom;
	/** Left edge and width of the text on the left page. */
	private static final int L = 19;
	private int lw;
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
		top = 25; bottom = height - 11;                                  // the pages, without the cover
		int all = width - 36;
		mid = 9 + (int) Math.round(all * .43);
		right = 9 + all;
		lw = mid - 14 - L;
		rightX = mid + 4; rightW = right - rightX;
		String text = search == null ? "" : search.getValue();
		search = new EditBox(font, L + 5, top + 45, lw - 12, 10, Component.literal("Search"));
		search.setBordered(false);
		search.setHint(Component.literal("Search all steps...").withColor(0xA79FB0));
		search.setValue(text);
		search.setResponder(s -> listScroll = 0);
		addRenderableWidget(search);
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
		Skin k = Skin.now();
		tabs(g, k, mx, my);
		k.openBook(g, 2, 20, width - 22, height - 24, mid);
		if (step != null || stage != null) side(g, mx, my); else tree(g, mx, my);
		left(g, mx, my);
		flags(g, k, mx, my);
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
	private void tabs(GuiGraphicsExtractor g, Skin k, int mx, int my) {
		boolean open = step != null || stage != null;
		int w = Math.min(82, (mid - 28) / 2);
		tab(g, k, 20, w, "Next steps", Skin.Icon.MENU, !quests, mx, my, () -> { quests = false; listScroll = 0; });
		tab(g, k, 22 + w, w, "NPC quests", Skin.Icon.QUESTS, quests, mx, my, () -> { quests = true; listScroll = 0; });
		int room = right - mid - 22, t = Math.min(88, room / 2);
		tab(g, k, mid + 12, t, "Whole tree", Skin.Icon.RECIPES, !open, mx, my, () -> { step = null; stage = null; sideScroll = 0; });
		if (open) tab(g, k, mid + 14 + t, Math.min(120, room - t), step == null ? stage.title : step.stage != null ? step.stage.title : step.npc, Skin.Icon.CHECK, true, mx, my, () -> { if (step != null) { step = null; sideScroll = 0; } });
	}
	private void tab(GuiGraphicsExtractor g, Skin k, int x, int w, String t, Skin.Icon i, boolean on, int mx, int my, Runnable click) {
		boolean hot = !on && mx >= x && mx < x + w && my >= 3 && my < 20;
		k.tab(g, x, hot ? 2 : 3, w, on);
		icon(g, i, x + 5, on ? 6 : hot ? 7 : 8, 11);
		String s = cut(t, w - 24);
		g.text(font, s, x + 18 + (w - 23 - font.width(s)) / 2, on ? 9 : hot ? 9 : 10, on ? 0xFFFFFFFF : 0xFFE6D2C4, true);
		hits.add(new Hit(x, 2, w, 18, () -> { Sounds.page(); click.run(); }));
	}

	/** Ribbon bookmarks on the right edge. */
	private void flags(GuiGraphicsExtractor g, Skin k, int mx, int my) {
		int y = top + 14;
		y = flag(g, k, y, 1, Skin.Icon.TRAVEL, "Map of the islands", mx, my, () -> minecraft.gui.setScreen(new MapScreen(this, "")));
		Data.Step t = data.byId.get(pro.tracked());
		if (t != null) y = flag(g, k, y, 2, Skin.Icon.MENU, "Your goal: " + t.title, mx, my, () -> pick(t));
		if (pro.severalProfiles()) y = flag(g, k, y, 3, Skin.Icon.CHARACTER, "Profile: " + pro.profile() + " (click to switch)", mx, my, pro::nextProfile);
		flag(g, k, bottom - 34, 0, Skin.Icon.CLOSE, "Close the book", mx, my, this::onClose);
	}
	private int flag(GuiGraphicsExtractor g, Skin k, int y, int color, Skin.Icon i, String name, int mx, int my, Runnable click) {
		int x = right - 1;
		boolean hot = mx >= x && my >= y && my < y + 17;
		k.flag(g, x + (hot ? 1 : 0), y, color);
		icon(g, i, x + (hot ? 7 : 6), y + 3, 11);
		hits.add(new Hit(x, y, 27, 17, () -> { Sounds.page(); click.run(); }));
		if (hot) { String s = cut(name, 200); int w = font.width(s) + 14; g.nextStratum(); g.fill(x - w - 1, y + 1, x - 5, y + 16, k.dark ? 0xFF1E1624 : 0xFFF2E0BD); k.soft(g, x - w - 4, y, w, 17); text(g, s, x - w + 3, y + 5, k.text); }
		return y + 24;
	}
	private void ink(GuiGraphicsExtractor g, String s, int x, int y, int c) { g.text(font, s, x, y, c, false); }

	private static void bar(GuiGraphicsExtractor g, int x, int y, int w, float p, int rgb) {
		g.fill(x, y, x + w, y + 5, 0xFF1C1622);
		int f = Math.round((w - 2) * p);
		if (f > 0) { g.fill(x + 1, y + 1, x + 1 + f, y + 4, 0xFF000000 | rgb); g.fill(x + 1, y + 1, x + 1 + f, y + 2, 0xFF000000 | Skin.mix(rgb, 0xFFFFFF, .4f)); }
	}

	private void left(GuiGraphicsExtractor g, int mx, int my) {
		Skin k = Skin.now();
		// your rank, the way to the next one and what it unlocks
		int r = pro.rank();
		String pct = pro.percent() + "%";
		k.banner(g, L - 3, top + 9, lw + 6);
		g.text(font, data.rankName(r), L + 5, top + 12, 0xFF000000 | Skin.mix(data.rankColor(r), 0xFFFFFF, .45f), true);
		g.text(font, pct, L + lw - 5 - font.width(pct), top + 12, 0xFFFFFFFF, true);
		double from = data.rankFrom(r), to = r < 9 ? data.rankFrom(r + 1) : 100;
		bar(g, L, top + 25, lw, r >= 9 ? 1 : (float) Math.clamp((pro.percent() - from) / (to - from), 0, 1), data.rankColor(r));
		String goal = r < 9 ? pro.toNextRank() + " steps to " + data.rankName(r + 1) + ": " + TIERS[r] + " theme" : "You finished the whole chart!";
		small(g, cut2(goal, lw), L, top + 33, Skin.INK_SOFT);
		// search box
		g.fill(L, top + 41, L + lw, top + 56, search.isFocused() ? k.inkAccent() : 0xFF8A6248);
		g.fill(L + 1, top + 42, L + lw - 1, top + 55, 0xFF2A1C22);

		int y0 = top + 60, y1 = bottom - 12, rw = lw - 5;
		List<Object> rows = rows();
		listMax = Math.max(0, rows.stream().mapToInt(o -> o instanceof String ? 14 : ROW).sum() - (y1 - y0));
		listScroll = Math.clamp(listScroll, 0, listMax);
		g.enableScissor(L - 2, y0, L + lw, y1);
		int y = y0 - listScroll;
		boolean in = my >= y0 && my < y1;
		for (Object o : rows) {
			if (o instanceof String head) { if (y > y0 - 14 && y < y1) { String t = cut(head, rw - 16); ink(g, t, L, y + 3, k.inkAccent()); int e = L + font.width(t) + 4; g.fill(e, y + 7, L + rw, y + 8, 0xFFCFAE7C); g.fill(L + rw - 3, y + 6, L + rw, y + 9, 0xFFB98D5E); } y += 14; continue; }
			Data.Step s = (Data.Step) o;
			if (y > y0 - ROW && y < y1) {
				boolean hot = in && mx >= L && mx < L + rw && my >= y && my < y + ROW - 2, ok = pro.done.contains(s.id), can = pro.open(s);
				k.strip(g, L, y, rw, ROW - 1, s == step ? 2 : hot ? 1 : 0);
				int c = color(s);
				g.fill(L + 4, y + 4, L + 8, y + ROW - 5, Skin.onPaper(c)); g.fill(L + 5, y + 5, L + 7, y + ROW - 6, 0xFF000000 | c); g.fill(L + 5, y + 5, L + 6, y + 9, 0xFF000000 | Skin.mix(c, 0xFFFFFF, .5f));
				if (ok) icon(g, Skin.Icon.CHECK, L + rw - 15, y + 5, 11);
				else if (!can) icon(g, Skin.Icon.LOCK, L + rw - 15, y + 5, 11);
				else if (s.id.equals(pro.tracked())) icon(g, Skin.Icon.MENU, L + rw - 15, y + 5, 11);
				int tw = rw - 28;
				ink(g, cut(s.title, tw), L + 11, y + 3, s == step ? 0xFFB03A2A : ok || !can ? Skin.INK_SOFT : Skin.INK);
				small(g, cut2(under(s), tw), L + 11, y + 13, Skin.INK_SOFT);
				if (y + ROW > y0) hits.add(new Hit(L, Math.max(y, y0), rw, Math.min(y + ROW - 2, y1) - Math.max(y, y0), () -> pick(s)));
			}
			y += ROW;
		}
		if (rows.isEmpty()) ink(g, quests || !query().isEmpty() ? "Nothing found." : "Everything done!", L, y0 + 6, Skin.INK_SOFT);
		g.disableScissor();
		scrollbar(g, L + lw - 2, y0, y1, listScroll, listMax);
	}

	private void scrollbar(GuiGraphicsExtractor g, int x, int y0, int y1, int at, int max) {
		if (max <= 0) return;
		int h = y1 - y0, b = Math.max(12, h * h / (h + max));
		g.fill(x, y0, x + 2, y1, 0x40000000);
		g.fill(x, y0 + (h - b) * at / max, x + 2, y0 + (h - b) * at / max + b, 0xFFB03A2A);
	}

	private void small(GuiGraphicsExtractor g, String s, int x, int y, int c) {
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(Skin.fine(), Skin.fine());
		g.text(font, s, 0, 0, c, false);
		g.pose().popMatrix();
	}
	private String cut2(String s, int w) { return cut(s, w * 4 / 3); }
	private void icon(GuiGraphicsExtractor g, Skin.Icon i, int x, int y, int size) {
		if (size < 14 && Skin.mini(g, i, x + (size - 9) / 2, y + (size - 9) / 2)) return;
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(size / 16f, size / 16f);
		Skin.icon(g, i, 0, 0);
		g.pose().popMatrix();
	}

	private int color(Data.Step s) { return s.stage == null ? 0xFF6B74 : data.branch.get(s.stage.branch).rgb(); }
	private String under(Data.Step s) { return s.stage != null ? data.branch.get(s.stage.branch).name + ": " + s.stage.title : s.npc + ", " + s.place; }

	/** For the tests: search for something with one of the tabs open; the headings and how many steps follow each. */
	public String testSearch(String text, boolean npc) {
		quests = npc; search.setValue(text);
		StringBuilder b = new StringBuilder();
		int n = 0;
		for (Object o : rows()) if (o instanceof String h) { if (!b.isEmpty()) b.append(' ').append(n).append(" | "); b.append(h); n = 0; } else n++;
		return b.append(' ').append(n).toString();
	}
	/** Headings (text) and steps for the list on the left. */
	private List<Object> rows() {
		String q = query();
		List<Object> out = new ArrayList<>();
		if (!q.isEmpty()) {
			// everything that fits, from both tabs: the open tab first. In each: names that fit, then place or person, then the words of the step itself; what is done comes last.
			for (boolean npc : new boolean[]{quests, !quests}) {
				List<Data.Step> hits = new ArrayList<>();
				Map<Data.Step, Integer> rank = new java.util.HashMap<>();
				for (Data.Step s : data.byId.values()) {
					if (npc != (s.npc != null)) continue;
					int r = s.title.toLowerCase(Locale.ROOT).contains(q) ? 0 : under(s).toLowerCase(Locale.ROOT).contains(q) ? 2 : q.length() > 2 && ((s.where == null ? "" : s.where + " ") + s.note).toLowerCase(Locale.ROOT).contains(q) ? 4 : -1;
					if (r >= 0) { hits.add(s); rank.put(s, r + (pro.done.contains(s.id) ? 1 : 0)); }
				}
				if (hits.isEmpty()) continue;
				hits.sort(java.util.Comparator.comparingInt(rank::get));
				out.add((npc ? "NPC quests (" : "Next steps (") + hits.size() + ")");
				out.addAll(hits.size() > 80 ? hits.subList(0, 80) : hits);
			}
			return out;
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
		int x0 = mid + 9, y0 = top + 6, x1 = right - 6, y1 = bottom - 11;
		panX = Math.clamp(panX, Math.min(14, rightW - 20 - (8 * COL + TRUNK + 40) * zoom), 14);
		panY = Math.clamp(panY, Math.min(24, bottom - top - 14 - (data.lanes.size() * LANE + 8) * zoom), 24);
		g.enableScissor(x0, y0, x1, y1);
		g.pose().pushMatrix();
		g.pose().translate(rightX + panX, top + panY);
		g.pose().scale(zoom, zoom);
		boolean hub = pro.part(data.lanes.getFirst().getLast()) >= 1;
		int dim = 0xFFB08A60, lit = k.inkAccent();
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
			g.text(font, b.name, 13, y - 1, Skin.onPaper(b.rgb()), false);
			for (Data.Stage s : lane) {
				int x = 11 + s.column * COL;
				float p = pro.part(s);
				if (s.column > 0) wire(g, x - 7, y + 23, x - 2, y + 23, pro.part(lane.get(s.column - 1)) >= 1 ? Skin.onPaper(b.rgb()) : dim);
			}
			for (Data.Stage s : lane) {
				int x = 11 + s.column * COL;
				float p = pro.part(s);
				float hx = sx(x), hy = sy(y + 10);
				boolean in = mx >= x0 && my >= y0 && mx < x1 && my < y1 && mx < right - 2, hot = in && mx >= hx - 2 && my >= hy && mx < hx + (COL - 6) * zoom && my < hy + 40 * zoom;
				k.bigSlot(g, x, y + 12, s == stage || step != null && step.stage == s || hot);
				g.item(item(s), x + 3, y + 15);
				if (p >= 1) icon(g, Skin.Icon.CHECK, x + 12, y + 23, 12);
				g.text(font, cut(s.title, COL - 34), x + 26, y + 14, Skin.INK, false);
				small(g, Math.round(p * s.steps.size()) + " of " + s.steps.size(), x + 26, y + 25, Skin.INK_SOFT);
				bar(g, x + 26, y + 32, COL - 36, p, b.rgb());
				int ready = 0; for (Data.Step st : s.steps) if (!st.optional && !pro.done.contains(st.id) && pro.open(st)) ready++;
				if (ready > 0 && p < 1) { g.fill(x - 3, y + 8, x + 3, y + 18, 0xFF221428); g.fill(x - 2, y + 9, x + 2, y + 14, 0xFFFFD33D); g.fill(x - 2, y + 15, x + 2, y + 17, 0xFFFFD33D); g.fill(x - 2, y + 9, x, y + 14, 0xFFFFEE9A); }
				if (hot) { peek = s; peekReady = ready; }
				if (in) hits.add(new Hit((int) hx, (int) hy, (int) ((COL - 6) * zoom), (int) (40 * zoom), () -> { stage = s; step = null; sideScroll = 0; }));
			}
		}
		g.pose().popMatrix();
		g.disableScissor();
		String help = "Drag to move, scroll to zoom";
		if (step == null && stage == null) { int w = Math.round(font.width(help) * Skin.fine()) + 8; g.fill(rightX + rightW - w - 10, bottom - 23, rightX + rightW - 10, bottom - 13, 0xA0140F1A); small(g, help, rightX + rightW - w - 6, bottom - 21, 0xFFF3E3C0); }
	}

	private ItemStack item(Data.Stage s) { return items.computeIfAbsent(s.id, i -> new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(ICONS.getOrDefault(i, "paper"))))); }

	private static void wire(GuiGraphicsExtractor g, int x, int y, int x2, int y2, int c) {
		g.fill(x - 1, y - 1, Math.max(x, x2) + 2, Math.max(y, y2) + 2, 0x38593A22);
		g.fill(x, y, Math.max(x, x2) + 1, Math.max(y, y2) + 1, c);
	}

	// ---------- details on the right ----------

	private boolean covered(double mx) { return (step != null || stage != null) && mx >= mid; }

	/** The details take the whole right page: the picture of the stage in a round setting, then the text. */
	private void side(GuiGraphicsExtractor g, int mx, int my) {
		Skin k = Skin.now();
		int x = mid + 17, w = right - 16 - x, c = mid + 4 + (right - mid - 6) / 2;
		Data.Stage s = step != null ? step.stage : stage;
		k.seal(g, c - 32, top + 8);
		g.item(s != null ? item(s) : items.computeIfAbsent("npc", i -> new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace("writable_book")))), c - 8, top + 12);
		int y0 = top + 36;
		if (step != null) stepSide(g, k, x, y0, w, mx, my); else stageSide(g, k, x, y0, w, mx, my);
	}

	private void stageSide(GuiGraphicsExtractor g, Skin k, int x, int y0, int w, int mx, int my) {
		Data.Branch b = data.branch.get(stage.branch);
		float p = pro.part(stage);
		String head0 = cut(stage.name, w); ink(g, head0, x + (w - font.width(head0)) / 2, y0, Skin.onPaper(b.rgb()));
		bar(g, x, y0 + 11, w - 40, p, b.rgb());
		String n = Math.round(p * stage.steps.size()) + "/" + stage.steps.size();
		ink(g, n, x + w - font.width(n), y0 + 10, Skin.INK);
		int y = y0 + 21;
		if (!stage.about.isEmpty()) for (FormattedCharSequence l : font.split(Component.literal(stage.about), w * 4 / 3)) { g.pose().pushMatrix(); g.pose().translate(x, y); g.pose().scale(Skin.fine(), Skin.fine()); g.text(font, l, 0, 0, Skin.INK_SOFT, false); g.pose().popMatrix(); y += 8; }
		y += 3;
		int start = y, end = bottom - 13;
		List<Object> rows = new ArrayList<>();
		String group = "";
		for (Data.Step s : stage.steps) { if (!s.group.equals(group) && !s.group.isEmpty()) rows.add(group = s.group); rows.add(s); }
		sideMax = Math.max(0, rows.stream().mapToInt(o -> o instanceof String ? 13 : 15).sum() - (end - start));
		sideScroll = Math.clamp(sideScroll, 0, sideMax);
		y -= sideScroll;
		g.enableScissor(x - 4, start, x + w + 6, end);
		for (Object o : rows) {
			if (o instanceof String head) { if (y > start - 13 && y < end) ink(g, cut(head, w), x, y + 3, k.inkAccent()); y += 13; continue; }
			Data.Step s = (Data.Step) o;
			if (y > start - 15 && y < end) {
				boolean hot = mx >= x && mx < x + w && my >= Math.max(y, start) && my < Math.min(y + 14, end), ok = pro.done.contains(s.id), can = pro.open(s);
				if (hot) g.fill(x - 2, y, x + w, y + 14, 0x38A97F55);
				box(g, x, y + 2, ok);
				if (!ok && !can) icon(g, Skin.Icon.LOCK, x + 1, y + 3, 8);
				ink(g, cut(s.title, w - 16), x + 14, y + 3, ok || !can ? Skin.INK_SOFT : Skin.INK);
				hits.add(new Hit(x, Math.max(y, start), w, Math.max(0, Math.min(y + 14, end) - Math.max(y, start)), () -> { step = s; sideScroll = 0; }));
			}
			y += 15;
		}
		g.disableScissor();
		scrollbar(g, x + w + 5, start, end, sideScroll, sideMax);
	}

	private static void box(GuiGraphicsExtractor g, int x, int y, boolean on) {
		g.fill(x, y, x + 10, y + 10, 0xFF8A6248);
		g.fill(x + 1, y + 1, x + 9, y + 9, 0xFF1C1622);
		if (on) Skin.mini(g, Skin.Icon.CHECK, x, y);
	}

	/** "1. Do this. 2. Do that. You get: ..." becomes one line per point. */
	private List<Line> lines(String note, int w, Skin k) {
		List<Line> out = new ArrayList<>();
		for (String part : note.split("(?<=[.!?)]) (?=\\d+\\. )|(?<=[.!?)]) (?=You get:)")) {
			boolean get = part.startsWith("You get:"), point = part.matches("(?s)\\d+\\. .*");
			if (get && !out.isEmpty()) out.add(new Line(FormattedCharSequence.EMPTY, 0, 0));
			boolean first = true;
			for (FormattedCharSequence l : font.split(Component.literal(part), w - 10)) { out.add(new Line(l, get ? k.inkAccent() : Skin.INK, first || !point ? 0 : 10)); first = false; }
		}
		return out;
	}

	private void stepSide(GuiGraphicsExtractor g, Skin k, int x, int y0, int w, int mx, int my) {
		boolean ok = pro.done.contains(step.id), can = pro.open(step), tracker = ok && pro.byTracker(step.id);
		int y = y0;
		for (FormattedCharSequence l : font.split(Component.literal(step.title), w)) { g.text(font, l, x + (w - font.width(l)) / 2, y, k.inkAccent(), false); y += 10; }
		String state = ok ? tracker ? "Done, found by the tracker" : "Done, ticked by you" : can ? "You can do this now" : "Locked: finish the steps below first";
		small(g, state, x + (w - Math.round(font.width(state) * Skin.fine())) / 2, y + 1, Skin.INK_SOFT);
		y += 12;
		int buttons = bottom - 34, start = y, end = buttons - (!Guide.spots(step).isEmpty() && !ok ? 12 : 4);
		g.enableScissor(x - 4, start, x + w + 6, end);
		int yy = y - sideScroll, begin = yy;
		if (step.npc != null) { ink(g, cut("Where: " + step.place, w), x, yy + 2, Skin.INK_SOFT); yy += 13; for (FormattedCharSequence l : font.split(Component.literal(step.where), w)) { g.text(font, l, x, yy, Skin.INK, false); yy += 10; } yy += 4; }
		for (Line l : lines(step.note.isEmpty() ? "No extra tips for this one." : step.note, w, k)) { if (l.color() != 0) g.text(font, l.text(), x + l.indent(), yy + 2, l.color(), false); yy += l.color() == 0 ? 5 : 11; }
		if (Souls.is(step)) yy = souls(g, k, x, yy, w, start, end, mx, my);
		yy = links(g, k, "Needs first", step.needs, x, yy, w, start, end, mx, my);
		List<String> after = new ArrayList<>();
		for (Data.Step s : data.byId.values()) if (s.needs.contains(step.id)) after.add(s.id);
		yy = links(g, k, "Opens up", after, x, yy, w, start, end, mx, my);
		g.disableScissor();
		sideMax = Math.max(0, yy - begin - (end - start));
		sideScroll = Math.clamp(sideScroll, 0, sideMax);
		scrollbar(g, x + w + 5, start, end, sideScroll, sideMax);
		if (!Guide.spots(step).isEmpty() && !ok) small(g, Souls.is(step) ? on(step) ? soulLine() : "Lead me: from soul to soul on a short way round." : !on(step) ? "Track this to see a trail to it." : Guide.here(step, Guide.area(minecraft)) != null ? "Follow the trail!" : "Go to: " + Guide.spots(step).getFirst().island() + ". The petals show you the way there.", x, buttons - 9, Skin.INK_SOFT);
		int half = w / 2 - 2;
		boolean on = step.id.equals(pro.tracked());
		if (Souls.is(step) && !ok && !tracker) {                                  // a soul quest: led from one to the next, and one can be passed over
			int third = (w - 8) / 3;
			button(g, k, x, buttons, on ? third : half, on ? "Stop" : "Lead me", mx, my, () -> { pro.track(step.id); Souls.forget(); Sounds.track(); });
			if (on) button(g, k, x + third + 4, buttons, third, "Skip this", mx, my, () -> { Souls.skip(); Guide.again(); Sounds.page(); });
			button(g, k, on ? x + 2 * third + 8 : x + half + 4, buttons, on ? third : half, on ? "All done" : "I did this", mx, my, () -> { pro.toggle(step.id); Sounds.done(); });
			return;
		}
		if (!ok) button(g, k, x, buttons, half, on ? "Stop tracking" : "Track this", mx, my, () -> { pro.track(step.id); Sounds.track(); });
		if (tracker) return;
		button(g, k, ok ? x : x + half + 4, buttons, ok ? w : half, ok ? "Not done yet" : "I did this", mx, my, () -> { boolean was = pro.done.contains(step.id); int before = pro.rank(); pro.toggle(step.id); if (was) Sounds.undo(); else if (pro.rank() > before) Sounds.rankUp(); else Sounds.done(); });
	}

	private boolean on(Data.Step s) { return s.id.equals(pro.tracked()); }

	private String soulLine() {
		String area = Guide.area(minecraft), to = Souls.where(step, area);
		return !to.isEmpty() ? "Go to: " + to + ". There the trail leads you on." : Souls.target() == null ? "All souls with a place are found. Bring them to Tia!" : "Follow the trail! " + Souls.words(step, minecraft).replaceFirst("^Souls [^:]*: ", "Next: ") + ".";
	}

	/** The checklist: every island of the quest, the souls you still need first and the nearest on top. A click on a row ticks it; the small arrow leads you there. */
	private int souls(GuiGraphicsExtractor g, Skin k, int x, int y, int w, int start, int end, int mx, int my) {
		String area = Guide.area(minecraft);
		double[] me = minecraft.player == null ? new double[3] : new double[]{minecraft.player.getX(), minecraft.player.getY(), minecraft.player.getZ()};
		for (Souls.Isle isle : Souls.of(step)) {
			boolean here = Souls.where(step, area).isEmpty() && isle.areas.stream().anyMatch(area::equalsIgnoreCase);
			String n = Souls.found(isle.all) + "/" + isle.all.size();
			ink(g, isle.name, x, y + 7, k.inkAccent()); ink(g, n, x + w - font.width(n), y + 7, k.inkAccent());
			y += 18;
			List<Souls.Soul> rows = new ArrayList<>(isle.all);
			rows.sort(java.util.Comparator.comparing(Souls::has).thenComparingDouble(s -> !here || s.at() == null ? 0 : Math.hypot(Math.hypot(s.at()[0] - me[0], s.at()[2] - me[2]), s.at()[1] - me[1])));
			for (Souls.Soul s : rows) {
				if (s.at() == null) {                                                 // told in words: as many lines as it needs
					List<FormattedCharSequence> text = font.split(Component.literal(s.name()), w - 16);
					int h = text.size() * 10 + 4;
					if (y + h > start && y < end) {
						row(g, x, y, w, h, start, end, mx, my, s);
						for (int i = 0; i < text.size(); i++) g.text(font, text.get(i), x + 14, y + 3 + i * 10, Souls.has(s) ? Skin.INK_SOFT : Skin.INK, false);
					}
					y += h;
					continue;
				}
				if (y + 14 > start && y < end) {
					String at = (int) s.at()[0] + ", " + (int) s.at()[1] + ", " + (int) s.at()[2];
					int wide = Math.round(font.width(at) * Skin.fine()), ax = x + w - 13;
					row(g, x, y, w, 14, start, end, mx, my, s);
					ink(g, cut(s.name(), w - 16 - wide - 20), x + 14, y + 3, Souls.has(s) ? Skin.INK_SOFT : Skin.INK);
					small(g, at, ax - 5 - wide, y + 4, Skin.INK_SOFT);
					if (!Souls.has(s)) {
						boolean aim = s == Souls.target() && on(step);
						ink(g, "\u00BB", ax + 3, y + 3, aim ? k.inkAccent() : Skin.INK_SOFT);
						int top0 = Math.max(y, start);
						hits.add(new Hit(ax - 2, top0, 15, Math.max(0, Math.min(y + 14, end) - top0), () -> { if (!on(step)) pro.track(step.id); Souls.pick(step, s, Guide.area(minecraft)); Guide.again(); Sounds.track(); }));
					}
				}
				y += 14;
			}
		}
		return y;
	}
	private void row(GuiGraphicsExtractor g, int x, int y, int w, int h, int start, int end, int mx, int my, Souls.Soul s) {
		int top0 = Math.max(y, start), low = Math.min(y + h, end);
		if (mx >= x && mx < x + w && my >= top0 && my < low) g.fill(x - 2, y, x + w, y + h, 0x38A97F55);
		box(g, x, y + 2, Souls.has(s));
		hits.add(new Hit(x, top0, w, Math.max(0, low - top0), () -> { boolean had = Souls.has(s); pro.toggleSoul(s.key()); if (had) Sounds.undo(); else Sounds.done(); Guide.again(); }));
		if (s.at() != null) testNames.put("soul " + s.key(), new int[]{x + 40, y + 7});
	}

	private int links(GuiGraphicsExtractor g, Skin k, String head, List<String> ids, int x, int y, int w, int start, int end, int mx, int my) {
		if (ids.isEmpty()) return y;
		ink(g, head, x, y + 7, k.inkAccent());
		y += 18;
		for (String id : ids) {
			Data.Step s = data.byId.get(id);
			if (s == null) continue;
			boolean vis = y + 14 > start && y < end;
			if (vis) {
				if (mx >= x && mx < x + w && my >= Math.max(y, start) && my < Math.min(y + 14, end)) g.fill(x - 2, y, x + w, y + 14, 0x38A97F55);
				box(g, x, y + 2, pro.done.contains(id));
				ink(g, cut(s.title, w - 16), x + 14, y + 3, Skin.INK);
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
		testNames.put(t, new int[]{x + w / 2, y + 10});
	}
	/** For the automatic tests: where a button is. */
	private final java.util.Map<String, int[]> testNames = new java.util.HashMap<>();
	public String testStep() { return step == null ? "" : step.id; }
	public int[] testButton(String name) { return testNames.get(name); }

	/** Shows a step and moves the tree so that its stage can be seen left of the details. */
	private void pick(Data.Step s) {
		Sounds.page();
		step = s; stage = s.stage; sideScroll = 0;
		if (s.stage == null) return;
		int room = rightW;
		panX = Math.max(20, room / 2f - 40) - (11 + s.stage.column * COL) * zoom;
		panY = (bottom - top) / 2f - (s.stage.lane * LANE + 24) * zoom;
	}

	// ---------- mouse and keys ----------

	/** What you pressed on. It only counts when you let go without dragging. */
	private Hit pressed;
	private double moved;

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean doubled) {
		if (search.isFocused() && !search.isMouseOver(e.x(), e.y())) { search.setFocused(false); setFocused(null); }
		if (super.mouseClicked(e, doubled)) return true;
		boolean tree = e.x() > mid && e.x() < right && !covered(e.x());
		pressed = null; moved = 0;
		for (Hit h : hits.reversed()) if (h.has(e.x(), e.y())) { if (tree) { pressed = h; break; } net.minecraft.client.gui.components.AbstractWidget.playButtonClickSound(minecraft.getSoundManager()); h.click().run(); return true; }
		return dragging = tree;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent e) {
		Hit h = pressed;
		pressed = null; dragging = false;
		if (h != null && moved < 4 && h.has(e.x(), e.y())) { net.minecraft.client.gui.components.AbstractWidget.playButtonClickSound(minecraft.getSoundManager()); h.click().run(); return true; }
		return super.mouseReleased(e);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
		if (!dragging) return super.mouseDragged(e, dx, dy);
		moved += Math.abs(dx) + Math.abs(dy);
		if (pressed != null && moved < 4) return true;                   // a tiny wobble is still a click
		panX += (float) dx; panY += (float) dy;
		return true;
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double dx, double dy) {
		if (mx < mid) { listScroll = Math.clamp(listScroll - (int) (dy * 24), 0, listMax); return true; }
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
