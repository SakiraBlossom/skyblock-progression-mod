/*
 * Skyblock Progression GUI. Copyright (C) 2026 SakiraBlossom.
 * Free software under the GNU General Public License, version 3; see the file LICENSE.
 */
package com.sakirablossom.sbpgui;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/**
 * The boss of Floor V hides among eight copies of himself, each in a color of its own. The ceiling gives him away: once the copies are there,
 * its wool has the color of the real one. This reads that wool, which everybody in the room can see, and finds the Livid with that color.
 * <p>
 * The ceiling is red from the start, so red says nothing until the copies have come: Livid blinds everybody for a moment when he makes them.
 */
public final class Livid {
	private Livid() {}

	/** In this order: the wool on the ceiling, the first word of his name, what we call the color, and the color itself. */
	private static final String[] WOOL = {"red", "yellow", "lime", "green", "blue", "magenta", "purple", "gray", "white"};
	private static final String[] NAMES = {"Hockey", "Arcade", "Smile", "Frog", "Scream", "Crossed", "Purple", "Doctor", "Vendetta"};
	private static final String[] WORDS = {"red", "yellow", "light green", "dark green", "blue", "pink", "purple", "gray", "white"};
	static final int[] COLORS = {0xFFFF5555, 0xFFFFFF55, 0xFF55FF55, 0xFF00AA00, 0xFF5555FF, 0xFFFF55FF, 0xFFAA00AA, 0xFFAAAAAA, 0xFFFFFFFF};
	/** The same colors as words on a dark plate: the dark ones are lighter here, so they can be read. */
	static final int[] TEXT = {0xFFFF7A74, 0xFFFFFF6A, 0xFF6BFF6B, 0xFF4FD85A, 0xFF9AA6FF, 0xFFFF8CFF, 0xFFD98AEE, 0xFFC9CBD4, 0xFFFFFFFF};
	private static final String CODES = "cea29d57f";
	private static final BlockPos[] CEILING = {new BlockPos(5, 110, 42), new BlockPos(6, 109, 43)};

	private static int wool = -1, told = -1;
	private static long woolSince, blindAt, copiesSince;
	private static Vec3 at;
	private static Object level;
	private static BlockPos testBlock;

	private static void forget() { wool = told = -1; woolSince = blindAt = copiesSince = 0; at = null; }

	/** Where the head of the real Livid is, or nothing while nobody can know. */
	static Vec3 at() { return at; }
	/** The real one's place in the lists above, or -1. */
	static int color() { return told; }
	/** For the dungeon corner. */
	static String line() { return told < 0 ? "" : "The real Livid: the " + WORDS[told] + " one"; }

	static void tick(Minecraft mc) {
		if (!Dungeon.floorCode().endsWith("5") || !Dungeon.atBoss() && !inRoom(mc)) { forget(); level = mc.level; return; }
		if (level != mc.level) { forget(); level = mc.level; }
		long now = System.currentTimeMillis();
		if (blindAt == 0 && mc.player.hasEffect(MobEffects.BLINDNESS)) blindAt = now;
		int seen = ceiling(mc);
		if (seen != wool) { wool = seen; woolSince = now; }
		int copies = 0;
		Entity real = null;
		ArmorStand tag = null;
		for (Entity e : mc.level.entitiesForRendering()) {
			if (e == mc.player) continue;
			if (e instanceof ArmorStand a) { if (wool >= 0 && a.getCustomName() != null && a.getCustomName().getString().contains("Livid") && tagColor(a.getCustomName()) == wool) tag = a; continue; }
			if (!(e instanceof LivingEntity)) continue;
			String name = e.getName().getString().replaceAll("\u00A7.", "").trim();
			if (!name.endsWith(" Livid")) continue;
			copies++;
			if (wool >= 0 && name.equals(NAMES[wool] + " Livid")) real = e;
		}
		if (copies < 5) copiesSince = 0; else if (copiesSince == 0) copiesSince = now;
		// another color than red was put there for him; red counts once the copies have come
		boolean sure = wool > 0 && now - woolSince > 400 || wool == 0 && (blindAt != 0 && now - blindAt > 2000 || copiesSince != 0 && now - copiesSince > 4000);
		if (!sure) { at = null; told = -1; return; }
		if (told != wool) { told = wool; GuiMod.LOG.info("[Skyblock Progression GUI] the ceiling is {}: the real one is {} Livid", WOOL[wool], NAMES[wool]); }
		at = real != null ? new Vec3(real.getX(), real.getBoundingBox().maxY + .6, real.getZ()) : tag != null ? new Vec3(tag.getX(), tag.getBoundingBox().maxY + .3, tag.getZ()) : null;
	}

	/** You stand under that ceiling: then the fight is on, even if you came in after the last thing he said. */
	private static boolean inRoom(Minecraft mc) { BlockPos p = testBlock != null ? testBlock : CEILING[0]; return mc.player.blockPosition().closerThan(p, 70) && ceiling(mc) >= 0; }

	/** The color of the wool on the ceiling, or -1. */
	private static int ceiling(Minecraft mc) {
		for (BlockPos p : testBlock != null ? new BlockPos[]{testBlock} : CEILING) {
			String block = BuiltInRegistries.BLOCK.getKey(mc.level.getBlockState(p).getBlock()).getPath();
			if (block.endsWith("_wool")) for (int i = 0; i < WOOL.length; i++) if (block.equals(WOOL[i] + "_wool")) return i;
		}
		return -1;
	}

	/** The color his name is written in on a name tag: only for when the players themselves have other names than usual. */
	private static int tagColor(Component name) {
		int[] found = {-1};
		name.visit((Style style, String text) -> {
			int i = text.indexOf("Livid"), s = i < 0 ? -1 : text.lastIndexOf('\u00A7', i);
			while (s > 0 && s + 1 < text.length() && "lkmno".indexOf(text.charAt(s + 1)) >= 0) s = text.lastIndexOf('\u00A7', s - 1);
			if (i >= 0) {
				char code = s >= 0 && s + 1 < text.length() ? text.charAt(s + 1) : 0;
				int rgb = style.getColor() == null ? 0 : 0xFF000000 | style.getColor().getValue();
				for (int k = 0; k < COLORS.length; k++) if (code != 0 ? CODES.charAt(k) == code : COLORS[k] == rgb) { found[0] = k; return Optional.of(k); }
			}
			return Optional.empty();
		}, Style.EMPTY);
		return found[0];
	}

	/** For /sbpgui finders. */
	static String status() { return "ceiling " + (wool < 0 ? "not read" : WOOL[wool]) + (told < 0 ? ", not sure yet" : ", so the real one is " + NAMES[told] + " Livid" + (at == null ? " (not in sight)" : "")); }

	/** For the tests: his place in the lists, and how far to the side of you he is. */
	public static String testState() { Minecraft mc = Minecraft.getInstance(); return told + " " + (at == null ? "-" : Long.toString(Math.round(at.x - mc.player.getX()))); }
	/** For the tests: read the color from this block. */
	public static void testBlock(BlockPos p) { testBlock = p; forget(); }
}
