package com.shatteredpixel.shatteredpixeldungeon.xianxia.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChampionEnemy;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vulnerable;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.NPC;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.Qi;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.XianxiaChallenges;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.XianxiaHooks;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.items.DaoLoot;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.items.Elixir;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.items.SpiritHerb;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.items.SpiritPill;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.items.Talisman;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.items.Treasure;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Collections;

/**
 * 0.42 (owner): elite monsters (정예). Ordinary monsters of the regular floors may spawn with one or more affixes
 * (from floor 3, more often deeper, up to three in the upper realm). An elite has more health, a "정예" prefix and the
 * affixes' names, gives more exp and drops extra loot. Each affix is its own ChampionEnemy subclass (Char.buff matches
 * exact classes), the {@link Mark} keeps the count and the health boost.
 * Also: the upper realm's monsters ignore part of the hero's armor ({@link #drPierce}).
 */
public class Elites {

	public static final Class<?>[] AFFIXES = {Ironhide.class, Frenzy.class, Vampiric.class, Sunder.class, Thunder.class,
			Venom.class, Regen.class, QiDrain.class, Swift.class};

	/** chance that a new monster of this depth is an elite */
	public static float chance(int depth) {
		return Math.min(0.6f, baseChance(depth) * com.shatteredpixel.shatteredpixeldungeon.xianxia.Karma.eliteMult()); //0.45
	}

	static float baseChance(int depth) {
		if (depth < 3) return 0f;
		if (XianxiaHooks.isUpper(depth)) return Math.min(0.40f, 0.22f + 0.01f * (depth - XianxiaHooks.UPPER_FIRST));
		return Math.min(0.20f, 0.04f + 0.006f * depth);
	}

	static int affixCount(int depth) {
		int n = 1;
		if (XianxiaHooks.isUpper(depth)) {
			if (depth >= 31 && Random.Float() < 0.4f) n++;
			if (depth >= 39 && Random.Float() < 0.2f) n++;
		} else if (depth >= 16 && Random.Float() < 0.25f) n++;
		return n;
	}

	/** Level.createMob: maybe make the new monster an elite */
	public static void roll(Mob m) {
		Hero h = Dungeon.hero;
		if (h == null || !h.heroClass.isXianxia() || m == null) return;
		if (m instanceof NPC || m.alignment != Char.Alignment.ENEMY) return;
		if (m.properties().contains(Char.Property.BOSS) || m.properties().contains(Char.Property.MINIBOSS)) return;
		if (m.buff(ChampionEnemy.class) != null) return;
		int d = Dungeon.depth;
		if (Random.Float() >= chance(d)) return;
		make(m, affixCount(d));
	}

	/** turns a monster into an elite with n different affixes (also the dev menu) */
	@SuppressWarnings("unchecked")
	public static void make(Mob m, int n) {
		ArrayList<Class<?>> pool = new ArrayList<>();
		Collections.addAll(pool, AFFIXES);
		Random.shuffle(pool);
		n = Math.max(1, Math.min(3, n));
		float hpMult = 1.5f + 0.3f * (n - 1);
		for (int i = 0; i < n; i++) {
			Class<? extends Affix> c = (Class<? extends Affix>) pool.get(i);
			Affix a = Buff.affect(m, c);
			hpMult *= a.hpFactor();
		}
		Mark mk = Buff.affect(m, Mark.class);
		mk.count = n;
		mk.boost(m, hpMult);
	}

	public static int count(Char ch) {
		Mark m = ch.buff(Mark.class);
		return m == null ? 0 : m.count;
	}

	/** Char.name: "정예 <affixes> <name>" */
	public static String name(Char ch, String base) {
		if (ch.buff(Mark.class) == null) return base;
		StringBuilder sb = new StringBuilder();
		for (Buff b : ch.buffs()) {
			if (b instanceof Affix) sb.append(((Affix) b).shortName()).append(' ');
		}
		return Messages.get(Elites.class, "prefix", sb.toString().trim(), base);
	}

	/** Mob.die: an elite gives more exp (x1.5 per affix on top of one) */
	public static int exp(Mob m, int exp) {
		int n = count(m);
		return n == 0 ? exp : Math.round(exp * (1f + 1.5f * n));
	}

	/** XianxiaHooks.onEnemyDeath: an elite's extra loot */
	public static void onDeath(Mob m) {
		int n = count(m);
		if (n == 0 || Dungeon.level == null || Dungeon.level.solid[m.pos]) return;
		boolean upper = XianxiaHooks.isUpper(Dungeon.depth);
		boolean pills = XianxiaChallenges.pillsAllowed();
		for (int i = 0; i < n; i++) {
			switch (Random.Int(4)) {
				case 0: if (pills) { XianxiaHooks.dropAt(Elixir.randomPill(), m.pos); break; }
				case 1: if (pills) { XianxiaHooks.dropAt(SpiritHerb.randomHerb(), m.pos); break; }
				case 2: XianxiaHooks.dropAt(Talisman.randomTalisman(), m.pos); break;
				default: XianxiaHooks.dropAt(DaoLoot.random(Dungeon.depth, 0), m.pos); break;
			}
		}
		if (pills && Random.Float() < (upper ? 0.3f : 0.15f) * n) XianxiaHooks.dropAt(new SpiritPill(), m.pos);
		if (Random.Float() < 0.06f * n * n) XianxiaHooks.dropAt(Treasure.random(Dungeon.depth, n >= 3 ? 1 : 0), m.pos);
		Qi.get(Dungeon.hero).gain(3f * n);
	}

	/** Char.attack: the share of the hero's armor an enemy's blow ignores */
	public static float drPierce(Char attacker) {
		float p = 0f;
		if (XianxiaHooks.isUpper(Dungeon.depth) && attacker.alignment == Char.Alignment.ENEMY) {
			//0.42 (owner): the upper realm's foes cut through armor: 35% on the first floor, +2% a floor, at most 65%
			p = Math.min(0.65f, 0.35f + 0.02f * (XianxiaHooks.legacyDepth(Dungeon.depth) - XianxiaHooks.UPPER_FIRST));
		}
		if (attacker.buff(Sunder.class) != null) p += 0.4f;
		return Math.min(0.9f, p);
	}

	public static int pierce(Char attacker, Char defender, int dr) {
		if (!(defender instanceof Hero) || dr <= 0) return dr;
		Hero h = (Hero) defender;
		if (!h.heroClass.isXianxia()) return dr;
		float p = drPierce(attacker);
		return p <= 0 ? dr : Math.round(dr * (1f - p));
	}

	// ======================================================================

	/** invisible: the number of affixes and the health boost (applied once) */
	public static class Mark extends Buff {
		{ revivePersists = true; }
		public int count = 1;
		private boolean boosted = false;

		void boost(Char host, float mult) {
			if (boosted) return;
			boosted = true;
			host.HT = Math.max(host.HT + 1, Math.round(host.HT * mult));
			host.HP = host.HT;
		}

		@Override public void storeInBundle(Bundle b) { super.storeInBundle(b); b.put("count", count); b.put("boosted", boosted); }
		@Override public void restoreFromBundle(Bundle b) { super.restoreFromBundle(b); count = b.getInt("count"); boosted = b.getBoolean("boosted"); }
	}

	public static abstract class Affix extends ChampionEnemy {
		float hpFactor() { return 1f; }
		String key() { return getClass().getSimpleName().toLowerCase(); }
		String shortName() { return Messages.get(Elites.class, "a_" + key()); }
		@Override public void fx(boolean on) { if (target.sprite != null) super.fx(on); }
		@Override public String name() { return Messages.get(Elites.class, "buff_name", shortName()); }
		@Override public String desc() { return Messages.get(Elites.class, "d_" + key()); }
		protected int tier() { return Math.max(1, Dungeon.depth / 3); }
	}

	/** 현갑: takes 40% less damage, a bit more health */
	public static class Ironhide extends Affix {
		{ color = 0x8090A0; rays = 4; }
		@Override float hpFactor() { return 1.2f; }
		@Override public float damageTakenFactor() { return 0.6f; }
	}

	/** 광폭: hits 35% harder and aims better */
	public static class Frenzy extends Affix {
		{ color = 0xFF3020; rays = 5; }
		@Override public float meleeDamageFactor() { return 1.35f; }
		@Override public float evasionAndAccuracyFactor() { return 1.1f; }
	}

	/** 흡혈: every blow heals it */
	public static class Vampiric extends Affix {
		{ color = 0xA00020; rays = 3; }
		@Override public void onAttackProc(Char enemy) {
			target.HP = Math.min(target.HT, target.HP + Math.max(2, target.HT / 12));
		}
	}

	/** 파갑: ignores 40% more armor, its blows may leave the target vulnerable */
	public static class Sunder extends Affix {
		{ color = 0xC0C0C0; rays = 6; }
		@Override public float meleeDamageFactor() { return 1.1f; }
		@Override public void onAttackProc(Char enemy) {
			if (Random.Int(4) == 0) Buff.prolong(enemy, Vulnerable.class, 3f);
		}
	}

	/** 뇌령: a blow may stun for a moment */
	public static class Thunder extends Affix {
		{ color = 0x80C0FF; rays = 6; }
		@Override public void onAttackProc(Char enemy) {
			if (Random.Int(5) == 0 && enemy.buff(Paralysis.class) == null) Buff.prolong(enemy, Paralysis.class, 1f);
		}
	}

	/** 맹독: poisons with every blow */
	public static class Venom extends Affix {
		{ color = 0x40C040; rays = 4; }
		@Override public void onAttackProc(Char enemy) {
			Buff.affect(enemy, Poison.class).extend(2 + tier() / 2f);
		}
	}

	/** 불사: heals 3% of its health every turn */
	public static class Regen extends Affix {
		{ color = 0x60FF90; rays = 3; actPriority = BUFF_PRIO; }
		private float part = 0f;
		@Override public boolean act() {
			if (target.isAlive() && target.HP < target.HT) {
				part += target.HT * 0.03f;
				int heal = (int) part;
				part -= heal;
				target.HP = Math.min(target.HT, target.HP + heal);
			}
			spend(TICK);
			return true;
		}
	}

	/** 탈령: its blows tear qi from the hero */
	public static class QiDrain extends Affix {
		{ color = 0xB060FF; rays = 5; }
		@Override public void onAttackProc(Char enemy) {
			if (enemy instanceof Hero && ((Hero) enemy).heroClass.isXianxia()) Qi.get((Hero) enemy).drain(3 + tier() / 2f);
		}
	}

	/** 신속: harder to hit and hits more often */
	public static class Swift extends Affix {
		{ color = 0xFFFF80; rays = 4; }
		@Override public float evasionAndAccuracyFactor() { return 1.3f; }
	}
}
