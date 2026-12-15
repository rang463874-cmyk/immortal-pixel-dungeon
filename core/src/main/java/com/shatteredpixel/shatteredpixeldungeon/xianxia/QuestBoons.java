/*
 * Xianxia Dungeon, a mod of Shattered Pixel Dungeon (GPLv3).
 */

package com.shatteredpixel.shatteredpixeldungeon.xianxia;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfForce;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.items.DaoLoot;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.items.Elixir;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.items.RecipeScroll;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.items.Treasure;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

/**
 * 0.37 (owner): the four vanilla quests reworked in xianxia style. This invisible hero buff keeps what they leave behind
 * for good (the Buddhist's laid-to-rest soul, the ghost cultivator's gathered one, the smith's claw grinding) and the
 * smith's treasure-service counters; the static helpers make the quest rewards (seeded by the floor, so reopening a
 * reward window never rerolls them).
 */
public class QuestBoons extends Buff {

	{
		type = buffType.NEUTRAL;
		revivePersists = true;
	}

	/** permanent meditation bonus (the Buddhist's 천도) */
	public float meditation = 0f;
	/** permanent extra soul slots (the ghost cultivator's 거두기) */
	public int souls = 0;
	/** permanent unarmed damage (the yao's claw grinding at the smith) */
	public int claws = 0;
	/** the smith's treasure services: refinements and forgings bought, the one-time forge lesson */
	public int refines = 0;
	public int forges = 0;
	public boolean smithTaught = false;

	@Override
	public boolean act() {
		spend(TICK * 1000);
		return true;
	}

	public static QuestBoons get(Hero h) {
		QuestBoons b = h.buff(QuestBoons.class);
		return b != null ? b : Buff.affect(h, QuestBoons.class);
	}

	private static QuestBoons peek(Hero h) {
		return h == null ? null : h.buff(QuestBoons.class);
	}

	/** which greeting the quest NPCs use: orthodox (and Buddhist), demonic (and ghost), yao, wanderer */
	public static String path(Hero h) {
		switch (h.heroClass) {
			case DEMONIC: case GHOST: return "demonic";
			case YAO: return "yao";
			case WANDERER: return "wanderer";
			default: return "orthodox";
		}
	}

	// ---- hooks ----

	public static float meditationMult(Hero h) {
		QuestBoons b = peek(h);
		return b == null ? 1f : 1f + b.meditation;
	}

	public static int extraSouls(Hero h) {
		QuestBoons b = peek(h);
		return b == null ? 0 : b.souls;
	}

	public static int unarmed(Hero h) {
		QuestBoons b = peek(h);
		return b == null || b.claws == 0 || !RingOfForce.fightingUnarmed(h) ? 0 : b.claws;
	}

	// ---- rewards ----

	private static long seed(int salt) {
		return Dungeon.seed + 7919L * Dungeon.depth + salt;
	}

	/** the outer disciple's entry method (a grade 0 manual), two pills when the hero already knows it */
	public static Item ghostManual() {
		Random.pushGenerator(seed(31));
		try {
			com.shatteredpixel.shatteredpixeldungeon.xianxia.items.MethodManual m = DaoLoot.method(0);
			if (Dungeon.hero != null && DaoBook.get(Dungeon.hero).knows(m.method)) {
				//every grade 0 method already known: two pills instead
				Item pill = Elixir.randomPill();
				pill.quantity(2);
				return pill;
			}
			return m;
		} finally {
			Random.popGenerator();
		}
	}

	/** the reclusive alchemist's battle treasure (grade 1..2 on the prison floors) */
	public static Item alchemistTreasure() {
		Random.pushGenerator(seed(47));
		try {
			Item t = Treasure.random(Dungeon.depth, 0);
			t.identify(false);
			return t;
		} finally {
			Random.popGenerator();
		}
	}

	/** the reclusive alchemist's secret recipe (null when the hero knows them all) */
	public static Item alchemistRecipe() {
		Random.pushGenerator(seed(53));
		try {
			return RecipeScroll.random(-1);
		} finally {
			Random.popGenerator();
		}
	}

	/** what comes with either of the alchemist's rewards: a pill, alchemy experience, and for a wanderer a second recipe */
	public static void alchemistExtras(Hero h) {
		Item pill = Elixir.randomPill();
		if (!pill.doPickUp(h)) Dungeon.level.drop(pill, h.pos).sprite.drop();
		ArtsBook.get(h).addExp(Art.ALCHEMY, 30);
		if (h.heroClass == HeroClass.WANDERER) {
			Item r = RecipeScroll.random(-1);
			if (r != null && !r.doPickUp(h)) Dungeon.level.drop(r, h.pos).sprite.drop();
		}
	}

	/** the outer disciple laid to rest by the Buddhist: karma -10, meditation +5% for good */
	public static void layToRest(Hero h) {
		Lineage.Karma k = h.buff(Lineage.Karma.class);
		if (k != null) k.karma = Math.max(0, k.karma - 10);
		get(h).meditation += 0.05f;
	}

	/** the outer disciple gathered by the ghost cultivator: one more soul slot for good, and the soul itself */
	public static void gatherSoul(Hero h) {
		get(h).souls++;
		Lineage.Souls s = h.buff(Lineage.Souls.class);
		if (s == null) s = Buff.affect(h, Lineage.Souls.class);
		s.souls = Math.min(Lineage.Souls.max(h), s.souls + 1);
	}

	/** the smith's first service teaches a little of the forge (weapon art, there is no forging art) */
	public static void smithLesson(Hero h) {
		QuestBoons b = get(h);
		if (b.smithTaught) return;
		b.smithTaught = true;
		ArtsBook.get(h).addExp(Art.WEAPONRY, 20);
	}

	public static final int CLAW_BONUS = 2;
	public static final int FORGE_COST = 2000;

	public static int refineCost(Hero h) {
		QuestBoons b = peek(h);
		return 1000 + 1000 * (b == null ? 0 : b.refines);
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("meditation", meditation);
		bundle.put("souls", souls);
		bundle.put("claws", claws);
		bundle.put("refines", refines);
		bundle.put("forges", forges);
		bundle.put("smith_taught", smithTaught);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		meditation = bundle.getFloat("meditation");
		souls = bundle.getInt("souls");
		claws = bundle.getInt("claws");
		refines = bundle.getInt("refines");
		forges = bundle.getInt("forges");
		smithTaught = bundle.getBoolean("smith_taught");
	}
}
