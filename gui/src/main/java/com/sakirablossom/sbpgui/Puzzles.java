package com.sakirablossom.sbpgui;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * The thinking behind two dungeon puzzles that are played on a board: Ice Fill and Boulder.
 * <p>
 * This class knows nothing of the game: it gets a board as a grid of yes and no and gives back squares, so it can be tried on its own.
 * A square is named by one number: row * columns + column.
 */
final class Puzzles {
	private Puzzles() {}

	// ---------- Ice Fill: step on every square once ----------

	/**
	 * A walk from one square to another that steps on every free square of the board exactly once.
	 * Returns the squares in the order you step on them, or null when there is no such walk.
	 */
	static int[] walk(boolean[][] blocked, int fromRow, int fromCol, int toRow, int toCol) {
		int rows = blocked.length, cols = blocked[0].length, n = rows * cols, count = 0;
		boolean[] free = new boolean[n];
		for (int r = 0; r < rows; r++) for (int c = 0; c < cols; c++) if (!blocked[r][c]) { free[r * cols + c] = true; count++; }
		int from = fromRow * cols + fromCol, to = toRow * cols + toCol;
		if (!free[from] || !free[to]) return null;
		if (from == to) return count == 1 ? new int[]{from} : null;
		int[][] next = new int[n][];
		for (int r = 0; r < rows; r++) for (int c = 0; c < cols; c++) {
			int[] four = new int[4];
			int k = 0;
			if (r > 0) four[k++] = (r - 1) * cols + c;
			if (c > 0) four[k++] = r * cols + c - 1;
			if (c < cols - 1) four[k++] = r * cols + c + 1;
			if (r < rows - 1) four[k++] = (r + 1) * cols + c;
			next[r * cols + c] = java.util.Arrays.copyOf(four, k);
		}
		int[] path = new int[count];
		boolean[] used = new boolean[n];
		path[0] = from; used[from] = true;
		return step(next, free, used, path, 1, to, new int[n], new long[]{4_000_000}) ? path : null;
	}

	private static boolean step(int[][] next, boolean[] free, boolean[] used, int[] path, int done, int to, int[] stack, long[] tries) {
		int here = path[done - 1];
		if (done == path.length) return here == to;
		if (here == to || tries[0]-- <= 0) return false;                     // at the end too early, or thought about it for too long
		if (!possible(next, free, used, here, to, path.length - done, stack)) return false;
		for (int n : next[here]) if (free[n] && !used[n]) {
			used[n] = true; path[done] = n;
			if (step(next, free, used, path, done + 1, to, stack, tries)) return true;
			used[n] = false;
		}
		return false;
	}

	/** Can the squares that are left still be walked? They must hang together with where you stand, and none of them may be a dead end (only the last square may be one). */
	private static boolean possible(int[][] next, boolean[] free, boolean[] used, int here, int to, int left, int[] stack) {
		int n = free.length, top = 0, found = 0;
		boolean[] seen = new boolean[n];
		stack[top++] = here; seen[here] = true;
		while (top > 0) {
			int at = stack[--top];
			for (int o : next[at]) if (free[o] && !used[o] && !seen[o]) { seen[o] = true; found++; stack[top++] = o; }
		}
		if (found != left) return false;
		for (int i = 0; i < n; i++) if (free[i] && !used[i] && i != to) {
			int ways = 0;
			for (int o : next[i]) if (o == here || free[o] && !used[o]) ways++;
			if (ways < 2) return false;
		}
		return true;
	}

	// ---------- Boulder: push your way to the far side ----------

	private record State(long boxes, int at) {}

	/**
	 * The Boulder room is a board of squares, some with a boulder on them. Stepping against a boulder pushes it one square on, when that
	 * square is free and still on the board. You come in from the last row and want to reach row 0.
	 * <p>
	 * startRow and startCol say where you stand; startCol -1 means anywhere in the last row. Returns the squares you walk through,
	 * with as few pushes as possible and then as few steps as possible, or null when there is no way.
	 */
	static int[] push(boolean[][] boxes, int startRow, int startCol) {
		int rows = boxes.length, cols = boxes[0].length;
		long first = 0;
		for (int r = 0; r < rows; r++) for (int c = 0; c < cols; c++) if (boxes[r][c]) first |= 1L << (r * cols + c);
		Map<State, Integer> cost = new HashMap<>();
		Map<State, State> before = new HashMap<>();
		PriorityQueue<Object[]> open = new PriorityQueue<>((a, b) -> Integer.compare((Integer) a[0], (Integer) b[0]));
		if (startCol >= 0) {
			if (startRow < 0 || startRow >= rows || startCol >= cols || boxes[startRow][startCol]) return null;
			State s = new State(first, startRow * cols + startCol);
			cost.put(s, 0); open.add(new Object[]{0, s});
		} else for (int c = 0; c < cols; c++) if (!boxes[rows - 1][c]) {
			State s = new State(first, (rows - 1) * cols + c);
			cost.put(s, 0); open.add(new Object[]{0, s});
		}
		int[][] ways = {{-1, 0}, {0, -1}, {0, 1}, {1, 0}};
		int tries = 0;
		while (!open.isEmpty() && tries++ < 400_000) {
			Object[] top = open.poll();
			State s = (State) top[1];
			int c0 = (Integer) top[0];
			if (cost.get(s) != c0) continue;
			int r = s.at() / cols, c = s.at() % cols;
			if (r == 0) {
				ArrayDeque<Integer> back = new ArrayDeque<>();
				for (State p = s; p != null; p = before.get(p)) back.addFirst(p.at());
				int[] out = new int[back.size()];
				int i = 0;
				for (int v : back) out[i++] = v;
				return out;
			}
			for (int[] w : ways) {
				int nr = r + w[0], nc = c + w[1];
				if (nr < 0 || nc < 0 || nr >= rows || nc >= cols) continue;
				long bit = 1L << (nr * cols + nc), b = s.boxes();
				int add = 1;
				if ((b & bit) != 0) {
					int fr = nr + w[0], fc = nc + w[1];
					if (fr < 0 || fc < 0 || fr >= rows || fc >= cols) continue;
					long far = 1L << (fr * cols + fc);
					if ((b & far) != 0) continue;
					b = b & ~bit | far;
					add = 1001;
				}
				State n = new State(b, nr * cols + nc);
				Integer old = cost.get(n);
				if (old == null || c0 + add < old) { cost.put(n, c0 + add); before.put(n, s); open.add(new Object[]{c0 + add, n}); }
			}
		}
		return null;
	}

	/** Which step of a way through the Boulder room is the first one that pushes a boulder: the number of the square you push from, or -1 when nothing has to be pushed. */
	static int firstPush(boolean[][] boxes, int[] path) {
		int cols = boxes[0].length;
		for (int i = 0; i + 1 < path.length; i++) if (boxes[path[i + 1] / cols][path[i + 1] % cols]) return i;
		return -1;
	}

	/** How many boulders a way through the Boulder room pushes. */
	static int pushes(boolean[][] boxes, int[] path) {
		int rows = boxes.length, cols = boxes[0].length, n = 0;
		boolean[][] b = new boolean[rows][];
		for (int r = 0; r < rows; r++) b[r] = boxes[r].clone();
		for (int i = 0; i + 1 < path.length; i++) {
			int r = path[i + 1] / cols, c = path[i + 1] % cols;
			if (!b[r][c]) continue;
			int fr = r + r - path[i] / cols, fc = c + c - path[i] % cols;
			b[r][c] = false;
			if (fr >= 0 && fc >= 0 && fr < rows && fc < cols) b[fr][fc] = true;
			n++;
		}
		return n;
	}
}
