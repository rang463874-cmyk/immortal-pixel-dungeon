/*
 * Xianxia Dungeon, a mod of Shattered Pixel Dungeon (GPLv3).
 */

package com.shatteredpixel.shatteredpixeldungeon.xianxia.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.XianxiaHooks;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;

/**
 * Xianxia: who lives where in the upper realm. Four bands of three regular floors and a boss floor (0.26:
 * UpperBossLevel, 0.27: 27..42); each of the first three leans on one faction and ends with that faction's boss (yao 27-30 -> flood dragon king, demonic 31-34 -> blood sea
 * patriarch, orthodox 35-38 -> sword immortal); 39-42 mixes all three and ends with the heart demon, the doppelganger
 * of the two paths the hero did not choose.
 */
public class UpperMobs {

	public static int band(int depth) {
		return Math.max(0, Math.min(3, (depth - XianxiaHooks.UPPER_FIRST) / XianxiaHooks.UPPER_BAND));
	}

	public static Class<? extends UpperBoss> bossFor(int depth) {
		switch (depth) {
			case 30: return FloodDragonKing.class; //0.27: 30/34/38/42 (were 31/36/41/46)
			case 34: return BloodSeaPatriarch.class;
			case 38: return SwordImmortal.class;
			case 42: return HeartDemon.class;
			default: return null;
		}
	}

	public static ArrayList<Class<? extends Mob>> rotation(int depth) {
		ArrayList<Class<? extends Mob>> r = new ArrayList<>();
		switch (band(depth)) {
			case 0:
				add(r, BloodWolf.class, 2); add(r, ThunderHawk.class, 2); add(r, NineTailFox.class, 2);
				add(r, SwordCultivator.class, 1); add(r, TalismanCultivator.class, 1); add(r, BloodCultivator.class, 1);
				break;
			case 1:
				add(r, BloodCultivator.class, 3); add(r, CorpseRefiner.class, 2); add(r, SoulDevourer.class, 2);
				add(r, BloodWolf.class, 1); add(r, NineTailFox.class, 1); add(r, SwordCultivator.class, 1);
				break;
			case 2:
				add(r, SwordCultivator.class, 3); add(r, TalismanCultivator.class, 2); add(r, FormationMaster.class, 2);
				add(r, SoulDevourer.class, 1); add(r, ThunderHawk.class, 1); add(r, BloodCultivator.class, 1);
				break;
			default:
				add(r, SwordCultivator.class, 1); add(r, TalismanCultivator.class, 1); add(r, FormationMaster.class, 1);
				add(r, BloodCultivator.class, 1); add(r, CorpseRefiner.class, 1); add(r, SoulDevourer.class, 1);
				add(r, BloodWolf.class, 1); add(r, NineTailFox.class, 1); add(r, ThunderHawk.class, 1);
				break;
		}
		Random.shuffle(r);
		return r;
	}

	private static void add(ArrayList<Class<? extends Mob>> r, Class<? extends Mob> c, int n) {
		for (int i = 0; i < n; i++) r.add(c);
	}

	/** after the level's mobs are placed: wolves get packmates */
	public static void decorate(Level level, int depth) {
		for (Mob m : level.mobs.toArray(new Mob[0])) {
			if (!(m instanceof BloodWolf)) continue;
			int mates = Random.IntRange(1, 2);
			for (int d : PathFinder.NEIGHBOURS8) {
				if (mates <= 0) break;
				int c = m.pos + d;
				if (level.passable[c] && !level.solid[c] && level.findMob(c) == null && c != level.exit() && c != level.entrance()) {
					BloodWolf w = new BloodWolf();
					w.pos = c;
					level.mobs.add(w);
					mates--;
				}
			}
		}

		//0.26: the bosses live on their own floors (UpperBossLevel), not by a regular floor's exit
	}

	/** a boss of this floor still alive: the way up stays sealed */
	public static boolean bossAlive(Level level) {
		for (Mob m : level.mobs) {
			if (m instanceof UpperBoss && m.isAlive()) return true;
		}
		return false;
	}
}
