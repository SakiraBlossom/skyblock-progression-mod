package com.sakirablossom.sbpgui;

import java.util.ArrayList;
import java.util.List;

/**
 * The pictures of the finders' markers: a small dark plate with a colored frame, our own little picture of the thing on it
 * (a flame, a mushroom, a bug, a flower, a glowing drop), and an arrow under it that points down at the thing.
 * Each picture is 13 dots wide and 19 high, the arrow's tip at the bottom middle.
 * <p>
 * This class knows nothing of the game, so the pictures can be looked at on their own.
 */
final class MarkerArt {
	private MarkerArt() {}

	static final int BLAZE = 0, BLAZE_AFTER = 1, MUSHROOM = 2, BUG = 3, LILAC = 4, LUMIE = 5, KINDS = 6;
	static final int W = 13, H = 19;
	/** The color of each kind's frame and arrow. */
	static final int[] FRAME = {0xFF57E05A, 0xFFE9E6F0, 0xFFFFE14A, 0xFF7CF0A0, 0xFFE08CFF, 0xFF5CE1E6};

	/** F: the frame in the kind's color. D: the dark plate. d: the dark edge of the arrow. */
	private static final String[] FRAME_ROWS = {
		"..FFFFFFFFF..", ".FDDDDDDDDDF.", "FDDDDDDDDDDDF", "FDDDDDDDDDDDF", "FDDDDDDDDDDDF", "FDDDDDDDDDDDF", "FDDDDDDDDDDDF", "FDDDDDDDDDDDF", "FDDDDDDDDDDDF",
		"FDDDDDDDDDDDF", "FDDDDDDDDDDDF", ".FDDDDDDDDDF.", "..FFFFFFFFF..",
		"..ddddddddd..", "..dFFFFFFFd..", "...dFFFFFd...", "....dFFFd....", ".....dFd.....", "......d......"};

	/** Nine by nine dots each, in the middle of the plate. The letters are colors from the list under each picture. */
	private static final String[][] ICONS = {
		{"....a....", "...aa....", "...aba...", "..aabaa..", ".aabbbaa.", ".abbwbba.", ".abwwwba.", "..abwba..", "...aaa..."},
		{"....a....", "...aa....", "...aba...", "..aabaa..", ".aabbbaa.", ".abbwbba.", ".abwwwba.", "..abwba..", "...aaa..."},
		{"...aaa...", "..aawaa..", ".aawaaaa.", "aaaaaawaa", "aawaaaaaa", ".ccccccc.", "...sss...", "...sss...", "..sssss.."},
		{".a.....a.", "..a...a..", "...aaa...", ".aabbbaa.", "a.abwba.a", "..abbba..", ".aabbbaa.", "a..aaa..a", "........."},
		{"...aaa...", "..aabaa..", ".aa.b.aa.", ".abbwbba.", ".aa.b.aa.", "..aabaa..", "...aga...", "....g.g..", "....gg..."},
		{"....w....", "...bab...", "..baaab..", "..baaab..", ".baaaaab.", ".baawaab.", ".baaaaab.", "..baaab..", "...bbb..."}};
	private static final String[] LETTERS = {"abw", "abw", "awcs", "abw", "abwg", "abw"};
	private static final int[][] COLORS = {
		{0xFFFF8A2A, 0xFFFFD23F, 0xFFFFF6C8}, {0xFFB9B4C6, 0xFFE4E0EE, 0xFFFFFFFF}, {0xFFE5484D, 0xFFFFFFFF, 0xFF9B2C30, 0xFFF1E4C3},
		{0xFF4FD88A, 0xFFB8F5D0, 0xFFFFFFFF}, {0xFFE08CFF, 0xFFF3CCFF, 0xFFFFE14A, 0xFF57C26A}, {0xFF5CE1E6, 0xFF1D8C94, 0xFFFFFFFF}};
	private static final int DARK = 0xF21B1622, EDGE = 0xFF17121C;

	/** The color of one dot of a kind's picture, or 0 where there is nothing. x from the left, y from the top. */
	static int dot(int kind, int x, int y) {
		char c = FRAME_ROWS[y].charAt(x);
		if (c == '.') return 0;
		if (c == 'F') return FRAME[kind];
		if (c == 'd') return EDGE;
		if (x >= 2 && x < 11 && y >= 2 && y < 11) {
			int i = LETTERS[kind].indexOf(ICONS[kind][y - 2].charAt(x - 2));
			if (i >= 0) return COLORS[kind][i];
		}
		return DARK;
	}

	private static final int[][][] RUNS = new int[KINDS][][];

	/** A kind's picture as rows of same-colored dots: x from, x to (not included), y, color. Fewer pieces to draw than dot by dot. */
	static int[][] runs(int kind) {
		if (RUNS[kind] != null) return RUNS[kind];
		List<int[]> out = new ArrayList<>();
		for (int y = 0; y < H; y++) for (int x = 0; x < W; ) {
			int col = dot(kind, x, y), from = x;
			while (x < W && dot(kind, x, y) == col) x++;
			if (col != 0) out.add(new int[]{from, x, y, col});
		}
		return RUNS[kind] = out.toArray(new int[0][]);
	}
}
