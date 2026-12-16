/*
 * Xianxia Dungeon, a mod of Shattered Pixel Dungeon (GPLv3).
 */

package com.shatteredpixel.shatteredpixeldungeon.xianxia.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.BloodParticle;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.Qi;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import java.util.ArrayList;

//Xianxia: 검선 (sword immortal, an orthodox grand elder), the orthodox boss of floor 41. A rain of swords, a river
//of swords rolling out in rings, an X-shaped sword formation, flying swords spreading from the hero; at half health
//two disciples come to its side.
public class SwordImmortal extends UpperBoss {
	{ spriteClass = NpcSprites.UpSwordImmortal.class; }
	private static final int RAIN = 0, RIVER = 1, FORMATION = 2, FLYING = 3, CURTAIN = 4, SEAL = 5;
	private boolean disciples = false;
	//0.43: law of the sword (its skills count only half the hero's armor), the sword curtain (2 turns: every blow from beside
	//it is turned aside and answered) and, enraged, the sealing array (the cross, then the X, through the hero)
	private int curtain = 0;
	@Override public boolean realmBoss() { return true; }
	@Override protected float strikeArmor() { return 0.5f; }
	@Override public void damage(int dmg, Object src) {
		if (curtain > 0 && src == Dungeon.hero && Dungeon.hero.isAlive() && Dungeon.level.adjacent(pos, Dungeon.hero.pos)) {
			if (sprite != null) sprite.showStatus(CharSprite.NEUTRAL, Messages.get(SwordImmortal.class, "parried"));
			CellEmitter.get(pos).burst(Speck.factory(Speck.LIGHT), 4);
			strike(Dungeon.hero.pos, 1.2f);
			return;
		}
		super.damage(dmg, src);
	}
	@Override protected boolean act() {
		if (curtain > 0) curtain--;
		return super.act();
	}
	@Override public Faction faction() { return Faction.ORTHODOX; }
	@Override public int tintColor() { return 0xFFF4C0; }
	@Override public float tintScale() { return 1.4f; }
	@Override protected float accFactor() { return 1.2f; }
	@Override protected float defFactor() { return 1.2f; }
	@Override protected int skillCount() { return 6; }
	@Override protected String skillKey(int s) { return s == RAIN ? "rain" : s == RIVER ? "river" : s == FORMATION ? "formation" : s == FLYING ? "flying" : s == CURTAIN ? "curtain" : "seal"; }
	@Override protected int cooldown(int s) { return 4; }
	@Override protected int[] prepare(int s, Char target) {
		if (s == RAIN) return scatter(target.pos, 4, enraged() ? 14 : 10);
		if (s == FORMATION) return xCross(target.pos, 5);
		if (s == CURTAIN) return curtain <= 0 && Dungeon.level.distance(pos, target.pos) <= 2 ? new int[0] : null;
		return null;
	}
	@Override protected int[][] prepareWaves(int s, Char target) {
		if (s == RIVER) return Dungeon.level.distance(pos, target.pos) <= 6 ? ringWaves(1, 6) : new int[0][];
		if (s == FLYING) return diamondWaves(target.pos, enraged() ? 4 : 3);
		if (s == SEAL) return enraged() ? new int[][]{crossLines(target.pos, 8), xCross(target.pos, 8)} : new int[0][];
		return null;
	}
	@Override protected void release(int s, int[] cells) {
		if (s == CURTAIN) {
			curtain = 3; //this turn's end counts down once before the hero moves
			if (sprite != null) sprite.emitter().burst(Speck.factory(Speck.LIGHT), 8);
			return;
		}
		for (int c : cells) {
			Char ch = strike(c, s == RIVER ? 0.9f : 1f);
			if (ch != null && ch.isAlive() && s == FORMATION) Buff.prolong(ch, Vulnerable.class, 3f);
			CellEmitter.get(c).burst(Speck.factory(Speck.LIGHT), 2);
		}
	}
	@Override protected void onEnraged() {
		if (disciples) return;
		disciples = true;
		ArrayList<Integer> free = freeNeighbours();
		for (int i = 0; i < 2 && !free.isEmpty(); i++) {
			UpperMob m = new SwordCultivator();
			markMinion(m);
			summon(m, free.remove(Random.Int(free.size())));
		}
	}
	@Override public void storeInBundle(Bundle b) { super.storeInBundle(b); b.put("disciples", disciples); b.put("curtain", curtain); }
	@Override public void restoreFromBundle(Bundle b) { super.restoreFromBundle(b); disciples = b.getBoolean("disciples"); curtain = b.getInt("curtain"); }
}
