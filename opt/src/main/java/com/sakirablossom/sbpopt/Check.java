package com.sakirablossom.sbpopt;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;

import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * /sbpopt check: looks a hundred times a second at what the game is busy with, until you type it again or the run is over, and writes a table into the
 * logs folder (skyblock-progression-lag.txt). So nobody has to guess what makes the game slow. Nothing leaves your PC.
 */
public final class Check {
	private Check() {}
	private static volatile Thread watcher;
	private static final Map<String, Integer> PARTS = new TreeMap<>(), OURS = new TreeMap<>(), TOPS = new TreeMap<>(), INSIDE = new TreeMap<>();
	private static int looks;
	private static long began;

	static boolean running() { return watcher != null; }

	/** What the game was doing, by the first line of the list that fits. */
	private static String part(StackTraceElement[] s) {
		for (StackTraceElement e : s) {
			String c = e.getClassName(), m = e.getMethodName();
			if (c.startsWith("com.sakirablossom.sbpopt.Check")) continue;
			if (c.startsWith("com.sakirablossom.")) { String[] p = c.split("\\."); return "our mod " + (p.length > 2 ? p[2] : c); }
			if (m.contains("sbpgui$")) return "our mod sbpgui"; if (m.contains("sbpqol$")) return "our mod sbpqol"; if (m.contains("sbpopt$")) return "our mod sbpopt";
			if (m.equals("glfwSwapBuffers") || m.equals("limitDisplayFPS") || m.equals("park") && s.length < 12) return "waiting (screen, graphics card, frame limit)";
			if (c.contains("BlockEntityRender") || m.contains("BlockEntit")) return "heads, chests, signs (block entities)";
			if (c.contains(".particle.")) return "particles";
			if (c.contains("EntityRender") || c.contains("client.model") || m.contains("Entities") && c.contains("render")) return "drawing mobs, players, name tags";
			if (m.startsWith("handle") && c.contains("PacketListener")) return "what Hypixel sends (packets)";
			if (m.equals("tickNonPassenger") || m.equals("tickEntities")) return "moving mobs and armor stands (ticks)";
			if (c.contains(".gui.")) return "the screen (HUD, menus)";
			if (c.contains("sodium") || c.contains("LevelRenderer") || c.contains("SectionRender")) return "drawing the world";
			if (c.contains("sound")) return "sounds";
			if (c.contains("log4j")) return "writing the log";
		}
		return "the rest";
	}

	static void toggle(Minecraft mc) { if (running()) stop(mc); else start(Thread.currentThread()); }
	/** From the game's own thread. */
	public static void start(Thread game) {
		if (running()) return;
		synchronized (PARTS) { PARTS.clear(); OURS.clear(); TOPS.clear(); INSIDE.clear(); looks = 0; }
		began = System.nanoTime();
		Thread t = new Thread(() -> {
			while (watcher == Thread.currentThread()) {
				StackTraceElement[] s = game.getStackTrace();
				if (s.length > 0) synchronized (PARTS) {
					looks++;
					PARTS.merge(part(s), 1, Integer::sum);
					TOPS.merge(name(s[0]), 1, Integer::sum);
					Set<String> once = new HashSet<>();
					for (StackTraceElement e : s) { String n = name(e); if (once.add(n)) INSIDE.merge(n, 1, Integer::sum); }
					for (StackTraceElement e : s) if (e.getClassName().startsWith("com.sakirablossom.") && !e.getClassName().contains(".Check")) { OURS.merge(name(e), 1, Integer::sum); break; }
				}
				try { Thread.sleep(10); } catch (InterruptedException e) { return; }
			}
		}, "Skyblock Progression lag check");
		t.setDaemon(true); t.setPriority(Thread.MAX_PRIORITY);
		watcher = t;
		t.start();
	}
	private static String name(StackTraceElement e) { String c = e.getClassName(); return c.substring(c.lastIndexOf('.') + 1) + "." + e.getMethodName(); }
	private static void table(StringBuilder b, String title, Map<String, Integer> m, int most) {
		b.append('\n').append(title).append('\n');
		m.entrySet().stream().sorted((x, y) -> y.getValue() - x.getValue()).limit(most).forEach(e -> b.append(String.format(Locale.ROOT, "%6.2f%%  %s%n", 100.0 * e.getValue() / Math.max(1, looks), e.getKey())));
	}

	/** Ends the check and writes the table. */
	public static String stop(Minecraft mc) {
		watcher = null;
		StringBuilder b = new StringBuilder("Skyblock Progression: what the game was busy with\n");
		Runtime r = Runtime.getRuntime();
		synchronized (PARTS) {
			b.append(String.format(Locale.ROOT, "%.0f seconds, %d looks, %d FPS now, %d processors, memory %d of %d MB, Java %s%n", (System.nanoTime() - began) / 1e9, looks, mc.getFps(), r.availableProcessors(), (r.totalMemory() - r.freeMemory()) >> 20, r.maxMemory() >> 20, System.getProperty("java.version")));
			b.append("garbage collectors: "); for (var g : ManagementFactory.getGarbageCollectorMXBeans()) b.append(g.getName()).append(' ').append(g.getCollectionCount()).append("x ").append(g.getCollectionTime()).append(" ms; ");
			b.append("\nview ").append(mc.options.getEffectiveRenderDistance()).append(" chunks, boost ").append(Boost.NAMES[Boost.now()]).append(", warnings kept out of the log ").append(Quiet.left).append('\n');
			if (mc.level != null) {
				Map<String, Integer> kinds = new TreeMap<>();
				for (Entity e : mc.level.entitiesForRendering()) kinds.merge(BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath() + (e.isInvisible() ? " (invisible)" : ""), 1, Integer::sum);
				List<String> l = new ArrayList<>(); kinds.entrySet().stream().sorted((x, y) -> y.getValue() - x.getValue()).limit(14).forEach(e -> l.add(e.getValue() + " " + e.getKey()));
				b.append("around you now: ").append(String.join(", ", l)).append('\n');
			}
			table(b, "IN PARTS", PARTS, 20);
			table(b, "OUR OWN MODS, by the place in them", OURS, 40);
			table(b, "BUSY IN (the innermost)", TOPS, 40);
			table(b, "INSIDE OF", INSIDE, 90);
		}
		Path f = FabricLoader.getInstance().getGameDir().resolve("logs/skyblock-progression-lag.txt");
		try { Files.createDirectories(f.getParent()); Files.writeString(f, b.toString()); } catch (java.io.IOException e) { OptMod.LOG.warn("Could not write {}: {}", f, e.toString()); }
		return b.toString();
	}
}
