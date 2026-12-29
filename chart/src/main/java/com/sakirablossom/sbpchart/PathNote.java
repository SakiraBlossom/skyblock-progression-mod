package com.sakirablossom.sbpchart;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * For places the trail does not find: "/sbpchart path" writes down for 40 seconds where you walk and what the path search thinks of every step, then the
 * blocks around you, into one small text file in the game's logs folder (skyblock-progression-path.txt). Nothing is sent anywhere.
 */
final class PathNote {
	private static final int LONG = 800;
	private static final String NAMES = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789!$%&/=+*<>;:?";
	private static int left = 0;
	private static BlockPos goal, last;
	private static final List<BlockPos> steps = new ArrayList<>();
	private static final List<String> lines = new ArrayList<>();

	private PathNote() {}

	static void start(Minecraft mc) {
		if (mc.player == null || mc.level == null) return;
		if (left > 0) { end(mc); return; }
		goal = Guide.goal(); last = null; steps.clear(); lines.clear(); left = LONG;
		say(mc, "Recording your way for 40 seconds. Walk to the goal now. Type /sbpchart path again when you are there.");
		if (goal != null) lines.add("search from the start: " + Guide.test(mc, goal));
	}

	static void tick(Minecraft mc) {
		if (left <= 0) return;
		if (mc.player == null || mc.level == null) { left = 0; return; }
		BlockPos me = mc.player.blockPosition();
		if (!me.equals(last)) {
			Way w = new Way(mc.level, me, me, false);
			lines.add(String.format(java.util.Locale.ROOT, "%.2f %.2f %.2f  height %.2f %s  %s%s", mc.player.getX(), mc.player.getY(), mc.player.getZ(), mc.player.getBbHeight(), mc.player.onGround() ? "ground" : "air", w.note(me),
				last == null || last.distManhattan(me) > 3 ? "" : w.step(last, me)));
			for (int y = -1; y <= 1; y++) lines.add("      " + (y < 0 ? "under " : y == 0 ? "feet  " : "head  ") + name(mc.level.getBlockState(me.offset(0, y, 0))));
			steps.add(me); last = me;
		}
		if (--left == 0) end(mc);
	}

	private static String name(BlockState s) { return s.toString().replace("Block{minecraft:", "").replace("}", ""); }

	private static void end(Minecraft mc) {
		left = 0;
		StringBuilder b = new StringBuilder("Skyblock Progression path note\narea ").append(Guide.area(mc)).append("\ngoal ").append(goal == null ? "none" : goal.toShortString()).append("\n\n");
		for (String l : lines) b.append(l).append('\n');
		BlockPos mid = goal != null && steps.stream().anyMatch(s -> s.closerThan(goal, 40)) ? goal : steps.isEmpty() ? mc.player.blockPosition() : steps.getLast();
		b.append("\npictures on the walls\n");
		for (var e : mc.level.entitiesForRendering()) {
			String n = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath();
			if ((n.equals("painting") || n.contains("item_frame")) && e.distanceToSqr(mid.getX(), mid.getY(), mid.getZ()) < 40 * 40) { var x = e.getBoundingBox(); b.append(String.format(java.util.Locale.ROOT, "%s %.2f %.2f %.2f to %.2f %.2f %.2f%n", n, x.minX, x.minY, x.minZ, x.maxX, x.maxY, x.maxZ)); }
		}
		Map<String, Character> names = new LinkedHashMap<>();
		StringBuilder map = new StringBuilder();
		for (int y = 10; y >= -5; y--) {
			map.append("\ny ").append(mid.getY() + y).append(", x from ").append(mid.getX() - 22).append(", z from ").append(mid.getZ() - 22).append('\n');
			for (int z = -22; z <= 22; z++) {
				for (int x = -22; x <= 22; x++) {
					BlockState s = mc.level.getBlockState(mid.offset(x, y, z));
					map.append(s.isAir() ? '.' : names.computeIfAbsent(name(s), k -> names.size() < NAMES.length() ? NAMES.charAt(names.size()) : (char) (0x100 + names.size())).charValue());
				}
				map.append('\n');
			}
		}
		b.append("\nblocks\n"); names.forEach((n, c) -> b.append(c).append(' ').append(n).append('\n'));
		b.append(map);
		try {
			Path dir = FabricLoader.getInstance().getGameDir().resolve("logs");
			Files.createDirectories(dir);
			Files.writeString(dir.resolve("skyblock-progression-path.txt"), b.toString());
			say(mc, "Done: " + steps.size() + " steps written to logs/skyblock-progression-path.txt.");
		} catch (java.io.IOException e) { say(mc, "The note could not be written: " + e.getMessage()); }
	}
	private static void say(Minecraft mc, String s) { mc.player.sendSystemMessage(Component.literal(s).withColor(0xFFB6D9)); }
}
