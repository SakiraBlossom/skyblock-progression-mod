package com.sakirablossom.sbpgui;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Draws Hypixel's dungeon map again, four times as fine, from what its picture says: which squares are rooms and of what kind,
 * which rooms belong together, where the doors between them are, which doors are still locked (the black wither doors and the
 * red blood door), and which rooms nobody has been in yet (Hypixel's grey squares).
 * <p>
 * There are two looks. Stone: brick floors, raised walls lit from the top left, doorways through the walls, locked doors as a gate of bars.
 * Ink: flat colors, cut corners, a thick outline, thin paths between the rooms.
 * <p>
 * It only reads the picture of the map item Hypixel gives you. Nothing is added that the picture doesn't show.
 * The small signs on top (question mark, lock, check mark) are not painted in here: the map can turn, and they must stay upright,
 * so they are handed back as a list of places.
 * <p>
 * This class knows nothing of the game, so it can be tried out on its own.
 */
final class MapArt {
	/** Screen dots per pixel of Hypixel's map, and the width of the finished picture. */
	static final int K = 4, S = 128 * K;
	/** The two looks. */
	static final int STONE = 0, INK = 1;
	/** The colors Hypixel's map uses (as its color numbers). */
	static final int ENTRANCE = 30, ROOM = 63, PUZZLE = 66, TRAP = 62, MINIBOSS = 74, FAIRY = 82, BLOOD = 18, UNKNOWN = 85, WITHER = 119, WHITE = 34;

	/** A small sign on the map, at a place in Hypixel's map pixels: '?' not discovered, 'L' locked wither door, 'B' the blood door, 'W' cleared, 'G' all secrets found, 'X' failed. */
	record Mark(float x, float y, char kind) {}

	final int[] argb = new int[S * S];
	final List<Mark> marks = new ArrayList<>();
	private final int[] owner = new int[S * S];
	private byte[] c;

	private int at(int x, int y) { return x < 0 || y < 0 || x >= 128 || y >= 128 ? 0 : c[x + y * 128] & 255; }

	private static boolean room(int color) {
		return color == ENTRANCE || color == ROOM || color == PUZZLE || color == TRAP || color == MINIBOSS || color == FAIRY || color == BLOOD || color == UNKNOWN;
	}

	private void own(int x0, int y0, int x1, int y1, int color) {
		for (int y = Math.max(0, y0 * K); y < Math.min(S, y1 * K); y++) Arrays.fill(owner, y * S + Math.max(0, x0 * K), y * S + Math.min(S, x1 * K), color);
	}

	private static int shade(int rgb, float by) {           // by < 0 darker, by > 0 lighter
		int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255, to = by < 0 ? 0 : 255;
		float k = Math.abs(by);
		return 0xFF000000 | Math.round(r + (to - r) * k) << 16 | Math.round(g + (to - g) * k) << 8 | Math.round(b + (to - b) * k);
	}

	private int[] root;
	private int find(int i) { while (root[i] != i) i = root[i] = root[root[i]]; return i; }

	/**
	 * colors: the 128 x 128 picture of the map. size: how wide a room is on it (16 or 18). phaseX, phaseY: where the grid of rooms starts.
	 * look: STONE or INK. Returns false when no room was found (then nothing was drawn).
	 */
	boolean draw(byte[] colors, int size, int phaseX, int phaseY, int look) {
		c = colors;
		Arrays.fill(argb, 0); Arrays.fill(owner, 0); marks.clear();
		if (size < 8) return false;
		int pitch = size + 4, cols = 0, rows = 0;
		while (phaseX + cols * pitch + size <= 128) cols++;
		while (phaseY + rows * pitch + size <= 128) rows++;
		if (cols == 0 || rows == 0) return false;
		int[] base = new int[cols * rows];
		root = new int[cols * rows];
		boolean any = false;
		for (int j = 0; j < rows; j++) for (int i = 0; i < cols; i++) {
			int x = phaseX + i * pitch, y = phaseY + j * pitch, col = at(x, y), n = i + j * cols;
			root[n] = n;
			if (!room(col)) continue;
			base[n] = col; any = true;
			own(x, y, x + size, y + size, col);
		}
		if (!any) return false;

		// rooms that belong together (Hypixel fills the gap between them), and the doors in the other gaps
		List<int[]> doors = new ArrayList<>();                       // x0, y0, x1, y1 in dots, kind, color, 1 if it runs left-right
		boolean[] joinRight = new boolean[cols * rows], joinDown = new boolean[cols * rows];
		for (int j = 0; j < rows; j++) for (int i = 0; i < cols; i++) {
			int x = phaseX + i * pitch, y = phaseY + j * pitch, n = i + j * cols, a = base[n];
			for (int dir = 0; dir < 2; dir++) {
				if (dir == 0 ? i + 1 >= cols : j + 1 >= rows) continue;
				int m = dir == 0 ? n + 1 : n + cols, b = base[m];
				int gx = dir == 0 ? x + size : x, gy = dir == 0 ? y : y + size;                 // top left of the gap
				int mid = dir == 0 ? at(gx + 1, y + size / 2) : at(x + size / 2, gy + 1);
				// One room over both squares? Then Hypixel filled the whole gap, not just a door in its middle. Its check mark may lie over a part of the gap,
				// so four places near the two ends are looked at: none may be empty, and at least two must have the room's color.
				int same = 0, empty = 0;
				for (int off : new int[]{1, 3, size - 4, size - 2}) { int p = dir == 0 ? at(gx + 1, y + off) : at(x + off, gy + 1); if (p == 0) empty++; else if (p == a) same++; }
				if (a != 0 && a == b && empty == 0 && same >= 2) {
					own(gx, gy, dir == 0 ? gx + 4 : gx + size, dir == 0 ? gy + size : gy + 4, a);
					root[find(n)] = find(m);
					if (dir == 0) joinRight[n] = true; else joinDown[n] = true;
				} else if (mid != 0 && (a != 0 || b != 0)) {
					char kind = mid == WITHER ? 'L' : mid == BLOOD ? 'B' : mid == UNKNOWN || a == UNKNOWN || b == UNKNOWN || a == 0 || b == 0 ? 'U' : 'N';
					int cx = (dir == 0 ? gx + 2 : x + size / 2) * K, cy = (dir == 0 ? y + size / 2 : gy + 2) * K;
					int thickness = look == STONE ? 20 : 10, along = 2 * K + 5, across = thickness / 2;
					doors.add(dir == 0 ? new int[]{cx - along, cy - across, cx + along, cy - across + thickness, kind, mid, 1, a, b} : new int[]{cx - across, cy - along, cx - across + thickness, cy + along, kind, mid, 0, a, b});
					if (kind == 'L' || kind == 'B') marks.add(new Mark(cx / (float) K, cy / (float) K, kind));
				}
			}
		}
		// the middle of a room that is two by two (Hypixel's check mark sits right there, so the picture itself can't be asked)
		for (int j = 0; j + 1 < rows; j++) for (int i = 0; i + 1 < cols; i++) {
			int n = i + j * cols, x = phaseX + i * pitch, y = phaseY + j * pitch;
			if (joinRight[n] && joinRight[n + cols] && joinDown[n] && joinDown[n + 1]) own(x + size, y + size, x + size + 4, y + size + 4, base[n]);
		}

		if (look == INK) round(5);
		distances();
		if (look == STONE) { rooms(look); for (int[] d : doors) door(look, d); }             // a doorway cuts through the wall
		else { for (int[] d : doors) door(look, d); rooms(look); }                            // a path ends under the room's outline

		// what Hypixel has drawn into the rooms: a white check (cleared), a green one (all secrets found) or a red cross (failed)
		int[][] seen = new int[cols * rows][9];                      // for each room: how many, sum of x, sum of y; for white, green, red
		for (int y = 0; y < 128; y++) for (int x = 0; x < 128; x++) {
			int o = owner[x * K + y * K * S], p = at(x, y);
			if (o == 0 || o == UNKNOWN || p == o) continue;
			int kind = p == WHITE ? 0 : p == ENTRANCE ? 1 : p == BLOOD ? 2 : -1;
			if (kind < 0) continue;
			int i = Math.clamp((x - phaseX) / pitch, 0, cols - 1), j = Math.clamp((y - phaseY) / pitch, 0, rows - 1), r = find(i + j * cols);
			seen[r][kind * 3]++; seen[r][kind * 3 + 1] += x; seen[r][kind * 3 + 2] += y;
		}
		for (int[] s : seen) {
			int best = s[0] >= s[3] && s[0] >= s[6] ? 0 : s[3] >= s[6] ? 1 : 2, n = s[best * 3];
			if (n >= 3) marks.add(new Mark(s[best * 3 + 1] / (float) n + .5f, s[best * 3 + 2] / (float) n + .5f, "WGX".charAt(best)));
		}
		for (int j = 0; j < rows; j++) for (int i = 0; i < cols; i++) if (base[i + j * cols] == UNKNOWN) marks.add(new Mark(phaseX + i * pitch + size / 2f, phaseY + j * pitch + size / 2f, '?'));
		return true;
	}

	private final int[] dist = new int[S * S];

	/** For every dot of a room: how many steps it is from the room's edge (1 at the edge). */
	private void distances() {
		for (int i = 0; i < S * S; i++) dist[i] = owner[i] == 0 ? 0 : 99;
		for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) { int i = x + y * S; if (dist[i] != 0) dist[i] = Math.min(dist[i], Math.min(x > 0 ? dist[i - 1] : 0, y > 0 ? dist[i - S] : 0) + 1); }
		for (int y = S - 1; y >= 0; y--) for (int x = S - 1; x >= 0; x--) { int i = x + y * S; if (dist[i] != 0) dist[i] = Math.min(dist[i], Math.min(x < S - 1 ? dist[i + 1] : 0, y < S - 1 ? dist[i + S] : 0) + 1); }
	}

	/** Cuts the corners of every room: what is left is what a corner piece of that size can reach from the inside. */
	private void round(int r) {
		distances();
		int[] in = new int[S * S];
		for (int i = 0; i < S * S; i++) in[i] = dist[i] > r ? 0 : 99;
		for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) { int i = x + y * S; if (in[i] != 0) in[i] = Math.min(in[i], Math.min(x > 0 ? in[i - 1] : 99, y > 0 ? in[i - S] : 99) + 1); }
		for (int y = S - 1; y >= 0; y--) for (int x = S - 1; x >= 0; x--) { int i = x + y * S; if (in[i] != 0) in[i] = Math.min(in[i], Math.min(x < S - 1 ? in[i + 1] : 99, y < S - 1 ? in[i + S] : 99) + 1); }
		for (int i = 0; i < S * S; i++) if (in[i] > r) owner[i] = 0;
	}

	/** Our own colors for the kinds of rooms: the same hues Hypixel uses, a little softer. */
	private static int tint(int o) {
		return switch (o) { case ENTRANCE -> 0xFF3FA34D; case ROOM -> 0xFF8A5A32; case PUZZLE -> 0xFF9B5DE5; case TRAP -> 0xFFE8873A; case MINIBOSS -> 0xFFE9C64A; case FAIRY -> 0xFFF08FB6; case BLOOD -> 0xFFC8323A; default -> 0xFF414148; };
	}

	private void rooms(int look) {
		for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
			int o = owner[x + y * S], d = dist[x + y * S], col;
			if (o == 0) continue;
			if (o == UNKNOWN) {                                        // nobody has been here: a dim plate with a dotted edge
				boolean dash = (x + y) / 3 % 2 == 0;
				argb[x + y * S] = look == INK ? (d <= 2 ? (dash ? 0xFFB9B4C6 : 0) : 0x30181820) : d == 1 ? (dash ? 0xFFA9A9B8 : 0x8023232C) : 0x8023232C;
				continue;
			}
			int fill = tint(o);
			if (look == STONE) {                                       // a dark wall, a bevel lit from the top left, a floor of flagstones
				boolean lit = own(x, y - 4) != o || own(x - 4, y) != o, joint = y % 16 == 3 || (y / 16 % 2 == 0 ? x % 16 == 3 : x % 16 == 11);
				col = d <= 2 ? shade(fill, -.62f) : d <= 4 ? (lit ? shade(fill, .34f) : shade(fill, -.34f)) : joint ? shade(fill, -.15f) : fill;
			} else col = d <= 3 ? shade(fill, -.58f) : d == 4 && own(x, y - 4) != o ? shade(fill, .28f) : fill;      // flat, a thick outline in the room's own dark tone, a light line under the top edge
			argb[x + y * S] = col;
		}
	}

	private void door(int look, int[] d) {
		char kind = (char) d[4];
		boolean wide = d[6] == 1, gate = kind == 'L' || kind == 'B';
		int len = wide ? d[2] - d[0] : d[3] - d[1], th = wide ? d[3] - d[1] : d[2] - d[0];
		int iron = kind == 'B' ? 0xFF5C0C10 : 0xFF24242C, bar = kind == 'B' ? 0xFFA8262C : 0xFF6C6C80, floor = shade(tint(ROOM), .24f);
		for (int y = Math.max(0, d[1]); y < Math.min(S, d[3]); y++) for (int x = Math.max(0, d[0]); x < Math.min(S, d[2]); x++) {
			int a = wide ? y - d[1] : x - d[0], side = Math.min(a, th - 1 - a), run = wide ? x - d[0] : y - d[1], col;
			boolean dash = run / 3 % 2 == 0;
			if (look == STONE) {                                       // a doorway through the wall: stone floor, dark jambs; a locked one is a gate of bars; one to an unseen room is dim and dotted
				if (kind == 'U') col = side < 2 ? (dash ? 0xFFA9A9B8 : 0x8023232C) : 0x8023232C;
				else if (side < 2) col = shade(tint(ROOM), -.62f);
				else if (gate) col = run % 4 < 2 ? bar : iron;
				else col = run == 4 || run == len - 5 ? shade(floor, -.28f) : side == 2 && a < th / 2 ? shade(floor, .2f) : floor;
			} else {                                                   // a thin path in ink; a locked one is dark iron or dark red; one to an unseen room is only dots
				if (kind == 'U') { if (side < 2 && dash) argb[x + y * S] = 0xFFB9B4C6; continue; }
				col = side < 2 ? 0xFF2A2230 : gate ? (kind == 'B' ? 0xFF8E1B22 : 0xFF4A4A5A) : 0xFFE0C9A0;
			}
			argb[x + y * S] = col;
		}
	}

	private int own(int x, int y) { return x < 0 || y < 0 || x >= S || y >= S ? 0 : owner[x + y * S]; }
}
