/*
 * Xianxia Dungeon, a mod of Shattered Pixel Dungeon (GPLv3).
 */

package com.shatteredpixel.shatteredpixeldungeon.xianxia.items;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;

/** 0.24.8: what battle treasures (weapons) and craft aids (artifacts) share: forge materials, the treasure forge */
public interface Refinable {
	int tier();
	int cap();
	void temperStep(Hero h);
	boolean usableBy(Hero h);
}
