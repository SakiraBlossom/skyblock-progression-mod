package com.sakirablossom.sbpopt;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Marker;
import org.apache.logging.log4j.core.Filter;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.filter.AbstractFilter;
import org.apache.logging.log4j.message.Message;

/**
 * On Hypixel two harmless warnings of the game come thousands of times ("Received passengers for unknown entity", "Requested creation of existing
 * team"), in a dungeon up to eighty in a second. Each one is written to a file while the picture waits. They are left out of the log here.
 */
final class Quiet {
	private Quiet() {}
	static long left;

	static void start() {
		try {
			for (String name : new String[]{"net.minecraft.client.multiplayer.ClientPacketListener", "net.minecraft.world.scores.Scoreboard"})
				if (LogManager.getLogger(name) instanceof Logger l) l.addFilter(new Flood());
		} catch (RuntimeException | LinkageError e) { OptMod.LOG.info("the log could not be made quieter: {}", e.toString()); }
	}
	private static boolean flood(String s) { return s != null && (s.startsWith("Received passengers for unknown entity") || s.startsWith("Requested creation of existing team")); }

	private static final class Flood extends AbstractFilter {
		private static Filter.Result say(String s) { if (!flood(s)) return Filter.Result.NEUTRAL; left++; return Filter.Result.DENY; }
		@Override public Filter.Result filter(LogEvent e) { return say(e.getMessage().getFormat()); }
		@Override public Filter.Result filter(Logger l, org.apache.logging.log4j.Level v, Marker m, Message s, Throwable t) { return say(s == null ? null : s.getFormat()); }
		@Override public Filter.Result filter(Logger l, org.apache.logging.log4j.Level v, Marker m, Object s, Throwable t) { return say(String.valueOf(s)); }
		@Override public Filter.Result filter(Logger l, org.apache.logging.log4j.Level v, Marker m, String s, Object... p) { return say(s); }
		@Override public Filter.Result filter(Logger l, org.apache.logging.log4j.Level v, Marker m, String s, Object p) { return say(s); }
		@Override public Filter.Result filter(Logger l, org.apache.logging.log4j.Level v, Marker m, String s, Object p, Object q) { return say(s); }
	}
}
