package com.sakirablossom.sbpgui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A skill, a collection or your SkyBlock level went up: a calm little show under the compass, in the metal of your theme. Three looks: a ribbon, only
 * the seal, or a small sign. When one thing jumps several levels, only the last one shows. Different things come one after the other. It only reads
 * the lines Hypixel writes into the chat, and it waits while a menu is open.
 */
public final class LevelUp {
	static final String[] NAMES = {"Off", "Ribbon", "Seal", "Small sign"};
	private static final float[] LONG = {0, 2.9f, 2.9f, 2.6f};
	private static final Identifier PARTS = Identifier.fromNamespaceAndPath("skyblock-progression-gui", "textures/gui/levelup.png"), LIGHT = Identifier.fromNamespaceAndPath("skyblock-progression-gui", "textures/gui/levelup_light.png");
	/** The item each skill has in Hypixel's own menu. */
	private static final Map<String, String> SKILLS = Map.ofEntries(Map.entry("farming", "golden_hoe"), Map.entry("mining", "stone_pickaxe"), Map.entry("combat", "stone_sword"), Map.entry("foraging", "jungle_sapling"),
		Map.entry("fishing", "fishing_rod"), Map.entry("enchanting", "enchanting_table"), Map.entry("alchemy", "brewing_stand"), Map.entry("taming", "spawner"), Map.entry("carpentry", "crafting_table"),
		Map.entry("runecrafting", "magma_cream"), Map.entry("social", "emerald"), Map.entry("hunting", "lead"));
	private static final Pattern NUMBER = Pattern.compile("[IVXLCDM]+|\\d+"), LAST = Pattern.compile("(\\d+)\\D*$");
	private static final int CREAM = 0xFFF6E6;
	private static final String RANK = "S+ reached";
	private static final Identifier SPLUS = Identifier.fromNamespaceAndPath("skyblock-progression-gui", "textures/gui/splus.png");

	/** One thing that went up. */
	private static final class Show {
		final String kind, name;
		int level;
		final long at = System.currentTimeMillis();
		float t, length;
		ItemStack item;
		Show(String kind, String name, int level) { this.kind = kind; this.name = name; this.level = level; }
		boolean same(Show o) { return kind.equals(o.kind) && name.equals(o.name); }
		/** Not a level: the dungeon run got to S+. */
		boolean rank() { return kind.equals(RANK); }
		String words() { return name + " " + level; }
	}
	private static final List<Show> WAITING = new ArrayList<>();
	private static Show now;
	private static long frame, over;
	private static int expect, shownCount;

	private LevelUp() {}

	// ---------- what Hypixel says ----------

	static int number(String s) {
		if (Character.isDigit(s.charAt(0))) { try { return Integer.parseInt(s); } catch (NumberFormatException e) { return 0; } }
		int all = 0, before = 0;
		for (int i = s.length() - 1; i >= 0; i--) {
			int v = switch (s.charAt(i)) { case 'I' -> 1; case 'V' -> 5; case 'X' -> 10; case 'L' -> 50; case 'C' -> 100; case 'D' -> 500; default -> 1000; };
			all += v < before ? -v : v; before = Math.max(before, v);
		}
		return all;
	}

	/** A message in the chat: only read, never changed. "SKILL LEVEL UP Farming XIV➜XV", "COLLECTION LEVEL UP Raw Cod V➜VI", and after "SKYBLOCK LEVEL UP" the line with your level. */
	public static void chat(String text) {
		for (String line : text.split("\n")) {
			String t = line.replaceAll("\u00A7.", "").trim();
			if (t.isEmpty()) continue;
			if (expect > 0) {
				expect--;
				Matcher m = LAST.matcher(t);
				if (t.contains("Level") && m.find()) { expect = 0; add("Level up", "SkyBlock Level", number(m.group(1))); continue; }
			}
			if (t.startsWith("SKYBLOCK LEVEL UP")) {
				Matcher m = LAST.matcher(t);
				if (m.find()) add("Level up", "SkyBlock Level", number(m.group(1))); else expect = 2;
				continue;
			}
			boolean skill = t.startsWith("SKILL LEVEL UP ");
			if (!skill && !t.startsWith("COLLECTION LEVEL UP ")) continue;
			String[] w = t.substring(skill ? 15 : 20).replace("\u279C", " ").replace("\u27A1", " ").replace("->", " ").trim().split("\\s+");
			StringBuilder name = new StringBuilder();
			for (int i = 0; i < w.length && !NUMBER.matcher(w[i]).matches(); i++) name.append(i == 0 ? "" : " ").append(w[i]);
			String last = w[w.length - 1];
			if (name.isEmpty() || !NUMBER.matcher(last).matches() || skill && !SKILLS.containsKey(name.toString().toLowerCase(Locale.ROOT))) continue;
			add(skill ? "Skill level up" : "Collection level up", name.toString(), number(last));
		}
	}

	/** The same thing again: only its last level stays. */
	private static void add(String kind, String name, int level) {
		if (GuiMod.config().levelUp == 0 || level <= 0) return;
		Recipes.ready();                                                       // the pictures of the collections come from the recipe book: have it read in time
		Show s = new Show(kind, name, level);
		for (Show o : WAITING) if (o.same(s)) { o.level = Math.max(o.level, level); return; }
		if (now != null && now.same(s) && now.t < now.length - .6f) { now.level = Math.max(now.level, level); now.t = Math.min(now.t, now.length - 1.4f); return; }
		WAITING.add(s);
	}

	/** The score of a dungeon run got to 300: the same show, with a golden S+. It goes before everything else that waits, and it also shows when the level-up show is off. */
	static void rank() {
		if (now != null && now.rank()) return;
		WAITING.removeIf(Show::rank); WAITING.addFirst(new Show(RANK, "Score", 300));
	}

	/** To see what it looks like: plays as soon as no menu is open. */
	static void example(boolean two) {
		WAITING.removeIf(s -> s.kind.equals("Example")); if (now != null && now.kind.equals("Example")) now = null;
		if (GuiMod.config().levelUp == 0) return;
		WAITING.add(new Show("Example", "Fishing", 27)); if (two) WAITING.add(new Show("Example", "SkyBlock Level", 96));
	}

	// ---------- the show ----------

	private static float part(float t, float a, float b) { return Math.clamp((t - a) / (b - a), 0f, 1f); }
	private static float out(float x) { return 1 - (1 - x) * (1 - x) * (1 - x); }
	private static float into(float x) { return x * x * x; }
	private static float back(float x) { float y = x - 1; return 1 + 2.1f * y * y * y + 1.1f * y * y; }
	private static int mix(int a, int b, float k) { int r = 0; for (int s = 0; s <= 16; s += 8) r |= Math.round((a >> s & 255) * (1 - k) + (b >> s & 255) * k) << s; return r; }
	private static int color(int rgb, float alpha) { return Math.round(Math.clamp(alpha, 0f, 1f) * 255) << 24 | rgb & 0xFFFFFF; }

	/** A part of the theme's strip in the picture. */
	private static void draw(GuiGraphicsExtractor g, int x, int y, int u, int v, int w, int h, float alpha, boolean flip) { draw(g, x, y, u, v, w, h, w, alpha, flip); }
	private static void draw(GuiGraphicsExtractor g, int x, int y, int u, int v, int w, int h, int from, float alpha, boolean flip) {
		if (alpha <= .02f || w <= 0) return;
		int n = Skin.now().ordinal(), uu = n % 2 * 248 + u, vv = n / 2 * 36 + v;
		g.blit(RenderPipelines.GUI_TEXTURED, PARTS, x, y, flip ? uu + from : uu, vv, w, h, flip ? -from : from, h, 512, 256, color(0xFFFFFF, alpha));
	}
	/** A soft light, its middle at this place. */
	private static void light(GuiGraphicsExtractor g, float cx, float cy, int u, int size, int rgb, float alpha, float scale, float turn) {
		if (alpha <= .01f) return;
		g.pose().pushMatrix(); g.pose().translate(cx, cy); if (turn != 0) g.pose().rotate(turn); g.pose().scale(scale, scale);
		g.blit(RenderPipelines.GUI_TEXTURED, LIGHT, -size / 2, -size / 2, u, 0, size, size, size, size, 512, 192, color(rgb, alpha));
		g.pose().popMatrix();
	}
	private static void words(GuiGraphicsExtractor g, String s, float x, float y, int rgb, float alpha, float scale, boolean middle, boolean shadow) {
		if (alpha <= .05f) return;
		Font f = Minecraft.getInstance().font;
		g.pose().pushMatrix(); g.pose().translate(middle ? Math.round(x - f.width(s) * scale / 2) : x, y); g.pose().scale(scale, scale);
		g.text(f, s, 0, 0, color(rgb, alpha), shadow);
		g.pose().popMatrix();
	}
	/** Its picture. An item can't fade, so it grows and shrinks. */
	private static void picture(GuiGraphicsExtractor g, Show s, float cx, float cy, float size) {
		if (size <= .05f) return;
		g.pose().pushMatrix(); g.pose().translate(cx, cy); g.pose().scale(size, size);
		if (s.rank()) g.blit(RenderPipelines.GUI_TEXTURED, SPLUS, -11, -9, 0, 0, 22, 17, 22, 17);
		else if (s.name.equals("SkyBlock Level")) Skin.icon(g, Skin.Icon.MENU, -8, -8);
		else {
			if (s.item == null || s.item.isEmpty()) s.item = item(s);
			if (s.item.isEmpty()) Skin.icon(g, Skin.Icon.COLLECTIONS, -8, -8); else g.item(s.item, -8, -8);
		}
		g.pose().popMatrix();
	}
	private static ItemStack item(Show s) {
		String id = s.kind.startsWith("Collection") ? null : SKILLS.get(s.name.toLowerCase(Locale.ROOT));
		if (id != null) return new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(id)));
		Recipes.Item i = Recipes.named(s.name);
		return i == null ? ItemStack.EMPTY : i.stack();
	}
	/** Petals, leaves, splinters or sparks that drift by. */
	private static void drift(GuiGraphicsExtractor g, float t, float x, float y, int many, float wide) {
		float up = Skin.now() == Skin.DRAGON || Skin.now() == Skin.EMBER ? -30 : 34;
		for (int i = 0; i < many; i++) {
			float u = (t - .35f - chance(i, 1) * .7f) / (1.5f + chance(i, 2) * .6f);
			if (u <= 0 || u >= 1) continue;
			int px = Math.round(x + (chance(i, 3) - .5f) * wide + (float) Math.sin(u * 5 + i) * 5), py = Math.round(y + u * up + chance(i, 4) * 10 - 8), k = i % 3;
			draw(g, px, py, k == 0 ? 79 : k == 1 ? 85 : 90, 17, k == 0 ? 6 : k == 1 ? 5 : 4, 6, (float) Math.sin(u * Math.PI) * .9f, false);
		}
	}
	private static float chance(int i, int k) { double s = Math.sin(i * 127.1 + k * 311.7) * 43758.5; return (float) (s - Math.floor(s)); }

	static void draw(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		long time = System.currentTimeMillis();
		float dt = Math.min(.1f, (time - frame) / 1000f);
		frame = time;
		if (mc.gui.screen() != null && !(mc.gui.screen() instanceof ChatScreen)) return;        // in a menu it would be hidden: wait until you are back
		int look = GuiMod.config().levelUp;
		if (look <= 0 || look >= NAMES.length) { look = 1; WAITING.removeIf(s -> !s.rank()); if (now != null && !now.rank()) now = null; }
		if (now == null) {
			WAITING.removeIf(s -> time - s.at > 300_000);
			// a moment of patience: what comes at the same time is known then, and a jump of several levels is one show
			if (WAITING.isEmpty() || time - over < 120 || time - WAITING.getFirst().at < 350) return;
			now = WAITING.removeFirst(); shownCount++;
			now.length = LONG[look] - (WAITING.size() >= 2 ? .8f : 0);                       // a long queue goes a little faster
		} else if (!testHold) now.t += dt;
		if (now.t >= now.length) { now = null; over = time; return; }
		int[] compass = Compass.box();
		int cx = g.guiWidth() / 2, y = compass == null ? 28 : compass[1] + 59;
		int glow = mix(Skin.now().accent, 0xFFFFFF, .35f);
		switch (look) { case 1 -> ribbon(g, now, cx, y, glow); case 2 -> seal(g, now, cx, y, glow); default -> sign(g, now, cx, y, glow); }
	}

	private static void ribbon(GuiGraphicsExtractor g, Show s, int cx, int y, int glow) {
		float t = s.t, T = s.length, end = into(part(t, T - .5f, T)), al = out(part(t, 0, .3f)) * (1 - end), pop = back(part(t, 0, .4f));
		y -= Math.round(3 * end);
		light(g, cx, y + 36, 316, 120, glow, .30f * al * (1 + .12f * (float) Math.sin(t * 2.4)), 1, 0);
		drift(g, t, cx - 2, y + 22, 8, 130);
		int full = Math.max(96, (Minecraft.getInstance().font.width(s.words()) + 34) / 2 * 2);
		float roll = out(part(t, .2f, .62f)) * (1 - into(part(t, T - .55f, T - .1f)));
		int w = Math.round(full * roll / 2) * 2, ry = y + 33, x0 = cx - w / 2, x1 = cx + w / 2;
		if (w > 8) {
			draw(g, x1 - 1, ry + 5, 52, 10, 26, 21, al, false); draw(g, x0 - 25, ry + 5, 52, 10, 26, 21, al, true);
			draw(g, x1 - 3, ry + 20, 79, 10, 9, 6, al, false); draw(g, x0 - 6, ry + 20, 79, 10, 9, 6, al, true);
			draw(g, x0, ry, 36, 10, w, 21, 8, al, false);
			draw(g, x1, ry, 45, 10, 6, 21, al, false); draw(g, x0 - 6, ry, 45, 10, 6, 21, al, true);
			g.enableScissor(x0 - 5, ry + 1, x1 + 5, ry + 20);
			float run = part(t, .95f, 1.6f);
			if (run > 0 && run < 1) g.blit(RenderPipelines.GUI_TEXTURED, LIGHT, Math.round(x0 - 45 + (w + 50) * run), ry, 440, 0, 40, 21, 40, 21, 512, 192, color(0xFFFFFF, al));
			words(g, s.words(), cx, ry + 7, CREAM, al * part(t, .4f, .7f), 1, true, true);
			g.disableScissor();
		}
		g.pose().pushMatrix(); g.pose().translate(cx, y + 18 + (1 - pop) * 5); g.pose().scale(.8f + .2f * pop, .8f + .2f * pop); draw(g, -18, -18, 0, 0, 36, 36, al, false); g.pose().popMatrix();
		picture(g, s, cx, y + 18 + (1 - pop) * 5, back(part(t, .1f, .42f)) * (1 - into(part(t, T - .5f, T - .12f))));
		words(g, s.kind, cx, ry + 29, CREAM, al * part(t, .6f, .95f) * (1 - part(t, T - .6f, T - .25f)), 1, true, true);
	}

	private static void seal(GuiGraphicsExtractor g, Show s, int cx, int y, int glow) {
		float t = s.t, T = s.length, end = part(t, T - .55f, T), al = out(part(t, 0, .35f)) * (1 - end);
		y += Math.round(5 * (1 - out(part(t, 0, .45f))));
		light(g, cx, y + 18, 0, 180, glow, .22f * al * part(t, .1f, .7f), 1, t * .12f);
		light(g, cx, y + 18, 316, 120, glow, .30f * al, 1, 0);
		float wave = part(t, .12f, .85f);
		if (wave > 0 && wave < 1) light(g, cx, y + 18, 184, 128, glow, .32f * (1 - wave) * al, .3f + .42f * out(wave), 0);
		drift(g, t, cx - 2, y + 14, 7, 120);
		int line = Math.round(46 * out(part(t, .2f, .75f)) * (1 - into(end)));
		draw(g, cx + 20, y + 14, 36, 0, line, 9, al, false);
		if (line > 0) { int n = Skin.now().ordinal(); g.blit(RenderPipelines.GUI_TEXTURED, PARTS, cx - 20 - line, y + 14, n % 2 * 248 + 36 + line, n / 2 * 36, line, 9, -line, 9, 512, 256, color(0xFFFFFF, al)); }
		draw(g, cx - 18, y, 0, 0, 36, 36, al, false);
		picture(g, s, cx, y + 18, back(part(t, .12f, .45f)) * (1 - into(part(t, T - .55f, T - .15f))));
		// a size that hits whole pixels of your screen, about one and a half times as big as usual
		float gui = (float) Minecraft.getInstance().getWindow().getGuiScale(), big = Math.max(1, Math.round(1.6f * gui) / gui), u = part(t, .35f, .75f);
		words(g, s.words(), cx, y + 42 + 3 * (1 - out(u)), CREAM, al * u, big, true, true);
		words(g, s.kind, cx, y + 44 + Math.round(9 * big), CREAM, al * part(t, .55f, .95f), 1, true, true);
	}

	private static void sign(GuiGraphicsExtractor g, Show s, int cx, int y, int glow) {
		float t = s.t, T = s.length, come = out(part(t, 0, .35f)), end = into(part(t, T - .4f, T)), al = come * (1 - end);
		Skin k = Skin.now();
		int w = Math.max(148, Minecraft.getInstance().font.width(s.words()) + 50), x = cx - w / 2;
		y -= Math.round(12 * (1 - come) + 10 * end);
		draw(g, x, y, 94, 0, 70, 36, al, false); draw(g, x + 70, y, 94 + 72, 0, w - 140, 36, 4, al, false); draw(g, x + w - 70, y, 94 + 78, 0, 70, 36, al, false);
		picture(g, s, x + 20, y + 18, Math.min(1, come * 1.05f) * (1 - part(t, T - .42f, T - .1f)));
		words(g, s.words(), x + 37, y + 8, k.text, al, 1, false, k.dark); words(g, s.kind, x + 37, y + 18, k.soft, al, 1, false, k.dark);
		int bar = w - 48, full = Math.round(bar * out(part(t, .35f, 1.15f)));
		g.fill(x + 37, y + 29, x + 37 + bar, y + 31, color(0, al * .45f));
		if (full > 0) g.fill(x + 37, y + 29, x + 37 + full, y + 31, color(k.accent, al));
		float shine = part(t, 1.1f, 1.6f);
		if (shine > 0 && shine < 1) light(g, x + 37 + bar, y + 30, 316, 120, glow, .6f * (float) Math.sin(shine * Math.PI) * al, .25f, 0);
	}

	// ---------- for the tests ----------

	public static String testState() { StringBuilder b = new StringBuilder(now == null ? "-" : now.kind + ": " + now.words() + (now.item == null || now.item.isEmpty() ? "" : " (" + BuiltInRegistries.ITEM.getKey(now.item.getItem()).getPath() + ")")); for (Show s : WAITING) b.append(" | ").append(s.words()); return b + " # " + shownCount; }
	public static void testClear() { WAITING.clear(); now = null; shownCount = 0; expect = 0; }
	/** The clock of the show stands still, so a slow machine sees the same as a fast one. Only testAt moves it. */
	public static boolean testHold = false;
	/** Goes to this second of the show. */
	public static void testAt(float t) { if (now != null) now.t = t; }
}
