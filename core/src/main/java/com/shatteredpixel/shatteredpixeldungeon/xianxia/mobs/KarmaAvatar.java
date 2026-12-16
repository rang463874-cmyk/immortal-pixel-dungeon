/*
 * Xianxia Dungeon, a mod of Shattered Pixel Dungeon (GPLv3).
 */

package com.shatteredpixel.shatteredpixeldungeon.xianxia.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.DaoBook;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.Gongfa;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.Karma;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.XianxiaHooks;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.items.KarmaShard;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.items.MethodManual;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

/**
 * Xianxia 0.46: 업장 화신, the hero's karma given a body. In runs at karma level >= 3 one waits out of sight on the first
 * visit of floors 3/8/13/18/23 and 28/32/36/40 (a mirror demon copy without braziers, tougher with the level). Slain, it
 * leaves karma crystals and, from level 5, the karma method once per run.
 */
public class KarmaAvatar extends LowerEvents.MirrorDemon {

	public static final int LEVEL = 3, METHOD_LEVEL = 5;

	@Override public boolean shielded() { return false; }
	@Override public int tintColor() { return 0x801020; }
	@Override public float tintStrength() { return 0.7f; }
	@Override public String name() { return Messages.get(KarmaAvatar.class, "name"); }
	@Override public String description() { return Messages.get(KarmaAvatar.class, "desc"); }

	void karmaCopy(Hero h, int karma) {
		level = Math.min(26, Dungeon.depth);
		copy(h);
		HT = HP = Math.round(HT * (1f + 0.08f * karma));
		dmax = Math.round(dmax * (1f + 0.03f * karma));
	}

	@Override
	public void rewards(int diff) {
		int k = Karma.level();
		drop(new KarmaShard().quantity(k >= 9 ? 2 : 1), pos);
		Hero h = Dungeon.hero;
		if (h != null && k >= METHOD_LEVEL && !DaoBook.get(h).knows(Gongfa.KARMA_LOTUS)) {
			Karma.Mark m = h.buff(Karma.Mark.class);
			if (m != null && !m.methodGiven) {
				m.methodGiven = true;
				drop(new MethodManual(Gongfa.KARMA_LOTUS), pos);
			}
		}
	}

	/** floors where an avatar waits */
	public static boolean avatarFloor(int d) {
		if (XianxiaHooks.isUpper(d)) return d < XianxiaHooks.UPPER_LAST && (d - XianxiaHooks.UPPER_FIRST) % XianxiaHooks.UPPER_BAND == 1;
		return d < 25 && d % 5 == 3;
	}

	/** XianxiaHooks.tick */
	public static void tick(Hero h) {
		Karma.Mark m = h.buff(Karma.Mark.class);
		if (m == null || m.level < LEVEL || Dungeon.branch != 0) return;
		int d = Dungeon.depth;
		if (!avatarFloor(d) || m.avatars.contains(d)) return;
		if (!(Dungeon.level instanceof RegularLevel) || Dungeon.bossLevel()) return;
		int c = LowerEvents.spot(h, 1);
		if (c < 0) c = LowerEvents.spot(h, 0);
		if (c < 0) return;
		m.avatars.add(d);
		KarmaAvatar a = new KarmaAvatar();
		a.karmaCopy(h, m.level);
		a.pos = c;
		GameScene.add(a);
		GLog.w(Messages.get(KarmaAvatar.class, "hint"));
	}

	private void drop(com.shatteredpixel.shatteredpixeldungeon.items.Item it, int cell) {
		XianxiaHooks.dropAt(it, cell);
	}
}
