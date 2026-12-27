package com.sakirablossom.sbpgui;

import java.util.ArrayList;
import java.util.List;

/**
 * The pictures of the finders' markers. Every kind of thing that is tracked has a picture of its own, drawn by us to show what the
 * thing is: a blaze's head with its rods (bright for the one to shoot now, grey for the one after), a mushroom with rays of light,
 * a bug you can only half see with its sparks, a bush full of lilac berries, a glowing sea cucumber, a chest for the puzzle chest to open, a ring for your next move in Tic Tac Toe, an egg in gold, blue or green for the three eggs of the egg hunt, a teleport pad for the last pad of the Teleport Maze and a stone button for the boulder to push next.
 * The shy animals have their own faces (a leaf with eyes, a turtle, an axolotl, a box in the sun, a blue bird), and so have the ruby veilshroom and the honey hive.
 * A check mark stands for the right answer of the Quiz and a lever for the levers of the Water Board.
 * For mining there is a helmet in the color of each kind of corpse and an end stone with sparks for an ender node; the Safari adds a box that peeks out of the floor and a star for a sparkling critter.
 * The secrets of a dungeon room have one each: a pouch for an item, a bat, a wither face, a bomb for a wall to blow up, a doorway for a way in, a pickaxe, a ring for a teleport, a pearl, a crown, a key and a winged heart for a fairy soul (a chest and a lever use the pictures above).
 * The real Livid of Floor V gets a hooded mask in his own color.
 * A gold star marks a mob that must be killed in a dungeon room, and a skull with red eyes one of the mini-bosses.
 * <p>
 * The same picture can be shown in two looks: on a dark plate with an arrow under it (pin), or on its own with a dark edge and a
 * small arrow (picture).
 * A marker is 13 dots wide; its lowest dot, in the middle, points at the thing.
 * <p>
 * This class knows nothing of the game, so the pictures can be looked at on their own.
 */
final class MarkerArt {
	private MarkerArt() {}

	static final int BLAZE = 0, BLAZE_AFTER = 1, MUSHROOM = 2, BUG = 3, LILAC = 4, LUMIE = 5, CHEST = 6, MOVE = 7, EGG_BREAKFAST = 8, EGG_LUNCH = 9, EGG_DINNER = 10, PAD = 11, BUTTON = 12,
		HIDEONLEAF = 13, SHELLWISE = 14, CORALOT = 15, HIDEONSUN = 16, BLUEJAY = 17, VEILSHROOM = 18, HIVE = 19, ANSWER = 20, LEVER = 21,
		CORPSE_LAPIS = 22, CORPSE_UMBER = 23, CORPSE_TUNGSTEN = 24, CORPSE_VANGUARD = 25, ENDNODE = 26, HIDEONFLOOR = 27, SPARKLE = 28,
		SECRET_ITEM = 29, SECRET_BAT = 30, SECRET_WITHER = 31, SECRET_BOOM = 32, SECRET_ENTRANCE = 33, SECRET_STONK = 34, SECRET_AOTV = 35, SECRET_PEARL = 36, SECRET_PRINCE = 37, SECRET_KEY = 38, SECRET_FAIRY = 39, STARRED = 40, MINIBOSS = 41, DOOR_WITHER = 42, DOOR_BLOOD = 43, DUPLICO = 44, BLOODBAT = 45, KEY_WITHER = 46, KEY_BLOOD = 47, MYTH = 48, LIVID = 49, KINDS = 58;
	static final int PIN = 0, PICTURE = 1, LOOKS = 2;
	static final String[] LOOK_NAMES = {"Pin", "Picture"};
	static final int W = 13;
	/** The color of each kind's frame and arrow. */
	static final int[] FRAME = {0xFF57E05A, 0xFFE9E6F0, 0xFFFFE14A, 0xFF7CF0A0, 0xFFE08CFF, 0xFF5CE1E6, 0xFF57E05A, 0xFF57E05A, 0xFFFFB02E, 0xFF4C8DFF, 0xFF4FCB5E, 0xFF57E05A, 0xFFFF7A3D,
		0xFF9BE07A, 0xFF5FD08A, 0xFFFF7EB0, 0xFFFFC531, 0xFF5AA8FF, 0xFFFF5C8A, 0xFFF4B63A, 0xFF57E05A, 0xFF4FC3FF,
		0xFF5C8CFF, 0xFFE89A3C, 0xFFB9BEC8, 0xFF3FD6D0, 0xFFC06BFF, 0xFF6BD06B, 0xFFFFF1B8,
		0xFFFFFFFF, 0xFF6FD8F2, 0xFFC79BFF, 0xFFFF5A4F, 0xFFFFB45C, 0xFF9FB4C8, 0xFFB06BFF, 0xFF2FC6A8, 0xFFFFD75A, 0xFFFFE96B, 0xFFFF8FD0, 0xFFFF9A3C, 0xFFE5484D, 0xFFF0B429, 0xFFD81E2C, 0xFF9B6BFF, 0xFFFF4D6D, 0xFFF0B429, 0xFFD81E2C, 0xFFF2C94E,
		0xFFFF5555, 0xFFFFFF55, 0xFF55FF55, 0xFF1FA82A, 0xFF5C6BFF, 0xFFFF6BFF, 0xFFA22CC0, 0xFFA6A8B2, 0xFFF4F4FA};

	/** The pin. F: the frame in the kind's color. D: the dark plate. d: the dark edge of the arrow. */
	private static final String[] PIN_ROWS = {
		"..FFFFFFFFF..", ".FDDDDDDDDDF.", "FDDDDDDDDDDDF", "FDDDDDDDDDDDF", "FDDDDDDDDDDDF", "FDDDDDDDDDDDF", "FDDDDDDDDDDDF", "FDDDDDDDDDDDF", "FDDDDDDDDDDDF",
		"FDDDDDDDDDDDF", "FDDDDDDDDDDDF", ".FDDDDDDDDDF.", "..FFFFFFFFF..",
		"..ddddddddd..", "..dFFFFFFFd..", "...dFFFFFd...", "....dFFFd....", ".....dFd.....", "......d......"};
	private static final String[] SMALL_ARROW = {"..FFFFFFF..", "...FFFFF...", "....FFF....", ".....F....."};

	/** Nine by nine dots each. The letters are colors from the list under each picture. */
	private static final String[][] ICONS = {
		{"r...r...r", "r.aaaaa.r", "..abbba..", "..aebea..", "..abbba..", "..aeeea..", "r.aaaaa.r", "r...r...r", "....r...."},
		{"r...r...r", "r.aaaaa.r", "..abbba..", "..aebea..", "..abbba..", "..aeeea..", "r.aaaaa.r", "r...r...r", "....r...."},
		{"g...g...g", ".g.aaa.g.", "..awaaa..", ".aaaawaa.", "g.ccccc.g", "...sss...", ".g.sss.g.", "g.sssss.g", "....g...."},
		{".o.....ok", "..o...o..", "...o.o...", ".o.fff.o.", "o.ofefo.o", "...fff...", ".o.fff.o.", "o..o.o..o", "k...k...."},
		{"..gglgg..", ".gpqgggl.", "ggppglggg", "glgggpqgg", "ggpqgppgk", "kgppggggk", ".kgggkgk.", "...ktk...", "...ttt..."},
		{"......cc.", ".....ccyc", "....cyccc", "...ccccck", "..cycckk.", ".ccccck..", "ccyckk...", "ccckk....", ".kk......"},
		{".........", ".ttttttt.", "tbbbbbbbt", "tbbbbbbbt", "tttgggttt", "tbbgygbbt", "tbbbbbbbt", "tbbbbbbbt", ".ttttttt."},
		{"..ooooo..", ".ohhhooo.", "oh.....oo", "oh.....oo", "oo.....oo", "oo.....oo", "oo.....oo", ".ooooooo.", "..ooooo.."},
		{"...eee...", "..ehhee..", ".ehheeee.", ".eeeeeee.", ".zzzzzzz.", ".ezezeze.", ".eeeeeee.", "..eeeee..", "...eee..."},
		{"...eee...", "..ehhee..", ".ehheeee.", ".eeeeeee.", ".zzzzzzz.", ".ezezeze.", ".eeeeeee.", "..eeeee..", "...eee..."},
		{"...eee...", "..ehhee..", ".ehheeee.", ".eeeeeee.", ".zzzzzzz.", ".ezezeze.", ".eeeeeee.", "..eeeee..", "...eee..."},
		{"sssssssss", "skkkkkkks", "skgggggks", "skg...gks", "skg.w.gks", "skg...gks", "skgggggks", "skkkkkkks", "sssssssss"},
		{".........", "..ddddd..", ".dlllllk.", ".dlgggsk.", ".dlgggsk.", ".dlgggsk.", ".dsssssk.", "..kkkkk..", "...www..."},
		{".....ggg.", "...ggggg.", "..gglggg.", ".ggwggwg.", ".ggkggkg.", ".gglgggg.", "..ggggg..", ".t.ggg...", "t........"},
		{".........", "..dddd...", ".dslsld..", "dslsssld.", "dssslssgg", "dddddddgk", ".g...g.gg", ".g...g...", "........."},
		{"m.m...m.m", ".mm...mm.", "m.ppppp.m", ".mplpppm.", "m.pkpkp.m", "..ppppp..", "..pwwwp..", "...ppp...", "..p...p.."},
		{"s...s...s", "..ooooo..", ".oyyyyyo.", ".oywyywo.", ".oykyyko.", ".ooooooo.", ".dyyyyyd.", "..ddddd..", "s...s...s"},
		{"...bb....", "..bbbb...", "..bwkbyy.", "..blbb...", ".bbllbb..", "bbblllb..", "dbbllb...", "d.bttb...", "d..t.t..."},
		{"...rrr...", "..rrprr..", ".rrprrrr.", "rrrrrrrrr", ".v.v.v.v.", "..vsssv..", "...sss...", "...sss...", "..sssss.."},
		{"...yyy...", "..yyyyy..", ".ddddddd.", ".yyyyyyy.", "yyykkkyyy", "dddkkkddd", ".yyyyyyy.", "..ddddd..", "...yoy..."},
		{".........", ".......gg", "......ggd", ".....ggd.", "g...ggd..", "gg.ggd...", "dgggd....", ".dgd.....", "..d......"},
		{"......rr.", ".....rrk.", "....ww...", "...ww....", "...ww....", ".ssssss..", "sdddddds.", "sdddddds.", ".ssssss.."},
		{"..hhhhh..", ".hlllllh.", "hllllllld", "hlldddlld", "hld...dld", "hd.....dd", "hd.....dd", ".d.....d.", "........."},
		{"..hhhhh..", ".hlllllh.", "hllllllld", "hlldddlld", "hld...dld", "hd.....dd", "hd.....dd", ".d.....d.", "........."},
		{"..hhhhh..", ".hlllllh.", "hllllllld", "hlldddlld", "hld...dld", "hd.....dd", "hd.....dd", ".d.....d.", "........."},
		{"..hhhhh..", ".hlllllh.", "hllllllld", "hlldddlld", "hld...dld", "hd.....dd", "hd.....dd", ".d.....d.", "........."},
		{"p...p...p", ".eeeeeee.", ".elleeke.", ".eleeeee.", "pekeelee.", ".eeeeeee.", ".eeekeee.", ".eeeeeee.", "p...p...p"},
		{".........", "..ggggg..", ".gglllgg.", ".ggggggg.", ".dwkdwkd.", ".ggggggg.", ".ggggggg.", "ttttttttt", "t.t.t.t.t"},
		{"....w....", "....w....", "...wyw...", "..wyyyw..", "wwyyyyyww", "..wyyyw..", "...wyw...", "....w....", "....w...."},
		{"...ttt...", "....t....", "...bbb...", "..blbbb..", ".blbbbbb.", ".bbbbbbb.", ".bbbbbbd.", "..bbbbd..", "...ddd..."},
		{"..e...e..", "w.bbbbb.w", "wwbkbkbww", "wwbbbbbww", "w.wbbbw.w", "...wbw...", ".........", ".........", "........."},
		{".kkkkkkk.", "kkkkkkkkk", "kwwkkkwwk", "kwwkkkwwk", "kkkkkkkkk", "kkkwwwkkk", ".kwkwkwk.", ".kkkkkkk.", "........."},
		{"....f....", "...ff....", "..rrrrr..", ".rrrrrrr.", ".wwwwwww.", ".wkwkwkw.", ".wwwwwww.", ".rrrrrrr.", "..rrrrr.."},
		{"..sssss..", ".sssssss.", ".ssdddss.", ".sddddds.", ".sddddds.", ".sddddds.", ".sddddds.", ".sddddds.", "ggggggggg"},
		{".ppppp...", "p....pp..", ".....spp.", "....s..p.", "...s...p.", "..s......", ".s.......", "s........", "........."},
		{"..ppppp..", ".p.....p.", "p..lll..p", "p.l...l.p", "p.l.w.l.p", "p.l...l.p", "p..lll..p", ".p.....p.", "..ppppp.."},
		{"...ttt...", "..tlltt..", ".tlltttd.", ".tltkktd.", ".ttkkktd.", ".tttkttd.", "..tttdd..", "...ddd...", "........."},
		{".........", "y...y...y", "yy.yyy.yy", "yyyyyyyyy", "yryygyyby", "yyyyyyyyy", "ddddddddd", ".........", "........."},
		{"..yyy....", ".y...y...", ".y...y...", "..yyy....", "...y.....", "...y.....", "...yy....", "...y.....", "...yy...."},
		{".........", "ww.....ww", "www.h.www", "wwwhhhwww", ".wwhphww.", "..whhhw..", "...hhh...", "....h....", "........."},
		{"....y....", "....y....", "...yly...", "yyyylyyyy", ".yyyyyyd.", "..yyydd..", "..yy.dd..", ".yy...dd.", ".y.....d."},
		{".wwwwwww.", "wwwwwwwww", "wrrwwwrrw", "wrrwwwrrw", "wwwwkwwww", ".wwwwwww.", ".wkwkwkw.", ".w.w.w.w.", "........."},
		{"...sss...", "..s...s..", "..s...s..", ".yyyyyyy.", ".ylyyyyd.", ".yyykyyd.", ".yyykyyd.", ".yyyyyyd.", ".ddddddd."},
		{"...sss...", "..s...s..", "..s...s..", ".rrrrrrr.", ".rlrwrrd.", ".rrwwwrd.", ".rrwwwrd.", ".rrrwrrd.", ".ddddddd."},
		{"...pppppp", "...p....p", ".ccccc..p", ".clllc..p", ".clwlcppp", ".clllc...", ".ccccc...", ".........", "........."},
		{"r.......r", "rr.rrr.rr", "rrrkrkrrr", "rrrrrrrrr", "r.rwrwr.r", "...rrr...", "....d....", "...ddd...", "....d...."},
		{".kkkkk...", "kkkkkkk..", "kwwkwwk..", "kkkkkkk..", ".kwkwk...", "...s.....", "...ss....", "...s.....", "...ss...."},
		{"..rrr....", ".r...r...", ".r...r...", "..rrr....", "...r...d.", "...r..ddd", "...rr.dld", "...r..ddd", "...rr...."},
		{"..g...g..", ".gl...lg.", "g.l...l.g", "gl.....lg", "g.l...l.g", "gl.....lg", ".gl...lg.", "..gl.lg..", "...ggg..."},
		{"..hHHhh..", ".hHhhhhh.", "hHlllcchh", "hllccccdh", "hckccckdh", "hckkckkdh", "hcccccddh", ".hcccddh.", "..hhhhh.."},
		{"..hHHhh..", ".hHhhhhh.", "hHlllcchh", "hllccccdh", "hckccckdh", "hckkckkdh", "hcccccddh", ".hcccddh.", "..hhhhh.."},
		{"..hHHhh..", ".hHhhhhh.", "hHlllcchh", "hllccccdh", "hckccckdh", "hckkckkdh", "hcccccddh", ".hcccddh.", "..hhhhh.."},
		{"..hHHhh..", ".hHhhhhh.", "hHlllcchh", "hllccccdh", "hckccckdh", "hckkckkdh", "hcccccddh", ".hcccddh.", "..hhhhh.."},
		{"..hHHhh..", ".hHhhhhh.", "hHlllcchh", "hllccccdh", "hckccckdh", "hckkckkdh", "hcccccddh", ".hcccddh.", "..hhhhh.."},
		{"..hHHhh..", ".hHhhhhh.", "hHlllcchh", "hllccccdh", "hckccckdh", "hckkckkdh", "hcccccddh", ".hcccddh.", "..hhhhh.."},
		{"..hHHhh..", ".hHhhhhh.", "hHlllcchh", "hllccccdh", "hckccckdh", "hckkckkdh", "hcccccddh", ".hcccddh.", "..hhhhh.."},
		{"..hHHhh..", ".hHhhhhh.", "hHlllcchh", "hllccccdh", "hckccckdh", "hckkckkdh", "hcccccddh", ".hcccddh.", "..hhhhh.."},
		{"..hHHhh..", ".hHhhhhh.", "hHlllcchh", "hllccccdh", "hckccckdh", "hckkckkdh", "hcccccddh", ".hcccddh.", "..hhhhh.."}};
	private static final String[] LETTERS = {"aber", "aber", "awcsg", "ofek", "glkpqt", "cky", "tbgy", "oh", "ehz", "ehz", "ehz", "skgw", "dlgskw", "glwkt", "dslgk", "plmkw", "oywkds", "blwkydt", "rpvs", "ydko", "gd", "rkwsd", "hld", "hld", "hld", "hld", "elkp", "gldwkt", "wy", "bldt", "ebwk", "kw", "rwkf", "sdg", "ps", "plw", "tlkd", "ydrgb", "y", "hpw", "yld", "wrk", "sylkd", "srlwd", "pclw", "rkwd", "kws", "rld", "gl", "hHclkd", "hHclkd", "hHclkd", "hHclkd", "hHclkd", "hHclkd", "hHclkd", "hHclkd", "hHclkd"};
	private static final int[][] COLORS = {
		{0xFFF2B21D, 0xFFFFE272, 0xFF5A2A0C, 0xFFFF8A2A}, {0xFF9D98AB, 0xFFD9D5E4, 0xFF3A3644, 0xFF7F7A8E},
		{0xFFE5484D, 0xFFFFF3A0, 0xFF9B2C30, 0xFFF1E4C3, 0xFFFFE14A},
		{0xFF7CF0A0, 0xFF2F6B4C, 0xFFEFFFF5, 0xFFFFF3A0}, {0xFF4FA83D, 0xFF8FD86A, 0xFF2F7A2E, 0xFFC77DFF, 0xFFF0D4FF, 0xFF7A5230},
		{0xFF5FA03C, 0xFF35602A, 0xFFF4FFB0}, {0xFF6B4423, 0xFFB07A3A, 0xFFF2C94E, 0xFFFFF3A0}, {0xFF6EB5FF, 0xFFCFE6FF},
		{0xFFFFB02E, 0xFFFFE08A, 0xFFC96A12}, {0xFF4C8DFF, 0xFFB5D2FF, 0xFF2450B8}, {0xFF4FCB5E, 0xFFB8F0BF, 0xFF23803A}, {0xFFD9D3A4, 0xFF1B3A40, 0xFF57E05A, 0xFFE8FFF0},
		{0xFF4A4D55, 0xFFD5D8DE, 0xFFA5A8B0, 0xFF7C7F88, 0xFF2E3036, 0xFFFF7A3D},
		{0xFF4FA83D, 0xFF9BE07A, 0xFFFFFFFF, 0xFF1B1622, 0xFF7A5230}, {0xFF2F6B3A, 0xFF5FB85A, 0xFFB7EE9A, 0xFF8FD46E, 0xFF1B1622},
		{0xFFFF9EC4, 0xFFFFD6E8, 0xFFE0457B, 0xFF1B1622, 0xFFFFE9F2}, {0xFFE8A021, 0xFFFFD75A, 0xFFFFFFFF, 0xFF1B1622, 0xFFA9681A, 0xFFFFE89A},
		{0xFF3F8CFF, 0xFFE6F1FF, 0xFFFFFFFF, 0xFF1B1622, 0xFFFFC531, 0xFF1F4FB8, 0xFF6B4A2A}, {0xFFD81E5B, 0xFFFF8FB3, 0xFFFFE3EC, 0xFFF1E4C3}, {0xFFF4B63A, 0xFFB9791C, 0xFF3A2408, 0xFFFFD86B},
		{0xFF57E05A, 0xFF23803A}, {0xFFE5484D, 0xFF8E2A2E, 0xFFC9A26B, 0xFF9A9DA6, 0xFF4A4D55},
		{0xFF8FB0FF, 0xFF3B6BE0, 0xFF1F3A8A}, {0xFFFFC27A, 0xFFD98A2B, 0xFF8A4F12}, {0xFFD5D8DE, 0xFF9AA0AA, 0xFF4A4D55}, {0xFFB5FFF8, 0xFF3FD6D0, 0xFF1C7C78},
		{0xFFE3E3A1, 0xFFF6F6C9, 0xFFB9B97A, 0xFFC06BFF}, {0xFF4FA83D, 0xFF9BE07A, 0xFF1F3A1F, 0xFFFFFFFF, 0xFF1B1622, 0xFF7A5230}, {0xFFFFFFFF, 0xFFFFE96B},
		{0xFFC98A4B, 0xFFE8B77A, 0xFF8A5A2B, 0xFFE8D7A0}, {0xFF5A4A42, 0xFF6B5A50, 0xFF3A2E2A, 0xFFFFFFFF}, {0xFF2B2B33, 0xFFE6E6F0}, {0xFFD9382E, 0xFFF2F2F2, 0xFF2B2B33, 0xFFFFC531},
		{0xFF9A9DA6, 0xFF1B1622, 0xFF6B6E78}, {0xFF6FD8F2, 0xFF8A6A3E}, {0xFF8A3FE0, 0xFFC79BFF, 0xFFFFFFFF}, {0xFF2FC6A8, 0xFFA8F5E0, 0xFF0E4A40, 0xFF1B8A76},
		{0xFFFFD75A, 0xFFB8891C, 0xFFE5484D, 0xFF57E05A, 0xFF4C8DFF}, {0xFFFFE96B}, {0xFFFF8FD0, 0xFFFFD6EC, 0xFFE6F1FF},
		{0xFFFFD75A, 0xFFFFF1B8, 0xFFE0A320}, {0xFFE6E6F0, 0xFFE5484D, 0xFF2B2B33},
		{0xFFC3C8D4, 0xFFFFC531, 0xFFFFF1B8, 0xFF1B1622, 0xFFB8791C}, {0xFFC3C8D4, 0xFFD9382E, 0xFFFF8F86, 0xFFFFECEC, 0xFF7E1418},
		{0xFFB06BFF, 0xFF6FD8F2, 0xFF245A6B, 0xFFFFFFFF}, {0xFFB3202A, 0xFFFFE96B, 0xFFFFFFFF, 0xFFFF4D4D},
		{0xFFB9BEC8, 0xFF1B1622, 0xFF8A8D98}, {0xFFFF6B6B, 0xFFFFD0CC, 0xFFD81E2C}, {0xFFC9962B, 0xFFFFE89A},
		{0xFF5A5270, 0xFF857AA3, 0xFFFF5555, 0xFFFFB0A8, 0xFF15101C, 0xFFA82A2A}, {0xFF5A5270, 0xFF857AA3, 0xFFFFFF55, 0xFFFFFFC8, 0xFF15101C, 0xFFB8A020}, {0xFF5A5270, 0xFF857AA3, 0xFF55FF55, 0xFFC8FFC8, 0xFF15101C, 0xFF259A2A}, {0xFF5A5270, 0xFF857AA3, 0xFF1FA82A, 0xFF7FDB7F, 0xFF15101C, 0xFF0C5E18}, {0xFF5A5270, 0xFF857AA3, 0xFF5C6BFF, 0xFFB4BCFF, 0xFF15101C, 0xFF2B349E}, {0xFF5A5270, 0xFF857AA3, 0xFFFF6BFF, 0xFFFFC8FF, 0xFF15101C, 0xFFA02EA0}, {0xFF5A5270, 0xFF857AA3, 0xFFA22CC0, 0xFFD98AEE, 0xFF15101C, 0xFF5E1272}, {0xFF5A5270, 0xFF857AA3, 0xFFA6A8B2, 0xFFDADCE4, 0xFF15101C, 0xFF5F616C}, {0xFF5A5270, 0xFF857AA3, 0xFFF4F4FA, 0xFFFFFFFF, 0xFF15101C, 0xFFA9ABB8}};
	private static final int DARK = 0xF21B1622, EDGE = 0xFF17121C;

	/** The color of one dot of a kind's own picture (9 by 9), or 0 where it is empty. */
	private static int icon(int kind, int x, int y) {
		if (kind < 0 || x < 0 || y < 0 || x >= 9 || y >= 9) return 0;
		int i = LETTERS[kind].indexOf(ICONS[kind][y].charAt(x));
		return i < 0 ? 0 : COLORS[kind][i];
	}

	/** How many dots high a look is. */
	static int height(int look) { return look == PICTURE ? 17 : 19; }

	/** Where the picture sits in a look (its top left dot); it is 9 dots wide and high. */
	static int pictureX(int look) { return 2; }
	static int pictureY(int look) { return look == PICTURE ? 1 : 2; }

	/** A whole marker as rows of dots: the color of each, 0 where there is nothing. blank: without our own picture (the game's own item is drawn there). */
	private static int[][] dots(int kind, int look, boolean blank) {
		int h = height(look), frame = FRAME[kind];
		if (blank) kind = -1;
		int[][] g = new int[h][W];
		if (look == PIN) {
			for (int y = 0; y < h; y++) for (int x = 0; x < W; x++) {
				char c = PIN_ROWS[y].charAt(x);
				int own = c == 'D' ? icon(kind, x - 2, y - 2) : 0;
				g[y][x] = c == '.' ? 0 : c == 'F' ? frame : c == 'd' ? EDGE : own != 0 ? own : DARK;
			}
		} else {                              // the picture alone and a small arrow, with a dark line around both
			for (int y = 0; y < 9; y++) for (int x = 0; x < 9; x++) g[y + 1][x + 2] = icon(kind, x, y);
			for (int y = 0; y < 4; y++) for (int x = 0; x < 11; x++) if (SMALL_ARROW[y].charAt(x) == 'F') g[y + 12][x + 1] = frame;
			int[][] edged = new int[h][W];
			for (int y = 0; y < h; y++) for (int x = 0; x < W; x++) {
				edged[y][x] = g[y][x];
				if (g[y][x] == 0) for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) {
					int nx = x + dx, ny = y + dy;
					if (nx >= 0 && ny >= 0 && nx < W && ny < h && g[ny][nx] != 0) edged[y][x] = EDGE;
				}
			}
			g = edged;
		}
		return g;
	}

	private static final int[][][][][] RUNS = new int[KINDS][LOOKS][2][][];

	/** A marker as rows of same-colored dots: x from, x to (not included), y, color. Fewer pieces to draw than dot by dot. */
	static int[][] runs(int kind, int look) { return runs(kind, look, false); }

	static int[][] runs(int kind, int look, boolean blank) {
		int b = blank ? 1 : 0;
		if (RUNS[kind][look][b] != null) return RUNS[kind][look][b];
		int[][] g = dots(kind, look, blank);
		List<int[]> out = new ArrayList<>();
		for (int y = 0; y < g.length; y++) for (int x = 0; x < W; ) {
			int col = g[y][x], from = x;
			while (x < W && g[y][x] == col) x++;
			if (col != 0) out.add(new int[]{from, x, y, col});
		}
		return RUNS[kind][look][b] = out.toArray(new int[0][]);
	}
}
