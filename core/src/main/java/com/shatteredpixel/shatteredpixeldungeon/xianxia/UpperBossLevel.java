/*
 * Xianxia Dungeon, a mod of Shattered Pixel Dungeon (GPLv3).
 */

package com.shatteredpixel.shatteredpixeldungeon.xianxia;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.mobs.UpperBoss;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.mobs.UpperMobs;
import com.watabou.noosa.audio.Music;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

/**
 * Xianxia 0.26 (owner, Dec 14 2026): the upper realm's boss floors (31, 36, 41, 46; 0.27: 30, 34, 38, 42) are halls of their own, like the
 * lower realm's arenas, instead of a boss by the exit of a regular floor; each band keeps three regular floors (0.27). White
 * jade hall in the upper tileset, the way up at the top behind the boss, the way down at the bottom; the boss waits in
 * the middle (UpperBoss is PASSIVE until it sees the hero) and seals the way up while it lives. Each floor gets a look of
 * its own: spirit spring pools (the flood dragon king), a blood circle (the blood sea patriarch), rows of sage statues
 * (the sword immortal), steles round a bare floor (the heart demon). No chasms: falling would skip the boss.
 */
public class UpperBossLevel extends Level {

	public static final int W = 25, H = 29;
	public static final int LEFT = 2, TOP = 4, RIGHT = 22, BOTTOM = 24;
	public static final int CX = 12, CY = 14;

	{
		color1 = 0xd9c58a;
		color2 = 0xfff6d6;
		viewDistance = 10;
	}

	public static boolean isBossDepth(int depth) {
		return UpperMobs.bossFor(depth) != null;
	}

	public static boolean active() {
		return Dungeon.level instanceof UpperBossLevel;
	}

	private static int cell(int x, int y) {
		return x + y * W;
	}

	private void put(int x, int y, int t) {
		map[cell(x, y)] = t;
	}

	@Override
	public String tilesTex() {
		return Assets.Environment.TILES_UPPER;
	}

	@Override
	public String waterTex() {
		return Assets.Environment.WATER_UPPER;
	}

	@Override
	public void playLevelMusic() {
		if (UpperMobs.bossAlive(this)) Music.INSTANCE.play(Dungeon.depth == XianxiaHooks.UPPER_LAST ? Assets.Music.HALLS_BOSS : Assets.Music.CITY_BOSS, true);
		else Music.INSTANCE.play(Assets.Music.CITY_TENSE, true);
	}

	@Override
	protected boolean build() {
		setSize(W, H);
		for (int i = 0; i < length(); i++) map[i] = Terrain.WALL;
		for (int y = TOP; y <= BOTTOM; y++) {
			for (int x = LEFT; x <= RIGHT; x++) put(x, y, Random.Int(8) == 0 ? Terrain.EMPTY_DECO : Terrain.EMPTY);
		}
		//cut the corners a little so the hall reads as round
		for (int[] c : new int[][]{{LEFT, TOP}, {RIGHT, TOP}, {LEFT, BOTTOM}, {RIGHT, BOTTOM}}) {
			put(c[0], c[1], Terrain.WALL);
			put(c[0] + (c[0] == LEFT ? 1 : -1), c[1], Terrain.WALL);
			put(c[0], c[1] + (c[1] == TOP ? 1 : -1), Terrain.WALL);
		}
		put(CX, TOP - 1, Terrain.EMPTY);
		put(CX, TOP - 2, Terrain.EXIT);
		put(CX, BOTTOM + 1, Terrain.EMPTY);
		put(CX, BOTTOM + 2, Terrain.ENTRANCE);

		switch (Dungeon.depth) {
			case 30: //the dragon's spring: four pools of spirit water, grass on the banks
				for (int[] p : new int[][]{{CX - 6, CY - 5}, {CX + 6, CY - 5}, {CX - 6, CY + 5}, {CX + 6, CY + 5}}) {
					for (int y = p[1] - 2; y <= p[1] + 2; y++) {
						for (int x = p[0] - 2; x <= p[0] + 2; x++) {
							int d = Math.abs(x - p[0]) + Math.abs(y - p[1]);
							if (d <= 2) put(x, y, Terrain.WATER);
							else if (d == 3 && Random.Int(2) == 0) put(x, y, Terrain.GRASS);
						}
					}
				}
				break;
			case 34: //the blood sea altar: a circle of marked stones, embers round it
				for (int y = TOP; y <= BOTTOM; y++) {
					for (int x = LEFT; x <= RIGHT; x++) {
						int dx = x - CX, dy = y - CY, r2 = dx * dx + dy * dy;
						if (r2 >= 9 && r2 <= 12) put(x, y, Terrain.EMPTY_SP);
						else if (r2 >= 49 && r2 <= 58 && Random.Int(3) > 0) put(x, y, Terrain.EMBERS);
					}
				}
				break;
			case 38: //the sword pavilion: two rows of sage statues along the way up
				for (int y = TOP + 2; y <= BOTTOM - 2; y += 4) {
					put(CX - 5, y, Terrain.STATUE);
					put(CX + 5, y, Terrain.STATUE);
				}
				put(CX, CY, Terrain.EMPTY_SP);
				break;
			default: //42: the heart's mirror: a bare floor ringed by steles and qilin
				for (int[] p : new int[][]{{CX - 7, CY - 7}, {CX + 7, CY - 7}, {CX - 7, CY + 7}, {CX + 7, CY + 7}}) {
					put(p[0], p[1], Terrain.REGION_DECO);
				}
				put(CX - 9, CY, Terrain.STATUE_SP);
				put(CX + 9, CY, Terrain.STATUE_SP);
				for (int y = CY - 1; y <= CY + 1; y++) for (int x = CX - 1; x <= CX + 1; x++) put(x, y, Terrain.EMPTY_SP);
				break;
		}

		transitions.add(new LevelTransition(this, cell(CX, BOTTOM + 2), LevelTransition.Type.REGULAR_ENTRANCE));
		transitions.add(new LevelTransition(this, cell(CX, TOP - 2), LevelTransition.Type.REGULAR_EXIT));
		return true;
	}

	@Override
	public Mob createMob() {
		return null;
	}

	@Override
	protected void createMobs() {
		Class<? extends UpperBoss> c = UpperMobs.bossFor(Dungeon.depth);
		if (c == null) return;
		UpperBoss boss = Reflection.newInstance(c);
		boss.pos = cell(CX, CY - 3);
		mobs.add(boss);
	}

	@Override
	public Actor addRespawner() {
		return null;
	}

	@Override
	protected void createItems() {
	}

	@Override
	public int randomRespawnCell(Char ch) {
		for (int i = 0; i < 50; i++) {
			int c = cell(Random.IntRange(LEFT + 1, RIGHT - 1), Random.IntRange(CY + 3, BOTTOM - 1));
			if (passable[c] && Actor.findChar(c) == null) return c;
		}
		return cell(CX, BOTTOM + 1);
	}

	@Override
	public String tileName(int tile) {
		String s = UpperRealmLevel.upperTileName(tile);
		return s != null ? s : super.tileName(tile);
	}

	@Override
	public String tileDesc(int tile) {
		String s = UpperRealmLevel.upperTileDesc(tile);
		return s != null ? s : super.tileDesc(tile);
	}
}
