package com.sakirablossom.sbpgui;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.protocol.common.ServerboundCustomClickActionPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * "Select an option: [Sure...]" in the middle of the screen instead of the chat (SakiraBlossom's wish). The answers are the ones from the message itself: a
 * click here does exactly what a click on them in the chat does, once. The mod never answers by itself. Closing it without an answer puts the line into the
 * chat, so nothing gets lost.
 */
public final class NpcTalk {
	private NpcTalk() {}

	record Answer(String text, int color, ClickEvent click) {}

	private static final Pattern ASK = Pattern.compile("(?i)^\\s*(?:select|click|choose|pick) an option\\b.*", Pattern.DOTALL), SAID = Pattern.compile("^\\s*\\[NPC] ([^:]{1,40}): (.+)$", Pattern.DOTALL);
	/** What the character said last, newest at the end. */
	private static String who = "";
	private static final List<String> said = new ArrayList<>();
	private static long saidAt = 0;
	/** An answer is wanted while another menu is open: it shows as soon as that one is closed. */
	private static Component waiting;
	private static long waitingAt = 0;
	/** For the tests: what the last answer did. */
	public static String testSent = "";

	private static String plain(String s) { return s.replaceAll("\u00A7.", ""); }

	static void register() {
		ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> overlay || !GuiMod.active() || !GuiMod.config().npcTalk || !take(message));
	}

	/** Our own way into the chat runs past the same listeners: this lets the line through. */
	private static boolean passing = false;
	private static void intoChat(Component message) {
		var me = Minecraft.getInstance().player;
		if (me == null) return;
		passing = true;
		try { me.sendSystemMessage(message); } finally { passing = false; }
	}

	/** True when the line is shown in the middle of the screen, so the chat doesn't need it. */
	private static boolean take(Component message) {
		if (passing) return false;
		String s = plain(message.getString());
		Matcher m = SAID.matcher(s);
		long now = System.currentTimeMillis();
		if (m.matches()) {
			String name = m.group(1).trim(), words = m.group(2).trim();
			if (!name.equals(who) || now - saidAt > 20_000) said.clear();
			who = name; saidAt = now; said.add(words);
			while (said.size() > 3) said.removeFirst();
			return false;
		}
		if (!ASK.matcher(s).matches() || answers(message).isEmpty()) return false;
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) return false;
		Screen open = mc.gui.screen();
		if (open == null || open instanceof TalkScreen) { mc.gui.setScreen(new TalkScreen(message)); return true; }
		if (open instanceof net.minecraft.client.gui.screens.ChatScreen) return false;   // you are at the chat already: click it there
		waiting = message; waitingAt = now;
		return true;
	}

	/** Shows what came while a menu was open. After half a minute it goes into the chat instead. */
	static void tick(Minecraft mc) {
		if (waiting == null) return;
		if (mc.player == null) { waiting = null; return; }
		if (mc.gui.screen() == null) { Component c = waiting; waiting = null; mc.gui.setScreen(new TalkScreen(c)); }
		else if (System.currentTimeMillis() - waitingAt > 30_000) { intoChat(waiting); waiting = null; }
	}

	/** The parts of the line that can be clicked. */
	static List<Answer> answers(Component message) {
		List<Answer> out = new ArrayList<>();
		message.visit((style, text) -> {
			ClickEvent c = style.getClickEvent();
			String t = plain(text).replaceAll("\\s+", " ");
			if (!(c instanceof ClickEvent.RunCommand || c instanceof ClickEvent.Custom) || t.isBlank()) return Optional.empty();
			Answer last = out.isEmpty() ? null : out.getLast();
			if (last != null && last.click.equals(c)) out.set(out.size() - 1, new Answer(last.text + t, last.color, c));
			else out.add(new Answer(t, color(style, text), c));
			return Optional.empty();
		}, Style.EMPTY);
		out.replaceAll(a -> { String t = a.text.trim(); return new Answer(t.startsWith("[") && t.endsWith("]") && t.length() > 2 ? t.substring(1, t.length() - 1).trim() : t, a.color, a.click); });
		return out;
	}
	private static int color(Style style, String text) {
		int i = text.indexOf('\u00A7');
		if (i >= 0 && i + 1 < text.length()) { var f = net.minecraft.ChatFormatting.getByCode(text.charAt(i + 1)); var c = f == null ? null : net.minecraft.network.chat.TextColor.fromLegacyFormat(f); if (c != null) return c.getValue(); }
		return style.getColor() != null ? style.getColor().getValue() : 0xFFFFFF;
	}

	/** One click of yours, one answer: the very same thing the chat would do. */
	private static void send(ClickEvent click) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) return;
		if (click instanceof ClickEvent.RunCommand(String command)) { testSent = command; mc.player.connection.sendCommand(command.startsWith("/") ? command.substring(1) : command); }
		else if (click instanceof ClickEvent.Custom(var id, var payload)) { testSent = id + " " + payload.map(Object::toString).orElse(""); mc.player.connection.send(new ServerboundCustomClickActionPacket(id, payload)); }
	}

	/** The character you are talking to, when it looks like a player: the one closest to the middle of your view. */
	private static ClientAvatarEntity talker(Minecraft mc) {
		if (mc.level == null || mc.player == null) return null;
		ClientAvatarEntity best = null; double most = .55;
		for (Entity e : mc.level.entitiesForRendering()) {
			if (!(e instanceof ClientAvatarEntity a) || e == mc.player || e.distanceTo(mc.player) > 7) continue;
			if (e instanceof Player && e.getUUID().version() == 4) continue;          // a real player who happens to stand there
			double d = e.getEyePosition().subtract(mc.player.getEyePosition()).normalize().dot(mc.player.getViewVector(1));
			if (d > most) { most = d; best = a; }
		}
		return best;
	}

	/** The window itself. Nothing behind it stops; it only gives you the mouse. */
	public static final class TalkScreen extends Screen {
		/** Clicks and keys count only after a moment: you may still be clicking on the character when it opens. */
		private static final int CALM = 300;
		private final Component message;
		private final List<Answer> answers;
		private final String name;
		private final List<String> words;
		private final ClientAvatarEntity face;
		private final long openedAt = System.currentTimeMillis();
		private final int[][] spots;
		private int pressed = -1;
		private boolean done = false;

		TalkScreen(Component message) {
			super(Component.literal("Select an option"));
			this.message = message; answers = answers(message);
			boolean fresh = System.currentTimeMillis() - saidAt < 20_000;
			name = fresh ? who : ""; words = fresh ? new ArrayList<>(said) : List.of(); said.clear();
			face = talker(Minecraft.getInstance());
			spots = new int[answers.size()][4];
		}

		private boolean calm() { return System.currentTimeMillis() - openedAt < CALM; }
		private int at(double x, double y) { for (int i = 0; i < spots.length; i++) { int[] s = spots[i]; if (x >= s[0] && y >= s[1] && x < s[0] + s[2] && y < s[1] + s[3]) return i; } return -1; }

		private void answer(int i) {
			if (done || i < 0 || i >= answers.size()) return;
			done = true;
			minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.2f));
			minecraft.gui.setScreen(null);
			send(answers.get(i).click);
		}

		@Override public boolean mouseClicked(MouseButtonEvent e, boolean doubled) { pressed = e.button() == InputConstants.MOUSE_BUTTON_LEFT && !calm() ? at(e.x(), e.y()) : -1; return true; }
		@Override public boolean mouseReleased(MouseButtonEvent e) { int i = at(e.x(), e.y()); if (e.button() == InputConstants.MOUSE_BUTTON_LEFT && i >= 0 && i == pressed) answer(i); pressed = -1; return true; }
		@Override
		public boolean keyPressed(KeyEvent e) {
			int n = e.key() - InputConstants.KEY_1;
			if (n >= 0 && n < answers.size()) { if (!calm()) answer(n); return true; }
			return super.keyPressed(e);
		}
		/** Closed without an answer (or replaced by another menu): the line goes into the chat, where it can still be clicked. */
		@Override public void removed() { if (!done) { done = true; intoChat(message); } }
		@Override public boolean isPauseScreen() { return false; }
		@Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float a) {}

		@Override
		public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float a) {
			super.extractRenderState(g, mx, my, a);
			window(g, mx, my);
		}

		private void spot(int i, int x, int y, int w, int h) { spots[i] = new int[]{x, y, w, h}; }
		private List<FormattedCharSequence> lines(int w, int most) {
			List<FormattedCharSequence> all = new ArrayList<>();
			for (int i = words.size() - 1; i >= 0; i--) {                       // the newest words matter most: the older ones only when there is room
				List<FormattedCharSequence> l = font.split(Component.literal(words.get(i)), w);
				if (!all.isEmpty() && all.size() + l.size() > most) break;
				all.addAll(0, l);
			}
			return all.size() > most ? all.subList(all.size() - most, all.size()) : all;
		}
		/** The little key in front of an answer has Hypixel's color for it, darker: green for yes, red for no. */
		private int cap(int i) { int c = answers.get(i).color; return c == 0xFFFFFF ? 0xFF3A2A34 : 0xFF000000 | Skin.mix(c, 0x20141C, .45f); }
		private void key(GuiGraphicsExtractor g, int i, int x, int y, int ink, int back) {
			g.fill(x + 1, y, x + 10, y + 11, back); g.fill(x, y + 1, x + 11, y + 10, back);
			String n = String.valueOf(i + 1); g.text(font, n, x + (12 - font.width(n)) / 2, y + 2, ink, false);
		}
		private void face(GuiGraphicsExtractor g, int x, int y, int size) { if (face != null) net.minecraft.client.gui.components.PlayerFaceExtractor.extractRenderState(g, face.getSkin(), x, y, size); }
		private void small(GuiGraphicsExtractor g, String s, int cx, int y, int c, boolean shadow) { float k = Skin.fine(); g.pose().pushMatrix(); g.pose().translate(cx - font.width(s) * k / 2, y); g.pose().scale(k, k); g.text(font, s, 0, 0, c, shadow); g.pose().popMatrix(); }
		private String cut(String s, int w) { return font.width(s) <= w ? s : font.plainSubstrByWidth(s, w - font.width("...")) + "..."; }
		private static final String HINT = "Click or press the number. Esc: into the chat";

		/** The character's name, face and last words, and your answers under them. */
		private void window(GuiGraphicsExtractor g, int mx, int my) {
			Skin k = Skin.now();
			int w = 250; for (Answer n : answers) w = Math.clamp(font.width(n.text) + 60, w, Math.min(360, width - 40));
			boolean head = face != null;
			List<FormattedCharSequence> l = lines(w - 32 - (head ? 32 : 0), Math.clamp((height - 130 - answers.size() * 21) / 10, 2, 8));
			int talk = Math.max(l.size() * 10, head && !l.isEmpty() ? 26 : 0), h = 20 + talk + (talk > 0 ? 12 : 0) + answers.size() * 21 + 16, x = (width - w) / 2, y = (height - h) / 2;
			k.panel(g, x, y, w, h);
			if (!name.isEmpty()) { int pw = Math.min(w - 40, font.width(name) + 32); k.plate(g, x + (w - pw) / 2, y - 6, pw); g.text(font, name, x + (w - font.width(name)) / 2, y - 2, k.ribbonText(), false); }
			int cy = y + 16;
			if (talk > 0) {
				if (head) { g.fill(x + 15, cy - 1, x + 41, cy + 25, 0xFF000000 | k.accent); face(g, x + 16, cy, 24); }
				for (int i = 0; i < l.size(); i++) g.text(font, l.get(i), x + 16 + (head ? 32 : 0), cy + i * 10, k.text, k.dark);
				k.divider(g, x + 16, cy + talk + 3, w - 32); cy += talk + 12;
			}
			for (int i = 0; i < answers.size(); i++) {
				spot(i, x + 16, cy + i * 21, w - 32, 19); boolean hot = !calm() && at(mx, my) == i;
				k.button(g, x + 16, cy + i * 21, w - 32, 19, hot); key(g, i, x + 21, cy + i * 21 + 4, 0xFFFFFFFF, cap(i));
				String t = cut(answers.get(i).text, w - 70); g.text(font, t, x + (w - font.width(t)) / 2 + 4, cy + i * 21 + 6, !hot ? k.text : k.dark ? 0xFFFFE96B : k.inkAccent(), k.dark);
			}
			small(g, HINT, width / 2, cy + answers.size() * 21 + 1, k.soft, k.dark);
		}

		/** For the tests: the middle of an answer. */
		public int[] testSpot(int i) { return new int[]{spots[i][0] + spots[i][2] / 2, spots[i][1] + spots[i][3] / 2}; }
		public String testAnswers() { return String.join(" | ", answers.stream().map(Answer::text).toList()); }
	}
}
