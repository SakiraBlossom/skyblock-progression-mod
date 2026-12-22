package com.sakirablossom.sbpgui;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Draws Hypixel's dungeon map again, four times as fine, from what its picture says: which squares are rooms and of what kind,
 * which rooms belong together, where the doors between them are, which doors are still locked (the black wither doors and the
 * red blood door), and which rooms nobody has been in yet (Hypixel's grey squares).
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
	 * palette: the real color for each of the map's color numbers. Returns false when no room was found (then nothing was drawn).
	 */
	boolean draw(byte[] colors, int size, int phaseX, int phaseY, int[] palette) {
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
		int thick = size * K * 3 / 8;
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
					int cx = (dir == 0 ? gx + 2 : x + size / 2) * K, cy = (dir == 0 ? y + size / 2 : gy + 2) * K, along = 2 * K + 2, across = thick / 2;
					doors.add(dir == 0 ? new int[]{cx - along, cy - across, cx + along, cy - across + thick, kind, mid, 1} : new int[]{cx - across, cy - along, cx - across + thick, cy + along, kind, mid, 0});
					if (kind == 'L' || kind == 'B') marks.add(new Mark(cx / (float) K, cy / (float) K, kind));
				}
			}
		}
		// the middle of a room that is two by two (Hypixel's check mark sits right there, so the picture itself can't be asked)
		for (int j = 0; j + 1 < rows; j++) for (int i = 0; i + 1 < cols; i++) {
			int n = i + j * cols, x = phaseX + i * pitch, y = phaseY + j * pitch;
			if (joinRight[n] && joinRight[n + cols] && joinDown[n] && joinDown[n + 1]) own(x + size, y + size, x + size + 4, y + size + 4, base[n]);
		}

		// rooms: Hypixel's own color with a dark edge, lit from the top left; rooms nobody has seen are a dim plate with a dotted edge
		for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
			int o = owner[x + y * S];
			if (o == 0) continue;
			boolean edge = false;
			for (int dy = -1; dy <= 1 && !edge; dy++) for (int dx = -1; dx <= 1; dx++) if (own(x + dx, y + dy) != o) { edge = true; break; }
			int fill = palette[o] | 0xFF000000;
			if (o == UNKNOWN) { argb[x + y * S] = edge ? ((x + y) / 3 % 2 == 0 ? 0xFFA9A9B8 : 0x8023232C) : 0x8023232C; continue; }
			if (edge) argb[x + y * S] = shade(fill, -.5f);
			else if (own(x, y - 2) != o || own(x - 2, y) != o) argb[x + y * S] = shade(fill, .25f);
			else if (own(x, y + 2) != o || own(x + 2, y) != o) argb[x + y * S] = shade(fill, -.2f);
			else argb[x + y * S] = fill;
		}

		// doors: a short bridge between two rooms. Open ones in the color Hypixel gives them, locked ones dark like iron (wither) or dark red (blood),
		// and one that leads to a room nobody has seen yet is dim and dotted like that room.
		for (int[] d : doors) {
			char kind = (char) d[4];
			boolean wide = d[6] == 1;
			int fill = kind == 'L' ? 0xFF1A1A21 : kind == 'B' ? 0xFF7C1014 : kind == 'U' ? 0x8023232C : palette[d[5]] | 0xFF000000;
			int rail = kind == 'L' ? 0xFF5A5A6C : kind == 'B' ? 0xFF2B0507 : kind == 'U' ? 0xFFA9A9B8 : shade(fill, -.5f), lit = kind == 'L' ? 0xFF2A2A34 : kind == 'B' ? 0xFFA3181D : kind == 'U' ? fill : shade(fill, .2f);
			for (int y = Math.max(0, d[1]); y < Math.min(S, d[3]); y++) for (int x = Math.max(0, d[0]); x < Math.min(S, d[2]); x++) {
				int side = wide ? Math.min(y - d[1], d[3] - 1 - y) : Math.min(x - d[0], d[2] - 1 - x), run = wide ? x : y;
				int col = side == 0 ? (kind == 'U' && run / 3 % 2 == 1 ? fill : rail) : side == 1 && (wide ? y - d[1] == 1 : x - d[0] == 1) ? lit : fill;
				if ((kind == 'L' || kind == 'B') && side > 1 && run % 6 == 0) col = rail;             // bars across a locked door
				argb[x + y * S] = col;
			}
		}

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

	private int own(int x, int y) { return x < 0 || y < 0 || x >= S || y >= S ? 0 : owner[x + y * S]; }
}
