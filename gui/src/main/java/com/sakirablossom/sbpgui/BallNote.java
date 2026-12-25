package com.sakirablossom.sbpgui;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * A recorder for the Bouncy Beach Ball of the Year of the Seal. Nobody has written down how that ball flies, and guessing it would give a wrong
 * path. So /sbpgui ball writes down for 30 seconds what moves near you, tick by tick, into one small text file in the game's logs folder
 * (skyblock-progression-ball-1.txt, -2, ...; every recording keeps its own file). From a real flight the helper that shows the ball's path can then be built on real numbers.
 * It only watches and writes: nothing is sent, clicked or moved. Other players are left out.
 */
public final class BallNote {
	private BallNote() {}

	private static final int TICKS = 600, FAR = 40, MOST = 6000;
	private static int left = 0, tick = 0, lines = 0;
	private static StringBuilder out;
	private static final Map<Integer, double[]> LAST = new HashMap<>();

	/** Starts a recording; the words go to the player's chat. */
	public static String start() {
		left = TICKS; tick = 0; lines = 0; LAST.clear();
		out = new StringBuilder("Skyblock Progression GUI: what moved near you for 30 seconds, for the beach ball helper.\n")
			.append("Lines: tick, YOU or the entity's number, x y z (and for you where you look: yaw pitch). An entity is described once, on the line starting with NEW.\n");
		return "Recording for 30 seconds: throw your beach ball now and keep it bouncing. The note goes to the logs folder.";
	}

	public static boolean running() { return left > 0; }

	static void tick(Minecraft mc) {
		if (left <= 0 || out == null) return;
		if (mc.level == null || mc.player == null) { left = 0; return; }
		tick++; left--;
		out.append(tick).append(" YOU ").append(r(mc.player.getX())).append(' ').append(r(mc.player.getY())).append(' ').append(r(mc.player.getZ()))
			.append(' ').append(Math.round(mc.player.getYRot())).append(' ').append(Math.round(mc.player.getXRot())).append('\n');
		for (Entity e : mc.level.entitiesForRendering()) {
			if (e == mc.player || e instanceof Player || lines >= MOST || e.distanceToSqr(mc.player) > FAR * FAR) continue;
			double[] was = LAST.get(e.getId());
			if (was == null) {
				out.append(tick).append(" NEW ").append(e.getId()).append(' ').append(BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath())
					.append(" size ").append(r(e.getBoundingBox().getXsize())).append('x').append(r(e.getBoundingBox().getYsize())).append(e.isInvisible() ? " unseen" : "")
					.append(" name \"").append(e.getName().getString().replaceAll("\u00A7.", "")).append('"').append(wears(e)).append('\n');
				lines++;
			} else if (Math.abs(was[0] - e.getX()) + Math.abs(was[1] - e.getY()) + Math.abs(was[2] - e.getZ()) < 1e-4) continue;
			LAST.put(e.getId(), new double[]{e.getX(), e.getY(), e.getZ()});
			out.append(tick).append(' ').append(e.getId()).append(' ').append(r(e.getX())).append(' ').append(r(e.getY())).append(' ').append(r(e.getZ())).append('\n');
			lines++;
		}
		if (left == 0) finish(mc);
	}

	/** What a living thing carries on its head and in its hand: the ball may well be a head on an unseen stand. */
	private static String wears(Entity e) {
		if (!(e instanceof LivingEntity l)) return "";
		StringBuilder b = new StringBuilder();
		for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.MAINHAND}) {
			ItemStack s = l.getItemBySlot(slot);
			if (s.isEmpty()) continue;
			b.append(slot == EquipmentSlot.HEAD ? " head " : " hand ").append(BuiltInRegistries.ITEM.getKey(s.getItem()).getPath()).append(" \"").append(s.getHoverName().getString().replaceAll("\u00A7.", "")).append('"');
			if (s.is(Items.PLAYER_HEAD)) {
				var profile = s.get(DataComponents.PROFILE);
				if (profile != null) for (var skin : profile.partialProfile().properties().get("textures")) { String v = skin.value(); b.append(" picture ").append(v.length() > 48 ? v.substring(v.length() - 48) : v); }
			}
		}
		return b.toString();
	}

	private static void finish(Minecraft mc) {
		String say;
		try {
			// every recording keeps its own file (ball-1, ball-2, ...), so the normal and the giant ball can be recorded one after the other
			java.nio.file.Path dir = net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir().resolve("logs");
			int n = 1;
			while (n < 99 && java.nio.file.Files.exists(dir.resolve("skyblock-progression-ball-" + n + ".txt"))) n++;
			java.nio.file.Files.writeString(dir.resolve("skyblock-progression-ball-" + n + ".txt"), out);
			say = "Recording " + n + " done: " + lines + " lines in logs/skyblock-progression-ball-" + n + ".txt.";
		} catch (Exception e) { say = "The recording could not be written: " + e; }
		out = null;
		if (mc.player != null) mc.player.sendSystemMessage(Component.literal("[Skyblock Progression] " + say));
	}

	private static String r(double v) { return String.valueOf(Math.round(v * 1000) / 1000.0); }
}
