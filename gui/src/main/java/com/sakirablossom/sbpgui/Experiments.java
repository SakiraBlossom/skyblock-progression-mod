package com.sakirablossom.sbpgui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Help for the three experiments of the Experimentation Table: Chronomatron, Ultrasequencer and Superpairs.
 * <p>
 * It is a notepad, nothing more. It writes down what the menu showed you a moment ago (the order of the notes,
 * where the numbers were, the cards you already turned) and shows that again while you play.
 * It never clicks, never stops a click of yours and never sends anything. It is off until you switch it on in the settings.
 */
public final class Experiments {
	enum Game { CHRONOMATRON, ULTRASEQUENCER, SUPERPAIRS }
	enum Phase { IDLE, WATCH, PLAY }
	/** What a turned-down card is, as far as we know. */
	private enum Card { NONE, KNOWN, PAIR, NOW }

	private static final Pattern TITLE = Pattern.compile("^(Chronomatron|Ultrasequencer|Superpairs) \\((\\w+)\\)$"), NUMBER = Pattern.compile("\\d{1,2}");
	/** The item in the middle of the bottom row says what is going on; the board is the four rows above it. */
	private static final int CLOCK = 49, FIRST = 9, LAST = 44, SIZE = 54;
	private static final String[] ENDINGS = {"_stained_glass_pane", "_stained_glass", "_terracotta"};
	private static final Map<String, Integer> COLORS = Map.ofEntries(
		Map.entry("white", 0xF9FFFE), Map.entry("orange", 0xF9801D), Map.entry("magenta", 0xC74EBD), Map.entry("light_blue", 0x3AB3DA),
		Map.entry("yellow", 0xFED83D), Map.entry("lime", 0x80C71F), Map.entry("pink", 0xF38BAA), Map.entry("gray", 0x474F52),
		Map.entry("light_gray", 0x9D9D97), Map.entry("cyan", 0x169C9C), Map.entry("purple", 0x8932B8), Map.entry("blue", 0x3C44AA),
		Map.entry("brown", 0x835432), Map.entry("green", 0x5E7C16), Map.entry("red", 0xB02E26), Map.entry("black", 0x1D1D21));
	private static final int GREEN = 0x6BE36A, GOLD = 0xFFD15C;

	private static Experiments now;

	private final Game game;
	private final ChestMenu menu;
	private Phase phase = Phase.IDLE;

	// Chronomatron: the notes of this round in their order, and how far you are
	private final List<String> seen = new ArrayList<>(), last = new ArrayList<>();
	private List<String> chain = List.of();
	private Set<String> lit = new HashSet<>();
	private int pos = 0;
	private boolean sure = true;

	// Ultrasequencer: where each number was, and the one you click next
	private int[] slotOf = new int[SIZE];
	private int count = 0, next = 1;

	// Superpairs: what was under each card you have seen
	private final ItemStack[] under = new ItemStack[SIZE];
	private final boolean[] card = new boolean[SIZE];
	private final Card[] hint = new Card[SIZE];
	private final int[] pair = new int[SIZE];
	private int known = 0, pairs = 0;

	private Experiments(Game game, ChestMenu menu) { this.game = game; this.menu = menu; }

	/** The helper for this menu, or null when it isn't an experiment or the help is switched off. */
	static Experiments of(String name, ChestMenu menu) {
		Matcher m = TITLE.matcher(name);
		if (!GuiMod.config().experiments || menu.getRowCount() != 6 || !m.matches()) return null;
		now = new Experiments(Game.valueOf(m.group(1).toUpperCase(Locale.ROOT)), menu);
		now.changed();
		return now;
	}

	static void close(Experiments e) { if (e != null && now == e) now = null; }

	/** Called when the server puts an item into a slot of the open menu. */
	public static void changed(AbstractContainerMenu menu) {
		Experiments e = now;
		if (e == null || e.menu != menu) return;
		try { e.changed(); } catch (RuntimeException x) { GuiMod.LOG.warn("The experiment help stopped", x); now = null; }
	}

	private ItemStack at(int i) { return menu.getSlot(i).getItem(); }

	private static String path(ItemStack st) { return BuiltInRegistries.ITEM.getKey(st.getItem()).getPath(); }

	/** "red" for red glass or red terracotta, null for everything else and for the black background glass. */
	private static String color(ItemStack st) {
		if (st.isEmpty() || Items.filler(st)) return null;
		String p = path(st);
		for (String e : ENDINGS) if (p.endsWith(e)) { String c = p.substring(0, p.length() - e.length()); return COLORS.containsKey(c) ? c : null; }
		return null;
	}

	private void changed() {
		String clock = Items.name(at(CLOCK));
		Phase p = game == Game.SUPERPAIRS ? Phase.PLAY : clock.startsWith("Remember") ? Phase.WATCH : clock.startsWith("Timer") ? Phase.PLAY : Phase.IDLE;
		if (p != phase) {
			if (p == Phase.WATCH) { seen.clear(); lit = glowing(); count = 0; next = 1; }
			if (p == Phase.PLAY && game == Game.CHRONOMATRON) {
				// every round plays all notes again and adds one, so a round that doesn't fit the one before was read wrong
				sure = last.isEmpty() || seen.size() == last.size() + 1 && seen.subList(0, last.size()).equals(last);
				chain = List.copyOf(seen);
				last.clear(); last.addAll(seen);
				pos = 0;
			}
			if (p == Phase.PLAY) next = 1;
			phase = p;
		}
		switch (game) {
			case CHRONOMATRON -> { if (phase == Phase.WATCH) { Set<String> g = glowing(); for (String c : g) if (!lit.contains(c)) seen.add(c); lit = g; } }
			case ULTRASEQUENCER -> { if (phase == Phase.WATCH) numbers(); }
			case SUPERPAIRS -> cards();
		}
	}

	/** The colors that light up right now. */
	private Set<String> glowing() {
		Set<String> out = new HashSet<>();
		for (int i = 0; i < SIZE; i++) {
			ItemStack st = at(i);
			if (i == CLOCK || st.isEmpty() || !st.hasFoil()) continue;
			String c = color(st);
			if (c != null) out.add(c);
		}
		return out;
	}

	/** Takes the numbers on the board when they are a full row 1, 2, 3 ... without gaps, and at least as many as before. */
	private void numbers() {
		int[] at = new int[SIZE];
		int n = 0, top = 0;
		for (int i = FIRST; i <= LAST; i++) {
			String name = Items.name(at(i));
			if (!NUMBER.matcher(name).matches()) continue;
			int v = Integer.parseInt(name);
			if (v < 1 || v >= SIZE || at[v] != 0) return;
			at[v] = i; n++; top = Math.max(top, v);
		}
		if (n > 0 && n == top && top >= count) { slotOf = at; count = top; }
	}

	/** A card that lies face down. */
	private static boolean down(ItemStack st) { return path(st).endsWith("stained_glass") || Items.name(st).startsWith("Click "); }

	private void cards() {
		for (int i = FIRST; i <= LAST; i++) {
			ItemStack st = at(i);
			if (st.isEmpty() || Items.filler(st)) continue;
			if (down(st)) card[i] = true;
			else if (under[i] == null || !ItemStack.matches(under[i], st)) under[i] = st.copy();
		}
		known = 0; pairs = 0;
		for (int i = FIRST; i <= LAST; i++) { hint[i] = Card.NONE; pair[i] = 0; }
		for (int i = FIRST; i <= LAST; i++) {
			if (!card[i] || under[i] == null || !down(at(i))) continue;
			known++;
			hint[i] = Card.KNOWN;
			for (int j = FIRST; j <= LAST; j++) {
				if (j == i || !card[j] || under[j] == null || !ItemStack.matches(under[i], under[j])) continue;
				if (!down(at(j))) { hint[i] = Card.NOW; break; }                 // its partner lies open right now
				hint[i] = Card.PAIR;
				if (pair[j] != 0) pair[i] = pair[j]; else if (pair[i] == 0) pair[i] = ++pairs;
			}
		}
	}

	/** You clicked a slot of the menu. Only counts along; the click itself is never touched. */
	void clicked(int slot) {
		if (phase != Phase.PLAY || slot < 0 || slot >= SIZE) return;
		if (game == Game.CHRONOMATRON && pos < chain.size() && chain.get(pos).equals(color(at(slot)))) pos++;
		if (game == Game.ULTRASEQUENCER && next <= count && slotOf[next] == slot) next++;
	}

	// ---------- what you see ----------

	/** A frame that breathes a little, but never gets hard to see. */
	private static int pulse(int rgb) { return (215 + (int) (40 * Math.sin(System.currentTimeMillis() / 160.0))) << 24 | rgb; }

	private static void frame(GuiGraphicsExtractor g, Slot s, int color) {
		g.outline(s.x - 2, s.y - 2, 20, 20, color);
		g.outline(s.x - 1, s.y - 1, 18, 18, color);
	}

	private static void label(GuiGraphicsExtractor g, Font font, String t, int x, int y, int color) {
		int tx = x + 8 - font.width(t) / 2, ty = y + 4;
		for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) if (dx != 0 || dy != 0) g.text(font, t, tx + dx, ty + dy, 0xFF141018, false);
		g.text(font, t, tx, ty, color, false);
	}

	/** Drawn over a slot of the menu, after its item. */
	void mark(GuiGraphicsExtractor g, Font font, Slot s) {
		int i = s.index;
		if (i < 0 || i >= SIZE || phase != Phase.PLAY) return;
		switch (game) {
			case CHRONOMATRON -> { if (pos < chain.size() && chain.get(pos).equals(color(s.getItem()))) frame(g, s, pulse(GREEN)); }
			case ULTRASEQUENCER -> {
				for (int v = next; v <= count; v++) {
					if (slotOf[v] != i) continue;
					if (v == next) { g.fill(s.x, s.y, s.x + 16, s.y + 16, 0x70141018); frame(g, s, pulse(GREEN)); }
					label(g, font, String.valueOf(v), s.x, s.y, v == next ? 0xFF9CF58F : 0xFFD8D0E0);
				}
			}
			case SUPERPAIRS -> {
				if (i < FIRST || i > LAST || hint[i] == null || hint[i] == Card.NONE) return;
				g.fill(s.x, s.y, s.x + 16, s.y + 16, 0xD0141018);
				g.item(under[i], s.x, s.y);
				g.itemDecorations(font, under[i], s.x, s.y);
				switch (hint[i]) {
					case NOW -> frame(g, s, pulse(GREEN));
					case PAIR -> {
						frame(g, s, 0xFF000000 | GOLD);
						String t = String.valueOf(pair[i]);
						g.fill(s.x - 2, s.y - 2, s.x + font.width(t) + 1, s.y + 7, 0xFF000000 | GOLD);
						g.text(font, t, s.x, s.y - 1, 0xFF2A1C08, false);
					}
					default -> g.outline(s.x - 1, s.y - 1, 18, 18, 0xFF8C8494);
				}
			}
		}
	}

	private static String title(String color) {
		String s = color.replace('_', ' ');
		return s.substring(0, 1).toUpperCase(Locale.ROOT) + s.substring(1);
	}

	/** A small note next to the menu: where you are in this round. */
	void panel(GuiGraphicsExtractor g, Font font, int x, int y, int w) {
		Skin k = Skin.now();
		List<String> lines = new ArrayList<>();
		List<Integer> colors = new ArrayList<>();
		int per = Math.max(1, (w - 12) / 9), dots = 0;
		switch (game) {
			case CHRONOMATRON -> {
				if (phase == Phase.WATCH) { lines.add("Watching: " + seen.size() + (seen.size() == 1 ? " note" : " notes")); colors.add(k.text); }
				else if (phase == Phase.PLAY && chain.isEmpty()) { lines.add("Didn't see the notes"); colors.add(0xFFFFE96B); }
				else if (phase == Phase.PLAY) {
					boolean done = pos >= chain.size();
					lines.add(done ? "Round done" : "Next: " + title(chain.get(pos)));
					colors.add(done ? k.text : 0xFF000000 | GREEN);
					if (!done) { lines.add("Note " + (pos + 1) + " of " + chain.size()); colors.add(k.text); }
					if (!sure) { lines.add("Not sure this round"); colors.add(0xFFFFE96B); }
					dots = chain.size();
				}
			}
			case ULTRASEQUENCER -> {
				if (phase == Phase.WATCH) { lines.add("Watching: " + count + (count == 1 ? " number" : " numbers")); colors.add(k.text); }
				else if (phase == Phase.PLAY && count == 0) { lines.add("Didn't see the numbers"); colors.add(0xFFFFE96B); }
				else if (phase == Phase.PLAY) { boolean done = next > count; lines.add(done ? "Round done" : "Click " + next + " of " + count); colors.add(done ? k.text : 0xFF000000 | GREEN); }
			}
			case SUPERPAIRS -> {
				lines.add("Cards you know: " + known); colors.add(k.text);
				if (pairs > 0) { lines.add("Pairs ready: " + pairs); colors.add(0xFF000000 | GOLD); }
			}
		}
		if (lines.isEmpty()) return;
		int rows = (dots + per - 1) / per, h = 19 + lines.size() * 10 + (rows > 0 ? rows * 9 + 3 : 0);
		k.soft(g, x, y, w, h);
		g.text(font, "Experiment notes", x + 6, y + 5, k.soft, k.dark);
		for (int i = 0; i < lines.size(); i++) g.text(font, lines.get(i), x + 6, y + 16 + i * 10, colors.get(i), k.dark);
		int top = y + 18 + lines.size() * 10;
		for (int i = 0; i < dots; i++) {
			int dx = x + 6 + i % per * 9, dy = top + i / per * 9, c = COLORS.getOrDefault(chain.get(i), 0x808080);
			if (i == pos) g.outline(dx - 1, dy - 1, 9, 9, 0xFFFFFFFF);
			g.fill(dx, dy, dx + 7, dy + 7, (i < pos ? 0x55000000 : 0xFF000000) | c);
		}
	}

	// ---------- for the tests ----------

	/** What the helper knows right now, as one line. */
	public static String testState() {
		Experiments e = now;
		if (e == null) return "off";
		StringBuilder b = new StringBuilder(e.game + "|" + e.phase + "|");
		switch (e.game) {
			case CHRONOMATRON -> b.append(String.join(",", e.phase == Phase.WATCH ? e.seen : e.chain)).append('|').append(e.pos).append('|').append(e.sure ? "sure" : "unsure");
			case ULTRASEQUENCER -> { for (int v = 1; v <= e.count; v++) b.append(v > 1 ? "," : "").append(e.slotOf[v]); b.append('|').append(e.next); }
			case SUPERPAIRS -> { for (int i = FIRST; i <= LAST; i++) if (e.hint[i] != null && e.hint[i] != Card.NONE) b.append(i).append(':').append(e.hint[i]).append(e.pair[i] > 0 ? String.valueOf(e.pair[i]) : "").append(' '); b.append('|').append(e.known).append('|').append(e.pairs); }
		}
		return b.toString();
	}
	/** As if you had clicked that slot (only the counting, no click is made). */
	public static void testClick(int slot) { if (now != null) now.clicked(slot); }
}
