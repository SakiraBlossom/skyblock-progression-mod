package com.sakirablossom.sbpqol;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3fc;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * "Come here": when someone writes a place in the chat the usual way ("x: 12, y: 80, z: -340"), a small pin shows where that is
 * for two minutes, with the name of who wrote it and how far it is. And a key of your own writes your place into the chat you
 * talk in, once per press. Nothing is sent unless you press that key.
 */
public final class Spots {
	private Spots() {}

	/** A place someone wrote: where, who, and until when it is shown. */
	record Spot(Vec3 at, String who, long until) {}

	private static final Pattern PLACE = Pattern.compile("x: (-?\\d{1,6}),? y: (-?\\d{1,4}),? z: (-?\\d{1,6})", Pattern.CASE_INSENSITIVE),
		WHO = Pattern.compile("(?:^|[ >\\]])(\\w{2,16}): ");
	private static final List<Spot> SPOTS = new ArrayList<>();
	static KeyMapping key;
	private static long lastSent;
	/** For the tests: the last place you sent, as it went out. */
	public static String testSent = "";

	static void register() {
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("skyblock-progression-qol", "spots"), (g, t) -> draw(g));
	}

	/** A line of chat came in (already shown or not): does it name a place? */
	public static void chat(String raw) {
		if (!QolMod.config().spots || !QolMod.onSkyblock()) return;
		String s = raw.replaceAll("\u00A7.", "");
		Matcher m = PLACE.matcher(s);
		if (!m.find()) return;
		Matcher w = WHO.matcher(s.substring(0, m.start()));
		String last = "";
		while (w.find()) last = w.group(1);                                 // the name right in front of the message
		String who = last;
		Vec3 at = new Vec3(Integer.parseInt(m.group(1)) + .5, Integer.parseInt(m.group(2)) + 1.2, Integer.parseInt(m.group(3)) + .5);
		SPOTS.removeIf(p -> p.who().equals(who) || p.at().distanceToSqr(at) < 4);
		if (SPOTS.size() >= 8) SPOTS.remove(0);
		SPOTS.add(new Spot(at, who, System.currentTimeMillis() + 120_000));
	}

	/** Once per game tick: old pins go, and the key writes your place. */
	static void tick(Minecraft mc) {
		long now = System.currentTimeMillis();
		SPOTS.removeIf(p -> p.until() < now);
		boolean pressed = false;
		while (key != null && key.consumeClick()) pressed = true;
		if (pressed) send(mc);
	}

	/** For the tests too: what a press of the key does. One message, and not more often than every three seconds. */
	public static void send(Minecraft mc) {
		long now = System.currentTimeMillis();
		if (!QolMod.config().spots || !QolMod.onHypixel() || mc.player == null || mc.gui.screen() != null || now - lastSent < 3000) return;
		lastSent = now;
		String text = "x: " + mc.player.getBlockX() + ", y: " + mc.player.getBlockY() + ", z: " + mc.player.getBlockZ();
		testSent = text;
		mc.player.connection.sendChat(text);                              // goes to the chat you picked with the chat buttons
	}

	private static void draw(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		if (SPOTS.isEmpty() || mc.player == null || mc.level == null) return;
		var cam = mc.gameRenderer.mainCamera();
		Vec3 eye = cam.position();
		Vector3fc ahead = cam.forwardVector();
		int W = g.guiWidth(), H = g.guiHeight();
		for (Spot p : SPOTS) {
			Vec3 to = p.at().subtract(eye);
			if (to.x * ahead.x() + to.y * ahead.y() + to.z * ahead.z() < .1) continue;       // behind you
			Vec3 s = mc.gameRenderer.projectPointToScreen(p.at());
			int x = (int) ((s.x + 1) / 2 * W), y = (int) ((1 - s.y) / 2 * H);
			if (x < 6 || y < 14 || x > W - 6 || y > H - 6) continue;
			// a small pin: a light square on its corner with a dark edge, and the words over it
			for (int i = 0; i <= 4; i++) g.fill(x - i - 1, y - 9 + i, x + i + 2, y - 8 + i, 0xFF17121C);
			for (int i = 0; i <= 4; i++) g.fill(x - 4 + i - 1, y - 4 + i, x + 4 - i + 2, y - 3 + i, 0xFF17121C);
			for (int i = 0; i <= 3; i++) g.fill(x - i, y - 8 + i, x + i + 1, y - 7 + i, 0xFF6FD8F2);
			for (int i = 0; i <= 3; i++) g.fill(x - 3 + i, y - 4 + i, x + 3 - i + 1, y - 3 + i, 0xFF4FB4D0);
			String words = (p.who().isEmpty() ? "" : p.who() + " ") + Math.round(Math.sqrt(to.lengthSqr())) + "m";
			int wide = mc.font.width(words);
			g.fill(x - wide / 2 - 2, y - 21, x + wide / 2 + 2, y - 11, 0x90101016);
			g.text(mc.font, words, x - wide / 2, y - 20, 0xFFFFFFFF, false);
		}
	}

	/** For the tests: the pins as text. */
	public static String testSpots() {
		StringBuilder b = new StringBuilder();
		for (Spot p : SPOTS) b.append(p.who()).append('@').append((int) Math.floor(p.at().x)).append(',').append((int) Math.floor(p.at().y - 1.2 + .001)).append(',').append((int) Math.floor(p.at().z)).append(' ');
		return b.toString().trim();
	}
}
