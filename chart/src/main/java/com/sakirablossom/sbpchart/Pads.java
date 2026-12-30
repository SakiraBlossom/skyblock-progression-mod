package com.sakirablossom.sbpchart;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.block.Blocks;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * The launch pads between two parts of an island: green slime with "Travel to: Desert Settlement" floating above it. They are read when you come near
 * one, like you read them yourself, and kept in a small file on your computer. Where a pad throws you is noted when you have flown with it once.
 */
final class Pads {
	private Pads() {}

	/** One pad: its island, the name of the place it leads to, the block on top of the slime, and (once you have used it) where you land. */
	static final class Pad {
		String area = "", to = "";
		int x, y, z;
		double[] land;
		/** It took you to another island altogether. */
		boolean leaves;
		BlockPos spot() { return new BlockPos(x, y, z); }
		String key() { return area + "|" + x + "," + y + "," + z; }
	}

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("skyblock-progression-chart-pads.json");
	private static List<Pad> pads;
	private static List<Pad> all() {
		if (pads != null) return pads;
		pads = new ArrayList<>();
		try { if (Files.exists(FILE)) { List<Pad> l = GSON.fromJson(Files.readString(FILE), new TypeToken<List<Pad>>() {}.getType()); if (l != null) for (Pad p : l) if (p != null && p.area != null && p.to != null) pads.add(p); } }
		catch (Exception e) { ChartMod.LOG.warn("Couldn't read the launch pads", e); }
		return pads;
	}
	private static void save() {
		if (!Guide.pretend.isEmpty()) return;                                             // the tests leave no file behind
		try { Files.writeString(FILE, GSON.toJson(all())); } catch (Exception e) { ChartMod.LOG.warn("Couldn't save the launch pads", e); }
	}

	/** Other islands with a server of their own: a pad to one of these is not a way to a goal on this one. */
	private static final Set<String> ELSEWHERE = Set.of("hub", "hub island", "the farming islands", "farming islands", "spider's den", "the park", "park", "golemforge", "gold mine", "deep caverns", "dwarven mines", "crystal hollows",
		"the end", "crimson isle", "blazing fortress", "jerry's workshop", "jerry's island", "dungeon hub", "garden", "the garden", "the rift", "galatea", "moonglade marsh", "torrhus canyon", "backwater bayou", "lotus atoll", "private island", "your island", "safari", "critter safari");

	private static String words(Entity e) {
		var c = e instanceof Display.TextDisplay t ? t.getText() : e instanceof ArmorStand a ? a.getCustomName() : null;
		return c == null ? "" : c.getString().replaceAll("\u00A7.", "").trim();
	}
	/** Looks around for pads, once a second. */
	static void look(Minecraft mc, String area) {
		if (area.isEmpty() || mc.level == null) return;
		List<Entity> signs = new ArrayList<>(), texts = new ArrayList<>();
		for (Entity e : mc.level.entitiesForRendering()) {
			if (!(e instanceof ArmorStand) && !(e instanceof Display.TextDisplay)) continue;
			String s = words(e);
			if (s.isEmpty()) continue;
			if (s.toLowerCase(java.util.Locale.ROOT).startsWith("travel to")) signs.add(e); else texts.add(e);
		}
		for (Entity e : signs) {
			String to = words(e).replaceFirst("(?i)^travel to:?\\s*", "").replace('\n', ' ').trim();
			if (to.isEmpty()) {                                                               // the name is the next line below it
				double best = 1.2;
				for (Entity t : texts) { double d = e.getY() - t.getY(); if (d > 0 && d < best && Math.hypot(t.getX() - e.getX(), t.getZ() - e.getZ()) < .7) { best = d; to = words(t); } }
			}
			if (to.isEmpty()) continue;
			BlockPos slime = slime(mc, e.blockPosition());
			if (slime == null) continue;
			Pad old = null;
			for (Pad p : all()) if (p.area.equals(area) && p.to.equals(to) && p.spot().distSqr(slime) < 100) old = p;
			if (old != null && old.spot().equals(slime)) continue;
			if (old == null) { old = new Pad(); all().add(old); }
			old.area = area; old.to = to; old.x = slime.getX(); old.y = slime.getY(); old.z = slime.getZ();
			ChartMod.LOG.info("Launch pad on {}: to {} at {}", area, to, slime.toShortString());
			save();
		}
	}
	/** The place on top of the slime that is nearest to the floating text. */
	private static BlockPos slime(Minecraft mc, BlockPos at) {
		if (!mc.level.hasChunkAt(at)) return null;
		BlockPos best = null; double d = Double.MAX_VALUE;
		for (BlockPos p : BlockPos.betweenClosed(at.offset(-7, -8, -7), at.offset(7, 2, 7))) {
			if (!mc.level.getBlockState(p).is(Blocks.SLIME_BLOCK) || !mc.level.getBlockState(p.above()).getCollisionShape(mc.level, p.above()).isEmpty()) continue;
			// the middle of the slime, not its edge: then you do not step past it
			int beside = 0;
			for (int[] n : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) if (mc.level.getBlockState(p.offset(n[0], 0, n[1])).is(Blocks.SLIME_BLOCK)) beside++;
			double far = p.distSqr(at) - beside * 6;
			if (far < d) { d = far; best = p.above().immutable(); }
		}
		return best;
	}

	/** The pad that helps to get to the goal, when no way on foot does: end is where the way on foot stops. */
	static Pad next(String area, BlockPos me, double[] end, BlockPos goal, Set<String> not) {
		Pad best = null; double d = Double.MAX_VALUE;
		double open = Math.hypot(end[0] - goal.getX(), end[2] - goal.getZ());
		for (Pad p : all()) {
			if (!p.area.equals(area) || p.leaves || not.contains(p.key()) || ELSEWHERE.contains(p.to.toLowerCase(java.util.Locale.ROOT)) && !Guide.part(area, p.to)) continue;
			double rest = p.land != null ? Math.hypot(p.land[0] - goal.getX(), p.land[2] - goal.getZ()) : open * .7;
			if (p.land != null ? rest + 8 > open : open < 24) continue;                       // it would not bring you nearer
			double k = Math.sqrt(p.spot().distSqr(me)) + rest * 1.5;
			if (k < d) { d = k; best = p; }
		}
		return best;
	}

	// ---------- flying with one ----------
	private static Pad on;
	private static int left;
	/** The pad you landed with a moment ago, for the recorder of the roads (it takes it away again). */
	static Pad flown;
	/** Called in every tick. The pad you have just flown with, in the moment you land; otherwise null. */
	static Pad ride(Minecraft mc, String area) {
		if (mc.player == null || pads == null || area.isEmpty()) return null;
		double x = mc.player.getX(), y = mc.player.getY(), z = mc.player.getZ();
		boolean firm = mc.player.onGround() || mc.player.isInWater();
		for (Pad p : pads) if (p.area.equals(area) && Math.abs(p.y - y) < 3 && Math.hypot(p.x + .5 - x, p.z + .5 - z) < 3.5) { on = p; left = 300; return null; }
		if (on == null) return null;
		if (--left < 0) { on = null; return null; }
		if (!firm) return null;
		Pad p = on; on = null;
		if (Math.hypot(p.x + .5 - x, p.z + .5 - z) < 20) return null;                        // only walked or jumped off
		if (p.land == null || Math.hypot(p.land[0] - x, p.land[2] - z) > 6) { p.land = new double[]{Math.floor(x), Math.floor(y), Math.floor(z)}; ChartMod.LOG.info("The launch pad to {} lands at {} {} {}", p.to, (int) x, (int) y, (int) z); save(); }
		flown = p;
		return p;
	}
	/** You are in another world now: did a pad take you there? */
	static void gone() { if (on != null && left > 100 && !on.leaves) { on.leaves = true; save(); } on = null; }

	/** For the tests. */
	static String testPads() { return all().stream().map(p -> p.to + " " + p.spot().toShortString() + (p.land == null ? "" : " lands " + (int) p.land[0] + " " + (int) p.land[2])).toList().toString(); }
	static void testForget() { pads = new ArrayList<>(); on = null; }
}
