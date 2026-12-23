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
 * Ink: like a map drawn by hand on parchment: a dark ink line that wobbles and changes its width, a thin wash of watercolor that
 * pools at the edges, hatching on the shadow side, corridors as two ink lines, locked doors scribbled over.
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

	/**
	 * A small sign on the map, at a place in Hypixel's map pixels: '?' not discovered, 'L' locked wither door, 'B' the blood door, 'W' cleared, 'G' all secrets found, 'X' failed.
	 * room: which room it is in (the same number for every square of one room), or -1 for a door.
	 */
	record Mark(float x, float y, char kind, int room) {}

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

	private int[] root, base;
	private int cols, rows, pitch, startX, startY;
	private int find(int i) { while (root[i] != i) i = root[i] = root[root[i]]; return i; }

	/** Which room a place on Hypixel's map lies in, as of the last drawing: the same number for every square of one room, or -1 where there is none. */
	int roomAt(float x, float y) {
		if (root == null || pitch == 0 || x < startX || y < startY) return -1;
		int i = (int) ((x - startX) / pitch), j = (int) ((y - startY) / pitch);
		return i >= cols || j >= rows || base[i + j * cols] == 0 ? -1 : find(i + j * cols);
	}

	/**
	 * colors: the 128 x 128 picture of the map. size: how wide a room is on it (16 or 18). phaseX, phaseY: where the grid of rooms starts.
	 * look: STONE or INK. Returns false when no room was found (then nothing was drawn).
	 */
	boolean draw(byte[] colors, int size, int phaseX, int phaseY, int look) {
		c = colors;
		Arrays.fill(argb, 0); Arrays.fill(owner, 0); marks.clear();
		root = null;
		if (size < 8) return false;
		int pitch = size + 4, cols = 0, rows = 0;
		while (phaseX + cols * pitch + size <= 128) cols++;
		while (phaseY + rows * pitch + size <= 128) rows++;
		if (cols == 0 || rows == 0) return false;
		int[] base = new int[cols * rows];
		this.base = base; this.cols = cols; this.rows = rows; this.pitch = pitch; startX = phaseX; startY = phaseY;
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
					int thickness = look == STONE ? 24 : 10, along = 2 * K + 5, across = thickness / 2;
					doors.add(dir == 0 ? new int[]{cx - along, cy - across, cx + along, cy - across + thickness, kind, mid, 1, a, b} : new int[]{cx - across, cy - along, cx - across + thickness, cy + along, kind, mid, 0, a, b});
					if (kind == 'L' || kind == 'B') marks.add(new Mark(cx / (float) K, cy / (float) K, kind, -1));
				}
			}
		}
		// the middle of a room that is two by two (Hypixel's check mark sits right there, so the picture itself can't be asked)
		for (int j = 0; j + 1 < rows; j++) for (int i = 0; i + 1 < cols; i++) {
			int n = i + j * cols, x = phaseX + i * pitch, y = phaseY + j * pitch;
			if (joinRight[n] && joinRight[n + cols] && joinDown[n] && joinDown[n + 1]) own(x + size, y + size, x + size + 4, y + size + 4, base[n]);
		}

		if (look == INK) round(3);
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
		for (int r = 0; r < seen.length; r++) {
			int[] s = seen[r];
			int best = s[0] >= s[3] && s[0] >= s[6] ? 0 : s[3] >= s[6] ? 1 : 2, n = s[best * 3];
			if (n >= 3) marks.add(new Mark(s[best * 3 + 1] / (float) n + .5f, s[best * 3 + 2] / (float) n + .5f, "WGX".charAt(best), r));
		}
		for (int j = 0; j < rows; j++) for (int i = 0; i < cols; i++) if (base[i + j * cols] == UNKNOWN) marks.add(new Mark(phaseX + i * pitch + size / 2f, phaseY + j * pitch + size / 2f, '?', find(i + j * cols)));
		// every kind of room that is not an ordinary one gets the picture of its kind: entrance, puzzle, trap, mini-boss, fairy, blood
		for (int j = 0; j < rows; j++) for (int i = 0; i < cols; i++) {
			int kind = base[i + j * cols];
			char c = kind == ENTRANCE ? 'e' : kind == PUZZLE ? 'p' : kind == TRAP ? 't' : kind == MINIBOSS ? 'm' : kind == FAIRY ? 'f' : kind == BLOOD ? 'b' : 0;
			if (c != 0) marks.add(new Mark(phaseX + i * pitch + size / 2f, phaseY + j * pitch + size / 2f, c, find(i + j * cols)));
		}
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

	/** Our own colors for the kinds of rooms: the hues Hypixel uses, a little softer. Only the ordinary rooms are grey stone and not brown, so that the special ones stand out. */
	private static int tint(int o) {
		return switch (o) { case ENTRANCE -> 0xFF3FA34D; case ROOM -> 0xFF8D8F9A; case PUZZLE -> 0xFF9B5DE5; case TRAP -> 0xFFE8873A; case MINIBOSS -> 0xFFE9C64A; case FAIRY -> 0xFFF08FB6; case BLOOD -> 0xFFC8323A; default -> 0xFF414148; };
	}

	/** A number from 0 to 1 that is always the same for the same place: the unevenness of a hand and of paper. */
	private static float grain(int x, int y) {
		int h = x * 374761393 + y * 668265263;
		h = (h ^ h >>> 13) * 1274126177;
		return ((h ^ h >>> 16) & 0xFFFF) / 65535f;
	}
	/** The same, but changing slowly from place to place (in patches about that many dots wide). */
	private static float drift(int x, int y, int patch) {
		int gx = Math.floorDiv(x, patch), gy = Math.floorDiv(y, patch);
		float fx = (x - gx * patch) / (float) patch, fy = (y - gy * patch) / (float) patch;
		fx = fx * fx * (3 - 2 * fx); fy = fy * fy * (3 - 2 * fy);
		float top = grain(gx, gy) + (grain(gx + 1, gy) - grain(gx, gy)) * fx, low = grain(gx, gy + 1) + (grain(gx + 1, gy + 1) - grain(gx, gy + 1)) * fx;
		return top + (low - top) * fy;
	}
	private static int blend(int a, int b, float t) {
		t = Math.clamp(t, 0f, 1f);
		int r = Math.round((a >> 16 & 255) + ((b >> 16 & 255) - (a >> 16 & 255)) * t), g = Math.round((a >> 8 & 255) + ((b >> 8 & 255) - (a >> 8 & 255)) * t), bl = Math.round((a & 255) + ((b & 255) - (a & 255)) * t);
		return 0xFF000000 | r << 16 | g << 8 | bl;
	}
	private static final int PAPER = 0xFFE2D2AE, INK_DARK = 0xFF2A1C12, INK_DRY = 0xFF5A4330;

	private void rooms(int look) {
		for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
			int o = owner[x + y * S], d = dist[x + y * S], col;
			if (o == 0) continue;
			if (look == INK) { argb[x + y * S] = inked(x, y, o, d); continue; }
			if (o == UNKNOWN) {                                        // nobody has been here: a dim plate with a dotted edge
				argb[x + y * S] = d == 1 ? ((x + y) / 3 % 2 == 0 ? 0xFFA9A9B8 : 0x8023232C) : 0x8023232C;
				continue;
			}
			int fill = tint(o);                                        // stone: a dark wall, a bevel lit from the top left, a floor of flagstones
			boolean lit = own(x, y - 4) != o || own(x - 4, y) != o, joint = y % 16 == 3 || (y / 16 % 2 == 0 ? x % 16 == 3 : x % 16 == 11);
			col = d <= 2 ? shade(fill, -.62f) : d <= 4 ? (lit ? shade(fill, .34f) : shade(fill, -.34f)) : joint ? shade(fill, -.15f) : fill;
			argb[x + y * S] = col;
		}
	}

	/** One dot of a room drawn by hand in ink and watercolor. */
	private int inked(int x, int y, int o, int d) {
		float in = d - drift(x, y, 9) * 2.2f;                         // the hand strays a little from the straight edge
		if (in <= 0) return 0;
		float line = 2f + drift(x + 77, y + 31, 13) * 1.8f;           // and the line is not the same width everywhere
		if (o == UNKNOWN) return in <= 1.6f && (x + y) / 4 % 2 == 0 ? 0xFFA79C88 : 0x24181820;      // nobody has been here: only pencilled in
		if (in <= line) return grain(x / 2, y / 2) > .86f ? INK_DRY : INK_DARK;
		int k = (int) line + 7;
		boolean lit = own(x, y - k) != o || own(x - k, y) != o, shadow = own(x, y + k) != o || own(x + k, y) != o;
		float wash = .50f + drift(x + 5, y + 9, 17) * .22f + (in < line + 4 ? .16f : 0) - (lit && !shadow ? .20f : 0);       // watercolor: blotchy, pooling at the line, thin where the light falls
		int col = blend(PAPER, tint(o), wash);
		col = blend(col, 0xFF000000, (grain(x, y) - .5f) * .05f + .025f);                                                         // paper grain
		if (shadow && !lit && in < line + 8 && (x + y) % 5 == 0 && drift(x, y, 6) > .3f) col = blend(col, INK_DARK, .55f);       // hatching on the shadow side
		return col;
	}

	private void door(int look, int[] d) {
		char kind = (char) d[4];
		boolean wide = d[6] == 1, gate = kind == 'L' || kind == 'B';
		int len = wide ? d[2] - d[0] : d[3] - d[1], th = wide ? d[3] - d[1] : d[2] - d[0];
		int iron = kind == 'B' ? 0xFF5C0C10 : 0xFF24242C, bar = kind == 'B' ? 0xFFA8262C : 0xFF6C6C80, floor = shade(tint(ROOM), .24f);
		for (int y = Math.max(0, d[1]); y < Math.min(S, d[3]); y++) for (int x = Math.max(0, d[0]); x < Math.min(S, d[2]); x++) {
			int a = wide ? y - d[1] : x - d[0], side = Math.min(a, th - 1 - a), run = wide ? x - d[0] : y - d[1], col;
			boolean dash = run / 3 % 2 == 0;
			if (look == STONE) {                                       // a doorway through the wall: the rooms' own brick floor between two low walls; a locked one is a gate of bars; one to an unseen room is dim and dotted
				if (kind == 'U') col = side < 2 ? (dash ? 0xFFA9A9B8 : 0x8023232C) : 0x8023232C;
				else if (side < 2) col = shade(tint(ROOM), -.62f);
				else if (gate) col = run % 4 < 2 ? bar : iron;
				else {                                                  // the same stone as the rooms: their brick floor runs straight through, between walls lit like theirs
					int fill = tint(ROOM);
					boolean joint = y % 16 == 3 || (y / 16 % 2 == 0 ? x % 16 == 3 : x % 16 == 11);
					col = side < 4 ? (a < th / 2 ? shade(fill, .34f) : shade(fill, -.34f)) : joint ? shade(fill, -.15f) : fill;
				}
			} else {                                                   // a corridor as two ink lines on paper; a locked one is scribbled over (red wash for the blood door); one to an unseen room is only pencil dashes
				if (kind == 'U') { if (side < 2 && run / 4 % 2 == 0) argb[x + y * S] = 0xFFA79C88; continue; }
				float edge = 1.4f + drift(x + 13, y + 57, 7) * 1.2f;
				if (side < edge) col = grain(x / 2, y / 2) > .86f ? INK_DRY : INK_DARK;
				else {
					col = blend(PAPER, kind == 'B' ? tint(BLOOD) : kind == 'L' ? 0xFF6E6A78 : tint(ROOM), kind == 'N' ? .16f : .55f);
					if (gate && ((run + a) % 4 == 0 || (run - a + 64) % 4 == 0)) col = blend(col, INK_DARK, .8f);
				}
			}
			argb[x + y * S] = col;
		}
	}

	private int own(int x, int y) { return x < 0 || y < 0 || x >= S || y >= S ? 0 : owner[x + y * S]; }
}
