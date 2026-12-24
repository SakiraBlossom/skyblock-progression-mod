package com.sakirablossom.sbpqol;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * What comes up next in the SkyBlock calendar, worked out from the clock alone. SkyBlock's time runs at a fixed pace since its first
 * day (a SkyBlock day is 20 minutes, a month 31 days, a year 12 months, which is 5 days and 4 hours), so the dates of the yearly
 * events and the two hourly ones can simply be counted. It is what Hypixel's own Calendar menu shows, without opening it.
 * Nothing is asked from anyone and nothing is read from the game. Events that only run under a certain mayor are not in it.
 *
 * This class knows nothing of the game, so the sums can be tried on their own.
 */
public final class Events {
	private Events() {}

	/** The first second of SkyBlock (11 June 2019, 17:55 UTC), and the lengths of its day, month and year in seconds. */
	static final long EPOCH = 1560275700L, DAY = 1200, MONTH = 31 * DAY, YEAR = 12 * MONTH, HOUR = 3 * DAY;
	/** Something that only begins (the Dark Auction, the election) says "now" for this long. */
	private static final long MOMENT = 120;
	private static final String[] MONTHS = {"Early Spring", "Spring", "Late Spring", "Early Summer", "Summer", "Late Summer", "Early Autumn", "Autumn", "Late Autumn", "Early Winter", "Winter", "Late Winter"};

	/** One event: when it starts and ends (seconds since 1970). */
	public record Coming(String name, long start, long end) {
		boolean running(long now) { return now >= start && now < end; }
	}

	/** Every year: the name, the month (0 is Early Spring), the first day and how many days it lasts. */
	private static final Object[][] YEARLY = {
		{"Hoppity's Hunt", 0, 1, 93}, {"New mayor", 2, 27, 0}, {"Traveling Zoo", 3, 1, 3}, {"Election opens", 5, 27, 0}, {"Harvest Feast", 6, 1, 93},
		{"Spooky Festival", 7, 29, 3}, {"Traveling Zoo", 9, 1, 3}, {"Season of Jerry", 11, 24, 3}, {"New Year Celebration", 11, 29, 3}};

	/** The SkyBlock date of a moment, as the game writes it: "Late Spring 27, Year 329". */
	public static String date(long now) {
		long t = Math.max(0, now - EPOCH);
		return MONTHS[(int) (t % YEAR / MONTH)] + " " + (t % MONTH / DAY + 1) + ", Year " + (t / YEAR + 1);
	}

	/** The SkyBlock time of day as the game writes it, in steps of ten minutes: "3:40pm". */
	public static String clock(long now) {
		long t = Math.floorMod(now - EPOCH, DAY), hour = t * 24 / DAY, minute = t * 24 * 60 / DAY % 60 / 10 * 10;
		return (hour % 12 == 0 ? 12 : hour % 12) + ":" + (minute < 10 ? "0" : "") + minute + (hour < 12 ? "am" : "pm");
	}

	/** The date without the year and the time, for one line: "Late Spring 27, 3:40pm". */
	public static String dateAndTime(long now) {
		String d = date(now);
		return d.substring(0, d.indexOf(", Year")) + ", " + clock(now);
	}

	/** The next (or running) start of something that comes round every "every" seconds, first at "first". */
	private static long round(long now, long first, long every, long lasts) {
		long k = Math.floorDiv(now - first, every);
		long start = first + k * every;
		return now < start + lasts ? start : start + every;
	}

	/** Everything that is running or comes next, soonest first: the two hourly events, then each yearly one once. */
	public static List<Coming> coming(long now) {
		List<Coming> out = new ArrayList<>();
		long jacob = round(now, EPOCH + DAY, HOUR, DAY);                    // every third day, from the second: a quarter past, for one SkyBlock day
		out.add(new Coming("Jacob's Contest", jacob, jacob + DAY));
		long dark = round(now, EPOCH, HOUR, MOMENT);                        // every third day at midnight: five to the hour
		out.add(new Coming("Dark Auction", dark, dark + MOMENT));
		List<Coming> year = new ArrayList<>();
		for (Object[] e : YEARLY) {
			long from = (int) e[1] * MONTH + ((int) e[2] - 1) * DAY, lasts = Math.max((int) e[3] * DAY, MOMENT);
			long start = round(now, EPOCH + from, YEAR, lasts);
			year.add(new Coming((String) e[0], start, start + lasts));
		}
		year.sort(Comparator.comparingLong(Coming::start));
		out.addAll(year);
		return out;
	}

	/** "45s", "12m", "3h 20m", "2d 5h". */
	public static String span(long seconds) {
		if (seconds < 60) return Math.max(0, seconds) + "s";
		if (seconds < 3600) return seconds / 60 + "m";
		if (seconds < 86400) return seconds / 3600 + "h" + (seconds % 3600 / 60 > 0 ? " " + seconds % 3600 / 60 + "m" : "");
		return seconds / 86400 + "d" + (seconds % 86400 / 3600 > 0 ? " " + seconds % 86400 / 3600 + "h" : "");
	}

	/**
	 * The lines for the list. mode 1 (the yearly ones): an event of the year from an hour before it starts, and while it runs.
	 * mode 2 (all): the two hourly ones (Jacob's Contest, the Dark Auction) with their countdown and the next two of the year as well.
	 * A line is {text, kind}: kind 0 comes up, 1 is running, 2 starts within a minute.
	 */
	public static List<String[]> lines(long now, int mode) {
		List<String[]> out = new ArrayList<>();
		if (mode <= 0) return out;
		int yearly = 0, i = 0;
		for (Coming c : coming(now)) {
			boolean hourly = i++ < 2, longOne = c.end() - c.start() > 3 * DAY;
			long until = c.start() - now;
			if (hourly && mode < 2) continue;                               // every hour is too often for a list that should stay quiet
			if (c.running(now)) {
				// a long one (a whole season) is only news in its first hour; in "always" it has no line at all after that
				if (longOne && now - c.start() >= 3600) continue;
				out.add(new String[]{c.name() + (longOne ? " has begun" : c.end() - c.start() <= MOMENT ? " now" : " now, " + span(c.end() - now) + " left"), "1"});
				continue;
			}
			boolean soon = !hourly && until <= 3600;
			boolean show = soon || mode >= 2 && (hourly || yearly < 2);
			if (!hourly && mode >= 2 && !soon) yearly++;
			if (show) out.add(new String[]{c.name() + " in " + span(until), until < 60 ? "2" : "0"});
		}
		return out;
	}
}
