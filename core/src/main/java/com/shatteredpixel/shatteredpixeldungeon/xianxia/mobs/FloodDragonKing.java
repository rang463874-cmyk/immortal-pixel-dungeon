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
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;

import java.util.ArrayList;

//Xianxia: 교룡왕 (flood dragon king), the yao boss of floor 30. Tail sweeps around it, rolling torrents that
//leave water behind, calls wolves and hawks; enraged, it heals while it lies in water.
//0.43: law of the dragon's waters (the hero takes x1.3 from it while standing in water, it heals in water from the start),
//a whirlpool that drags everything toward a marked centre and floods it, and at half health three dragon pearls
//(each heals it every turn and together they shield it) that must be broken.
public class FloodDragonKing extends UpperBoss {
	{ spriteClass = NpcSprites.UpFloodDragonKing.class; }
	private static final int TAIL = 0, TORRENT = 1, CALL = 2, WHIRLPOOL = 3;
	private boolean pearls = false;
	@Override public Faction faction() { return Faction.YAO; }
	@Override public int tintColor() { return 0x30A0B0; }
	@Override public float tintScale() { return 1.6f; }
	@Override protected float hpFactor() { return 1.1f; }
	@Override public boolean realmBoss() { return true; }
	@Override protected int skillCount() { return 4; }
	@Override protected String skillKey(int s) { return s == TAIL ? "tail" : s == TORRENT ? "torrent" : s == CALL ? "call" : "whirlpool"; }
	@Override protected int cooldown(int s) { return s == CALL ? 9 : s == WHIRLPOOL ? 6 : 4; }
	@Override protected float lawTaken(Char ch) { return Dungeon.level.water[ch.pos] ? 1.3f : 1f; }
	@Override public int attackProc(Char enemy, int damage) {
		damage = super.attackProc(enemy, damage);
		return Math.round(damage * lawTaken(enemy));
	}
	@Override protected int[] prepare(int s, Char target) {
		if (s == TAIL) return Dungeon.level.distance(pos, target.pos) <= 2 ? donut(1, 2) : null;
		if (s == CALL) return countMinions() < 4 && !freeNeighbours().isEmpty() ? new int[0] : null;
		if (s == WHIRLPOOL) {
			if (Dungeon.level.distance(pos, target.pos) > 7) return null;
			ArrayList<Integer> cells = new ArrayList<>();
			addIfOpen(cells, target.pos);
			for (int d : PathFinder.NEIGHBOURS8) addIfOpen(cells, target.pos + d);
			cells.remove((Integer) pos);
			return toArray(cells);
		}
		return null;
	}
	@Override protected int[][] prepareWaves(int s, Char target) {
		if (s != TORRENT) return null;
		if (Dungeon.level.distance(pos, target.pos) < 2) return new int[0][];
		return bandWaves(target.pos, 9, 2);
	}
	private void flood(int c) {
		int t = Dungeon.level.map[c];
		if (t == Terrain.EMPTY || t == Terrain.GRASS || t == Terrain.EMPTY_DECO || t == Terrain.HIGH_GRASS || t == Terrain.FURROWED_GRASS) {
			Dungeon.level.set(c, Terrain.WATER);
			GameScene.updateMap(c);
		}
	}
	@Override protected void release(int s, int[] cells) {
		if (s == TAIL) {
			for (int c : cells) {
				Char ch = strike(c, 1.2f);
				if (ch != null && ch.isAlive()) Buff.prolong(ch, Cripple.class, 3f);
				CellEmitter.get(c).burst(Speck.factory(Speck.DUST), 3);
			}
		} else if (s == TORRENT) {
			for (int c : cells) {
				strike(c, 1f);
				flood(c);
				CellEmitter.get(c).burst(Speck.factory(Speck.STEAM), 3);
			}
		} else if (s == WHIRLPOOL) {
			int center = cells.length > 0 ? cells[0] : pos;
			for (Char ch : Actor.chars().toArray(new Char[0])) {
				if (ch != this && ch.alignment != alignment && Dungeon.level.distance(ch.pos, center) <= 3) pullToward(ch, center, 2);
			}
			for (int c : cells) {
				strike(c, 1.1f);
				flood(c);
				CellEmitter.get(c).burst(Speck.factory(Speck.STEAM), 4);
			}
		} else {
			ArrayList<Integer> free = freeNeighbours();
			for (int i = 0; i < 2 && !free.isEmpty(); i++) {
				UpperMob m = Random.Int(2) == 0 ? new BloodWolf() : new ThunderHawk();
				markMinion(m);
				summon(m, free.remove(Random.Int(free.size())));
			}
		}
	}
	private int pearlsAlive() {
		int n = 0;
		for (Mob m : Dungeon.level.mobs) if (m instanceof DragonPearl && m.isAlive()) n++;
		return n;
	}
	@Override protected void onEnraged() {
		if (pearls) return;
		pearls = true;
		ArrayList<Integer> spots = new ArrayList<>();
		for (int c = 0; c < Dungeon.level.length(); c++) {
			int d = Dungeon.level.distance(pos, c);
			if (d >= 3 && d <= 6 && Dungeon.level.passable[c] && Actor.findChar(c) == null) spots.add(c);
		}
		for (int i = 0; i < 3 && !spots.isEmpty(); i++) {
			DragonPearl p = new DragonPearl();
			p.HT = p.HP = Math.max(20, HT / 15);
			p.pos = spots.remove(Random.Int(spots.size()));
			Buff.affect(p, BossMinion.class);
			GameScene.add(p, 1f);
		}
		yell(Messages.get(FloodDragonKing.class, "pearls"));
	}
	@Override public void damage(int dmg, Object src) {
		if (pearlsAlive() > 0 && !(src instanceof DragonPearl)) dmg = Math.round(dmg * 0.7f);
		super.damage(dmg, src);
	}
	@Override protected boolean act() {
		if (isAlive() && HP < HT) {
			int heal = 0;
			if (Dungeon.level.water[pos]) heal += Math.max(1, HT / (enraged() ? 50 : 100));
			heal += pearlsAlive() * Math.max(1, HT / 200);
			if (heal > 0) {
				HP = Math.min(HT, HP + heal);
				if (sprite != null) sprite.emitter().burst(Speck.factory(Speck.HEALING), 1);
			}
		}
		return super.act();
	}
	@Override public void storeInBundle(Bundle b) { super.storeInBundle(b); b.put("pearls", pearls); }
	@Override public void restoreFromBundle(Bundle b) { super.restoreFromBundle(b); pearls = b.getBoolean("pearls"); }

	/** 용주: a dragon pearl that feeds the king while it stands */
	public static class DragonPearl extends Mob {
		{
			spriteClass = PearlSprite.class;
			properties.add(Property.IMMOVABLE);
			properties.add(Property.INORGANIC);
			state = PASSIVE;
			EXP = 0;
			lootChance = 0;
			maxLvl = -1;
			HT = HP = 40;
		}
		@Override protected boolean act() { spend(TICK); return true; }
		@Override public int defenseSkill(Char enemy) { return 0; }
		@Override public String name() { return Messages.get(FloodDragonKing.class, "pearl_name"); }
		@Override public String description() { return Messages.get(FloodDragonKing.class, "pearl_desc"); }
		@Override public void die(Object cause) {
			super.die(cause);
			CellEmitter.get(pos).burst(Speck.factory(Speck.STEAM), 8);
		}
	}

	public static class PearlSprite extends NpcSprites.RiftCore {
		@Override public void resetColor() { super.resetColor(); tint(0x40C0FF, 0.5f); }
	}
}
