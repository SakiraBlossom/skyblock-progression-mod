package com.sakirablossom.sbpchart;

import com.google.gson.Gson;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The street map of one island: points, and the roads between them. It is walked by hand (see Mapping) and kept in a small file on your computer, one
 * for each island. Only where somebody has walked is in it, nothing about the blocks.
 */
final class Roads {
	/** What it takes to go from one end of a road to the other: simply walk, a jump that is too far or too high without a boost, a drop, a launch pad, or it does not go that way. */
	static final int WALK = 0, HARD = 1, DROP = 2, FLY = 3, NO = -1;

	static final class Node {
		final double x, y, z;
		final List<Link> links = new ArrayList<>(3);
		Node(double x, double y, double z) { this.x = Math.round(x * 100) / 100.0; this.y = Math.round(y * 100) / 100.0; this.z = Math.round(z * 100) / 100.0; }
		double far(double[] p) { return Roads.far(x, y, z, p[0], p[1], p[2]); }
		double[] at() { return new double[]{x, y, z}; }
	}
	static final class Link {
		final Node a, b;
		/** From a to b, and from b to a. */
		final int there, back;
		Link(Node a, Node b, int there, int back) { this.a = a; this.b = b; this.there = there; this.back = back; }
		double length() { return Roads.far(a.x, a.y, a.z, b.x, b.y, b.z); }
		Node other(Node n) { return n == a ? b : a; }
		double[] at(double t) { return new double[]{a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t, a.z + (b.z - a.z) * t}; }
	}
	/** A place on a road: how far along it (0 to 1), and how far away from you. */
	record Spot(Link link, double t, double far) { double[] at() { return link.at(t); } }

	static double far(double x, double y, double z, double a, double b, double c) { return Math.sqrt((x - a) * (x - a) + (y - b) * (y - b) + (z - c) * (z - c)); }

	final String area;
	final List<Node> nodes = new ArrayList<>();
	final List<Link> links = new ArrayList<>();
	Roads(String area) { this.area = area; }

	Node node(double[] p) { Node n = new Node(p[0], p[1], p[2]); nodes.add(n); return n; }
	Link link(Node a, Node b, int there, int back) {
		if (a == b) return null;
		for (Link l : a.links) if (l.other(a) == b) return l;                                  // they are joined already
		Link l = new Link(a, b, there, back);
		links.add(l); a.links.add(l); b.links.add(l);
		return l;
	}
	/** Takes a road away, and its ends where nothing else starts. */
	void remove(Link l) {
		links.remove(l); l.a.links.remove(l); l.b.links.remove(l);
		if (l.a.links.isEmpty()) nodes.remove(l.a);
		if (l.b.links.isEmpty()) nodes.remove(l.b);
	}
	/** The point at this place of a road; the road is cut in two there when it is not near one of its ends. */
	Node split(Spot s) {
		Link l = s.link();
		double len = l.length();
		if (s.t() * len < .9) return l.a;
		if ((1 - s.t()) * len < .9) return l.b;
		if (l.there == FLY || l.back == FLY) return s.t() < .5 ? l.a : l.b;
		Node m = node(s.at());
		links.remove(l); l.a.links.remove(l); l.b.links.remove(l);
		link(l.a, m, l.there, l.back); link(m, l.b, l.there, l.back);
		return m;
	}
	/** The nearest place on any road, not further to the side than wide and not higher or lower than high. */
	interface Not { boolean test(Link l, double t); }
	Spot near(double[] p, double wide, double high, Not not) {
		Spot best = null;
		for (Link l : links) {
			if (l.there == FLY || l.back == FLY) continue;
			double vx = l.b.x - l.a.x, vy = l.b.y - l.a.y, vz = l.b.z - l.a.z, len = vx * vx + vy * vy + vz * vz;
			double t = len < 1e-9 ? 0 : Math.clamp(((p[0] - l.a.x) * vx + (p[1] - l.a.y) * vy + (p[2] - l.a.z) * vz) / len, 0, 1);
			double x = l.a.x + vx * t - p[0], y = l.a.y + vy * t - p[1], z = l.a.z + vz * t - p[2], side = Math.hypot(x, z);
			if (side > wide || Math.abs(y) > high) continue;
			double far = Math.sqrt(side * side + y * y);
			if ((best == null || far < best.far() - 1e-9) && (not == null || !not.test(l, t))) best = new Spot(l, t, far);
		}
		return best;
	}
	/** The road and everything it goes on to, up to the next crossings. */
	List<Link> piece(Link l) {
		List<Link> all = new ArrayList<>(List.of(l));
		for (Node n : new Node[]{l.a, l.b}) {
			Link last = l;
			while (n.links.size() == 2) {
				Link next = n.links.get(0) == last ? n.links.get(1) : n.links.get(0);
				if (all.contains(next)) break;
				all.add(next); n = next.other(n); last = next;
			}
		}
		return all;
	}
	double length() { double d = 0; for (Link l : links) d += l.length(); return d; }
	/** How many road nets there are that are not joined to each other. */
	int parts() {
		Set<Node> seen = new HashSet<>();
		int n = 0;
		for (Node s : nodes) {
			if (!seen.add(s)) continue;
			n++;
			ArrayDeque<Node> open = new ArrayDeque<>(List.of(s));
			while (!open.isEmpty()) {
				Node at = open.poll();
				for (Link l : at.links) if (seen.add(l.other(at))) open.add(l.other(at));
			}
		}
		return n;
	}

	// ---------- the file ----------
	private static final Gson GSON = new Gson();
	private static final class Saved { String area; List<double[]> nodes = new ArrayList<>(); List<int[]> links = new ArrayList<>(); }
	static Path folder() { return FabricLoader.getInstance().getConfigDir().resolve("skyblock-progression-roads"); }
	private static Path file(String area) { return folder().resolve(area.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "") + ".json"); }

	String text() {
		Saved s = new Saved(); s.area = area;
		Map<Node, Integer> number = new HashMap<>();
		for (Node n : nodes) { number.put(n, s.nodes.size()); s.nodes.add(n.at()); }
		for (Link l : links) s.links.add(new int[]{number.get(l.a), number.get(l.b), l.there, l.back});
		return GSON.toJson(s);
	}
	/** Everything as it was when this text was written. */
	void read(String text) {
		Saved s = GSON.fromJson(text, Saved.class);
		nodes.clear(); links.clear();
		if (s == null) return;
		for (double[] p : s.nodes) node(p);
		for (int[] l : s.links) if (l.length == 4 && l[0] >= 0 && l[1] >= 0 && l[0] < nodes.size() && l[1] < nodes.size()) link(nodes.get(l[0]), nodes.get(l[1]), l[2], l[3]);
	}
	static Roads load(String area) {
		Roads r = new Roads(area);
		Path f = file(area);
		try { if (Files.exists(f)) r.read(Files.readString(f)); }
		catch (Exception e) {                                                                        // never write over a file that could not be read
			ChartMod.LOG.warn("Couldn't read the roads of {}", area, e);
			try { Files.copy(f, f.resolveSibling(f.getFileName() + ".broken"), StandardCopyOption.REPLACE_EXISTING); } catch (Exception x) { ChartMod.LOG.warn("Couldn't keep a copy either", x); }
		}
		return r;
	}
	boolean save() {
		Path f = file(area), tmp = f.resolveSibling(f.getFileName() + ".new");
		try { Files.createDirectories(folder()); Files.writeString(tmp, text()); Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING); return true; }
		catch (Exception e) { ChartMod.LOG.warn("Couldn't save the roads of {}", area, e); return false; }
	}
}
