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
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.FlameParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

/**
 * Xianxia 0.46: 업장 화신, the hero's karma given a body. In runs at karma level >= 3 one waits out of sight on the first
 * visit of floors 3/8/13/18/23 and 28/32/36/40 (a mirror demon copy without braziers, tougher with the level). Slain, it
 * leaves karma crystals and, from level 5, the karma method once per run.
 * 0.47: its own telegraphed skills (marked one turn ahead, released on its next act): LOTUS (a plus of radius 2 on the
 * hero's tile, x1.3 + burning), CHAIN (a line up to 6 to the hero: pulled beside it, cripple + weakness), RETRIBUTION
 * (3 acts of throwing half of every blow back at its striker, no telegraph but a warning), and below half health WAVE
 * (a ring 2..3 around itself, x1.5; standing next to it is safe). Cooldowns shrink from karma level 7.
 */
public class KarmaAvatar extends LowerEvents.MirrorDemon {

	public static final int LEVEL = 3, METHOD_LEVEL = 5;

	@Override public boolean shielded() { return false; }
	@Override public int tintColor() { return 0x801020; }
	@Override public float tintStrength() { return 0.7f; }
	@Override public String name() { return Messages.get(KarmaAvatar.class, "name"); }
	@Override public String description() { return Messages.get(KarmaAvatar.class, "desc") + Messages.get(KarmaAvatar.class, "skills"); }

	private static final int NONE = 0, LOTUS = 1, CHAIN = 2, WAVE = 3;
	private static final int CHAIN_REACH = 6;

	private int pendingSkill = NONE;
	private int[] pending = null;
	private int cd = 2, reflect = 0;

	private int skillCooldown() {
		return Karma.level() >= 7 ? 3 : 4;
	}

	@Override
	protected boolean act() {
		if (pending != null && pendingSkill != NONE) {
			if (paralysed > 0) {
				pending = null;
				pendingSkill = NONE;
			} else {
				release();
				spend(attackDelay());
				return true;
			}
		}
		if (cd > 0) cd--;
		if (reflect > 0) reflect--;
		return super.act();
	}

	private int[] chainLine(Char enemy) {
		Ballistica b = new Ballistica(pos, enemy.pos, Ballistica.STOP_SOLID | Ballistica.STOP_TARGET);
		ArrayList<Integer> cells = new ArrayList<>();
		for (int i = 1; i < b.path.size() && i <= b.dist && cells.size() < CHAIN_REACH; i++) {
			int c = b.path.get(i);
			if (Dungeon.level.solid[c]) break;
			cells.add(c);
		}
		if (!cells.contains(enemy.pos)) return null;
		return toArray(cells);
	}

	private static int[] toArray(ArrayList<Integer> cells) {
		int[] out = new int[cells.size()];
		for (int i = 0; i < out.length; i++) out[i] = cells.get(i);
		return out;
	}

	private int[] lotus(Char enemy) {
		ArrayList<Integer> cells = new ArrayList<>();
		cells.add(enemy.pos);
		int w = Dungeon.level.width();
		int[] dirs = {-1, 1, -w, w};
		for (int d : dirs) {
			int c = enemy.pos;
			for (int i = 0; i < 2; i++) {
				c += d;
				if (c < 0 || c >= Dungeon.level.length() || Dungeon.level.solid[c]) break;
				cells.add(c);
			}
		}
		return toArray(cells);
	}

	private int[] wave() {
		ArrayList<Integer> cells = new ArrayList<>();
		for (int c = 0; c < Dungeon.level.length(); c++) {
			int d = Dungeon.level.distance(pos, c);
			if (d >= 2 && d <= 3 && !Dungeon.level.solid[c]) cells.add(c);
		}
		return toArray(cells);
	}

	@Override
	protected boolean canAttack(Char enemy) {
		return super.canAttack(enemy) || (cd <= 0 && enemy != null && Dungeon.level.distance(pos, enemy.pos) <= CHAIN_REACH
				&& chainLine(enemy) != null);
	}

	@Override
	protected boolean doAttack(Char enemy) {
		if (cd <= 0 && enemy != null && paralysed <= 0) {
			boolean adjacent = Dungeon.level.adjacent(pos, enemy.pos);
			ArrayList<Integer> options = new ArrayList<>();
			if (!adjacent && chainLine(enemy) != null) options.add(CHAIN);
			if (Dungeon.level.distance(pos, enemy.pos) <= 4) options.add(LOTUS);
			if (HP < HT / 2 && Dungeon.level.distance(pos, enemy.pos) <= 3) options.add(WAVE);
			if (reflect <= 0 && HP < HT * 3 / 4) options.add(NONE); //retribution
			if (!options.isEmpty() && (!adjacent || Random.Int(3) != 0)) {
				int pick = options.get(Random.Int(options.size()));
				cd = skillCooldown();
				if (sprite != null) sprite.turnTo(pos, enemy.pos);
				if (pick == NONE) {
					reflect = 3;
					LowerMobs.say(this, CharSprite.WARNING, "retribution");
					GLog.w(Messages.get(KarmaAvatar.class, "retribution_warn"));
				} else {
					pendingSkill = pick;
					pending = pick == CHAIN ? chainLine(enemy) : pick == LOTUS ? lotus(enemy) : wave();
					for (int c : pending) mark(c);
					LowerMobs.say(this, CharSprite.WARNING, pick == CHAIN ? "chain" : pick == LOTUS ? "lotus" : "wave");
				}
				spend(attackDelay());
				return true;
			}
		}
		return super.doAttack(enemy);
	}

	private void release() {
		int[] cells = pending;
		int skill = pendingSkill;
		pending = null;
		pendingSkill = NONE;
		for (int c : cells) {
			if (Dungeon.level.heroFOV[c]) {
				if (skill == WAVE) CellEmitter.get(c).burst(ShadowParticle.UP, 4);
				else CellEmitter.get(c).burst(FlameParticle.FACTORY, skill == CHAIN ? 2 : 5);
			}
		}
		for (int c : cells) {
			Char ch = Actor.findChar(c);
			if (!LowerMobs.foeOf(this, ch)) continue;
			float mult = skill == WAVE ? 1.5f : skill == LOTUS ? 1.3f : 0.8f;
			LowerMobs.hurt(this, ch, Math.round(damageRoll() * mult) - ch.drRoll());
			if (!ch.isAlive()) continue;
			if (skill == LOTUS) Buff.affect(ch, Burning.class).reignite(ch);
			if (skill == CHAIN) {
				pullBeside(ch);
				Buff.prolong(ch, Cripple.class, 2f);
				Buff.prolong(ch, Weakness.class, 4f);
			}
		}
	}

	private void pullBeside(Char ch) {
		if (ch.properties().contains(Char.Property.IMMOVABLE) || Dungeon.level.adjacent(pos, ch.pos)) return;
		int best = -1;
		for (int o : PathFinder.NEIGHBOURS8) {
			int c = pos + o;
			if (c < 0 || c >= Dungeon.level.length() || !Dungeon.level.passable[c] || Actor.findChar(c) != null) continue;
			if (best < 0 || Dungeon.level.distance(c, ch.pos) < Dungeon.level.distance(best, ch.pos)) best = c;
		}
		if (best < 0) return;
		if (ch.sprite != null) ch.sprite.move(ch.pos, best);
		ch.move(best);
		Dungeon.level.occupyCell(ch);
		if (ch == Dungeon.hero) Dungeon.observe();
	}

	@Override
	public void damage(int dmg, Object src) {
		super.damage(dmg, src);
		if (reflect > 0 && dmg > 0 && src instanceof Char && LowerMobs.foeOf(this, (Char) src)) {
			Char s = (Char) src;
			LowerMobs.hurt(this, s, dmg / 2);
			if (s.sprite != null && s.sprite.visible) s.sprite.showStatus(CharSprite.NEGATIVE, Messages.get(KarmaAvatar.class, "reflected"));
		}
	}

	@Override
	public void storeInBundle(Bundle b) {
		super.storeInBundle(b);
		b.put("k_skill", pendingSkill);
		if (pending != null) b.put("k_pending", pending);
		b.put("k_cd", cd);
		b.put("k_reflect", reflect);
	}

	@Override
	public void restoreFromBundle(Bundle b) {
		super.restoreFromBundle(b);
		pendingSkill = b.getInt("k_skill");
		pending = b.contains("k_pending") ? b.getIntArray("k_pending") : null;
		cd = b.getInt("k_cd");
		reflect = b.getInt("k_reflect");
	}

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
