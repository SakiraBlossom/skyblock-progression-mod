package com.sakirablossom.sbpopt;

import java.util.ArrayList;
import java.util.List;

/**
 * Whose lag is it? Hypixel sends its own step counter about once a second (a server makes 20 steps a second). When steps are missing for good, the
 * server stood still. When nothing came for a while but then all steps are there after all, they only arrived late: that was the connection. And when
 * the game itself did not get to its next tick, it was the PC. This class only counts; it knows nothing of the game, so it can be tried on its own.
 * All times are in milliseconds.
 */
final class LagMath {
	/** How long to wait before saying who it was: late steps come within a moment. */
	static final double SETTLE = 2600;
	enum Who { HYPIXEL, CONNECTION, PC }
	record Verdict(Who who, double at, double long_) {}

	private record Beat(double at, long steps) {}
	private record Span(double from, double to) {}
	private final List<Beat> beats = new ArrayList<>();
	private final List<Span> quiet = new ArrayList<>(), hangs = new ArrayList<>();
	private double lostBefore;
	/** What came out, the newest last. */
	final List<Verdict> verdicts = new ArrayList<>();
	final double[] sum = new double[3], longest = new double[3];
	final int[] times = new int[3];

	/** The server's step counter arrived. */
	void beat(double at, long steps) {
		if (!beats.isEmpty()) {
			Beat l = beats.getLast();
			if (steps < l.steps || (steps - l.steps) * 50 > at - l.at + 20_000) restart();      // another world, another counter
		}
		beats.add(new Beat(at, steps));
	}
	private void restart() { lostBefore += lost(); beats.clear(); quiet.clear(); hangs.clear(); }
	/** Nothing at all came from the server between these two moments. */
	void quiet(double from, double to) { quiet.add(new Span(from, to)); }
	/** The game did not get to its next tick between these two moments. */
	void hang(double from, double to) { hangs.add(new Span(from, to)); count(Who.PC, to, to - from); }

	/** How far the server is behind the clock at this beat, when what only came late is taken out: the smallest value of the next moments. */
	private double behind(int i) {
		Beat first = beats.getFirst(), b = beats.get(i);
		double least = Double.MAX_VALUE;
		for (int j = i; j < beats.size() && beats.get(j).at <= b.at + SETTLE; j++) { Beat n = beats.get(j); least = Math.min(least, n.at - first.at - (n.steps - first.steps) * 50.0); }
		return least;
	}
	/** The time Hypixel lost since the last start over. */
	private double lost() { return beats.size() < 2 ? 0 : Math.max(0, behind(beats.size() - 1) - behind(0)); }
	/** All the time Hypixel lost. */
	double hypixel() { return lostBefore + lost(); }

	private void count(Who w, double at, double ms) { verdicts.add(new Verdict(w, at, ms)); sum[w.ordinal()] += ms; times[w.ordinal()]++; longest[w.ordinal()] = Math.max(longest[w.ordinal()], ms); }

	/** Says who it was for every quiet moment that is long enough ago. */
	void settle(double now) {
		for (int k = 0; k < quiet.size(); k++) {
			Span q = quiet.get(k);
			if (now < q.to + SETTLE + 1100) continue;
			quiet.remove(k--);
			double wide = q.to - q.from, mine = 0;
			for (Span h : hangs) mine += Math.max(0, Math.min(h.to, q.to) - Math.max(h.from, q.from));
			if (mine > wide * .6) continue;                                             // the PC itself stood still, that is counted already
			int before = -1, after = -1;
			for (int i = 0; i < beats.size(); i++) { if (beats.get(i).at <= q.from + 5) before = i; if (after < 0 && beats.get(i).at >= q.to - 5) after = i; }
			if (before < 0 || after < 0) continue;                                      // no counter around it: nobody can know
			double gone = behind(after) - behind(before);
			count(gone >= wide * .5 ? Who.HYPIXEL : Who.CONNECTION, q.to, wide);
		}
		hangs.removeIf(h -> h.to < now - 20_000);
		// only the first beat and the last minute are needed
		if (beats.size() > 90) { double least = behind(beats.size() - 70) - behind(0); lostBefore += Math.max(0, least); beats.subList(0, beats.size() - 70).clear(); }
	}

	int testBeats() { return beats.size(); }

	/** How fast the server ran over the last seconds: 1 is full speed. */
	double speed(double now) {
		int n = beats.size();
		if (n < 4) return 1;
		int from = n - 1;
		while (from > 0 && beats.get(n - 1).at - beats.get(from - 1).at <= 8000) from--;
		if (from >= n - 3) return 1;
		Beat a = beats.get(from), b = beats.get(n - 1), c = beats.get(n - 2);
		// measured up to the last beat and up to the one before it: a single late one does not count
		double one = (b.steps - a.steps) * 50.0 / Math.max(1000, b.at - a.at), two = (c.steps - a.steps) * 50.0 / Math.max(1000, c.at - a.at);
		return Math.clamp(Math.max(one, two), 0, 1);
	}
}
