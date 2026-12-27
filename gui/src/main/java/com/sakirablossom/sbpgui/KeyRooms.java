/*
 * Skyblock Progression GUI. Copyright (C) 2026 SakiraBlossom.
 * Free software under the GNU General Public License, version 3; see the file LICENSE.
 */
package com.sakirablossom.sbpgui;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

/**
 * Which rooms of a dungeon can drop the key your team needs next, told from Hypixel's own map alone.
 * <p>
 * The key for a locked door drops in the room that touches it, on the side you come from. The fairy room has no mobs and is entered
 * without a key: when the locked door is there, its key comes from one of the rooms connected to the fairy room.
 * <p>
 * A room is made of one to four squares of the map; a square is written as column and row in the map's grid (see cell).
 * This class knows nothing of the game, so it can be tested with a drawn map.
 */
final class KeyRooms {
	private static final int WHITE = 34, GREEN = 30;
	private final byte[] c;
	private final int size, pitch, phaseX, phaseY;

	/** c: the 128 x 128 colors of the map. size: how wide a room is on it. phaseX, phaseY: where the grid starts. */
	KeyRooms(byte[] c, int size, int phaseX, int phaseY) { this.c = c; this.size = size; this.pitch = size + 4; this.phaseX = phaseX; this.phaseY = phaseY; }

	static int cell(int i, int j) { return i << 8 | j; }

	private int color(int x, int y) { return x < 0 || y < 0 || x > 127 || y > 127 ? 0 : c[x + y * 128] & 255; }
	/** The color of a square, read at its corner: check marks and signs stand in the middle. */
	private int room(int i, int j) { return i < 0 || j < 0 || phaseX + i * pitch + size > 128 || phaseY + j * pitch + size > 128 ? 0 : color(phaseX + i * pitch, phaseY + j * pitch); }
	/** Somebody of your team has been in it. */
	private static boolean known(int color) { return color != 0 && color != MapArt.UNKNOWN && color != MapArt.BLOOD; }

	/** Every square of the room this square belongs to: two squares are one room when the map has no gap between them. */
	private Set<Integer> whole(int i, int j) {
		int own = room(i, j);
		Set<Integer> out = new HashSet<>();
		if (own == 0) return out;
		ArrayDeque<int[]> open = new ArrayDeque<>();
		out.add(cell(i, j));
		open.add(new int[]{i, j});
		while (!open.isEmpty()) {
			int[] k = open.poll();
			int x = phaseX + k[0] * pitch, y = phaseY + k[1] * pitch;
			// a doorway is in the middle of a side; where two squares are one room, the corner of the gap is filled too
			int[][] next = {{k[0] - 1, k[1], x - 1, y}, {k[0] + 1, k[1], x + size, y}, {k[0], k[1] - 1, x, y - 1}, {k[0], k[1] + 1, x, y + size}};
			for (int[] n : next) if (color(n[2], n[3]) == own && room(n[0], n[1]) == own && out.add(cell(n[0], n[1]))) open.add(new int[]{n[0], n[1]});
		}
		return out;
	}

	/** Hypixel drew a check mark in this room: all of its mobs are dead. */
	private boolean cleared(Set<Integer> cells) {
		for (int k : cells) {
			int i = k >> 8, j = k & 255, own = room(i, j);
			for (int y = 0; y < pitch; y++) for (int x = 0; x < pitch; x++) {
				int here = color(phaseX + i * pitch + x, phaseY + j * pitch + y);
				if (x < size && y < size && (here == WHITE || here == GREEN && own != GREEN)) return true;
				// in a big room the mark stands in the gap between its squares
				if (cells.size() > 1 && (x >= size || y >= size) && here == WHITE && (x < size ? cells.contains(cell(i, j + 1)) : y < size ? cells.contains(cell(i + 1, j)) : cells.contains(cell(i + 1, j + 1)))) return true;
			}
		}
		return false;
	}

	/** Every square of a cleared room. */
	Set<Integer> cleared() {
		Set<Integer> out = new HashSet<>(), seen = new HashSet<>();
		for (int j = 0; j < 8; j++) for (int i = 0; i < 8; i++) {
			if (!known(room(i, j)) || seen.contains(cell(i, j))) continue;
			Set<Integer> r = whole(i, j);
			seen.addAll(r);
			if (cleared(r)) out.addAll(r);
		}
		return out;
	}

	/**
	 * Every square of a room that can drop the next key.
	 * openDoors: the wither doors that are open although the map still shows them black, each as x and y of the middle of its doorway on the map.
	 * wither, blood: no key of this sort is needed right now, because the team has it already or the door is open.
	 */
	Set<Integer> find(Set<Long> openDoors, boolean wither, boolean blood) {
		Set<Integer> out = new HashSet<>();
		for (int j = 0; j < 8; j++) for (int i = 0; i < 8; i++) for (int dir = 0; dir < 2; dir++) {
			int door = door(i, j, dir, openDoors);
			if (door == MapArt.WITHER ? wither : door != MapArt.BLOOD || blood) continue;
			int i2 = dir == 0 ? i + 1 : i, j2 = dir == 0 ? j : j + 1;
			boolean here = known(room(i, j)), there = known(room(i2, j2));
			if (here == there) continue;                       // rooms on both sides are known: somebody went through
			int ri = here ? i : i2, rj = here ? j : j2;
			if (room(ri, rj) != MapArt.FAIRY) { add(out, ri, rj); continue; }
			for (int k : whole(ri, rj)) {
				int a = k >> 8, b = k & 255;
				if (joined(a, b, 0, openDoors)) add(out, a + 1, b);
				if (joined(a, b, 1, openDoors)) add(out, a, b + 1);
				if (a > 0 && joined(a - 1, b, 0, openDoors)) add(out, a - 1, b);
				if (b > 0 && joined(a, b - 1, 1, openDoors)) add(out, a, b - 1);
			}
		}
		return out;
	}

	/** The color of the doorway to the east (0) or south (1) of a square; an open wither door counts as an ordinary one. */
	private int door(int i, int j, int dir, Set<Long> openDoors) {
		int x = phaseX + i * pitch, y = phaseY + j * pitch, mx = dir == 0 ? x + size + 1 : x + size / 2, my = dir == 0 ? y + size / 2 : y + size + 1, col = color(mx, my);
		return col == MapArt.WITHER && openDoors.contains((long) mx << 32 | my) ? MapArt.ROOM : col;
	}
	private boolean joined(int i, int j, int dir, Set<Long> openDoors) { int d = door(i, j, dir, openDoors); return d != 0 && d != MapArt.WITHER && d != MapArt.BLOOD && d != MapArt.UNKNOWN; }

	private void add(Set<Integer> out, int i, int j) {
		int own = room(i, j);
		if (!known(own) || own == MapArt.ENTRANCE || own == MapArt.FAIRY || own == MapArt.PUZZLE || own == MapArt.TRAP || out.contains(cell(i, j))) return;
		Set<Integer> r = whole(i, j);
		if (!cleared(r)) out.addAll(r);
	}
}
