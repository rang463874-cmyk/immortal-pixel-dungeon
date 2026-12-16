/*
 * Xianxia Dungeon, a mod of Shattered Pixel Dungeon (GPLv3).
 */

package com.shatteredpixel.shatteredpixeldungeon.xianxia;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.items.SpiritPill;
import com.watabou.noosa.Game;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

/**
 * Xianxia: 출신 (origins), unlocked by rebirth (Rebirth.Content.ORIGIN). Added unchosen by initHero; on the run's
 * first turn XianxiaHooks.tick opens the choice. Each origin is a small trade: a strength and a weakness.
 */
public class Origin extends Buff {

	public enum Kind {
		COMMONER(2),     //no change
		CLAN(2),         //clan scion: pills, gold and medicine at the start; meditation -10%
		HERMIT(2),       //hermit's disciple: meditation +30%, arts +15%; max HP -10%
		SECT(2),         //demonic sect: damage +10%, kill exp +50%; meditation -15%
		HALFBLOOD(2),    //half yao blood: max HP +15%, armor +0..2; techniques -10%
		GREAT(2),        //reborn great power: max qi +25%, techniques +15%; tribulation +30%
		//0.28 (owner: more origins unlocked by rebirth; Claude's picks), later ones need more rebirths
		MERCHANT(3),     //merchant house: gold +30%, shop prices -15%, 500 gold; max HP -5%
		ALCHEMIST(3),    //alchemist family: pills +20%, alchemy art +30%, three pills; damage -10%
		SWORD_HEIR(4),   //heir of a sword tomb: damage +15%, accuracy +10%; max qi -20%
		THUNDER_BORN(4), //born in a tribulation's storm: tribulation strikes -25%, armor +0..1; meditation -10%
		IMMORTAL_VEIN(5),//an immortal's bloodline: lifespan +50%, meditation +20%; kill exp -30%
		EXILE(6),        //exiled from the heavens: meditation +40%, max qi +25%, techniques +10%; tribulation +40%, max HP -10%
		//0.29 (owner: still more origins; Claude's picks)
		ORPHAN(3),       //street orphan: kill exp +25%, evasion +10%; max HP -5%, starts with no gold
		HUNTER(3),       //mountain hunter: accuracy +15%, hunger -30%; techniques -10%
		TEMPLE(4),       //temple-raised: damage taken -10%, regeneration +30%; damage -10%
		GHOST_BORN(4),   //born of a ghost: evasion +15%, max qi +15%; max HP -15%
		LAST_HEIR(5),    //last of a slaughtered clan: damage +20%, kill exp +20%; tribulation +20%, shop prices +20%
		//0.46: opened by the run's karma level, not by rebirths
		KARMA_BEARER(99),//bearer of karma: damage, max HP and meditation +3% per karma level; lifespan -25%
		DRAGON_VEIN(7);  //true dragon blood: max HP +20%, damage +10%, techniques +10%, lifespan +30%; meditation -25%

		public final int rebirths;

		Kind(int rebirths) { this.rebirths = rebirths; }

		public boolean unlocked() {
			if (this == KARMA_BEARER) return Karma.level() >= 6;
			return com.watabou.utils.DeviceCompat.isDebug() || Rebirth.count() >= rebirths;
		}

		public String title() { return Messages.get(Origin.class, "o_" + name().toLowerCase()); }
		public String desc() { return Messages.get(Origin.class, "o_" + name().toLowerCase() + "_desc"); }
	}

	{
		type = buffType.NEUTRAL;
		revivePersists = true;
	}

	public Kind kind = Kind.COMMONER;
	public boolean chosen = false;

	//the buff the open window is for; a reloaded save has a new buff and asks again
	private static Origin askingFor = null;

	public static Kind of(Char ch) {
		Origin o = ch == null ? null : ch.buff(Origin.class);
		return o == null ? Kind.COMMONER : o.kind;
	}

	public static float hpMult(Char ch) {
		switch (of(ch)) {
			case HERMIT: return 0.9f;
			case HALFBLOOD: return 1.15f;
			case MERCHANT: return 0.95f;
			case EXILE: return 0.9f;
			case ORPHAN: return 0.95f;
			case GHOST_BORN: return 0.85f;
			case DRAGON_VEIN: return 1.2f;
			case KARMA_BEARER: return 1f + 0.03f * Karma.level();
			default: return 1f;
		}
	}

	public static float damageMult(Char ch) {
		switch (of(ch)) {
			case SECT: return 1.1f;
			case ALCHEMIST: return 0.9f;
			case SWORD_HEIR: return 1.15f;
			case TEMPLE: return 0.9f;
			case LAST_HEIR: return 1.2f;
			case DRAGON_VEIN: return 1.1f;
			case KARMA_BEARER: return 1f + 0.03f * Karma.level();
			default: return 1f;
		}
	}

	public static float accuracyMult(Char ch) {
		switch (of(ch)) {
			case SWORD_HEIR: return 1.1f;
			case HUNTER: return 1.15f;
			default: return 1f;
		}
	}
	public static float goldMult(Char ch) { return of(ch) == Kind.MERCHANT ? 1.3f : 1f; }
	public static float shopMult(Char ch) {
		switch (of(ch)) {
			case MERCHANT: return 0.85f;
			case LAST_HEIR: return 1.2f;
			default: return 1f;
		}
	}
	public static float pillMult(Char ch) { return of(ch) == Kind.ALCHEMIST ? 1.2f : 1f; }
	public static float lifeShare(Char ch) {
		switch (of(ch)) {
			case IMMORTAL_VEIN: return 0.5f;
			case DRAGON_VEIN: return 0.3f;
			case KARMA_BEARER: return -0.25f;
			default: return 0f;
		}
	}

	/** 0.29: inside Destiny.evasionMult */
	public static float evasionMult(Char ch) {
		switch (of(ch)) {
			case ORPHAN: return 1.1f;
			case GHOST_BORN: return 1.15f;
			default: return 1f;
		}
	}
	/** 0.29: inside Destiny.takenMult */
	public static float takenMult(Char ch) { return of(ch) == Kind.TEMPLE ? 0.9f : 1f; }
	/** 0.29: inside Destiny.hungerDelay (larger = slower hunger) */
	public static float hungerDelay(Char ch) { return of(ch) == Kind.HUNTER ? 1f / 0.7f : 1f; }
	/** 0.29: inside Destiny.regenDelay (larger = slower regen) */
	public static float regenDelay(Char ch) { return of(ch) == Kind.TEMPLE ? 1f / 1.3f : 1f; }

	public static float meditationMult(Char ch) {
		switch (of(ch)) {
			case CLAN: return 0.9f;
			case HERMIT: return 1.3f;
			case SECT: return 0.85f;
			case THUNDER_BORN: return 0.9f;
			case IMMORTAL_VEIN: return 1.2f;
			case EXILE: return 1.4f;
			case DRAGON_VEIN: return 0.75f;
			case KARMA_BEARER: return 1f + 0.03f * Karma.level();
			default: return 1f;
		}
	}

	public static float killExpMult(Char ch) {
		switch (of(ch)) {
			case SECT: return 1.5f;
			case IMMORTAL_VEIN: return 0.7f;
			case ORPHAN: return 1.25f;
			case LAST_HEIR: return 1.2f;
			default: return 1f;
		}
	}

	public static float artsMult(Char ch) { return of(ch) == Kind.HERMIT ? 1.15f : 1f; }

	/** 0.28: per art (the alchemist family's alchemy) */
	public static float artsMult(Char ch, Art a) {
		return artsMult(ch) * (of(ch) == Kind.ALCHEMIST && a == Art.ALCHEMY ? 1.3f : 1f);
	}

	public static float qiMult(Char ch) {
		switch (of(ch)) {
			case GREAT: case EXILE: return 1.25f;
			case SWORD_HEIR: return 0.8f;
			case GHOST_BORN: return 1.15f;
			default: return 1f;
		}
	}

	public static float techniqueMult(Char ch) {
		switch (of(ch)) {
			case HALFBLOOD: return 0.9f;
			case GREAT: return 1.15f;
			case EXILE: return 1.1f;
			case HUNTER: return 0.9f;
			case DRAGON_VEIN: return 1.1f;
			default: return 1f;
		}
	}

	public static int armor(Char ch) {
		switch (of(ch)) {
			case HALFBLOOD: return Random.IntRange(0, 2);
			case THUNDER_BORN: return Random.IntRange(0, 1);
			default: return 0;
		}
	}

	public static float tribulationMult(Char ch) {
		switch (of(ch)) {
			case GREAT: return 1.3f;
			case THUNDER_BORN: return 0.75f;
			case EXILE: return 1.4f;
			case LAST_HEIR: return 1.2f;
			default: return 1f;
		}
	}

	/** initHero: the choice is still to come */
	public static void onInitHero(Hero h) {
		if (Rebirth.unlocked(Rebirth.Content.ORIGIN)) Buff.affect(h, Origin.class);
	}

	/** every hero turn (XianxiaHooks.tick) */
	public static void tick(Hero h) {
		Origin o = h.buff(Origin.class);
		if (o == null || o.chosen || askingFor == o) return;
		askingFor = o;
		Game.runOnRenderThread(() -> GameScene.show(new WndOrigin(k -> {
			askingFor = null;
			o.choose(k);
		})));
	}

	private void choose(Kind k) {
		kind = k;
		chosen = true;
		Hero h = (Hero) target;
		if (k == Kind.CLAN) {
			if (XianxiaChallenges.pillsAllowed()) new SpiritPill().quantity(3).collect();
			PotionOfHealing heal = new PotionOfHealing();
			heal.identify();
			heal.quantity(2).collect();
			Dungeon.gold += 300;
		} else if (k == Kind.MERCHANT) {
			Dungeon.gold += 500;
		} else if (k == Kind.ORPHAN) {
			Dungeon.gold = 0;
		} else if (k == Kind.ALCHEMIST && XianxiaChallenges.pillsAllowed()) {
			for (int i = 0; i < 3; i++) {
				com.shatteredpixel.shatteredpixeldungeon.items.Item p = com.shatteredpixel.shatteredpixeldungeon.xianxia.items.Elixir.randomPill();
				if (p != null && !p.collect()) Dungeon.level.drop(p, h.pos);
			}
		}
		h.updateHT(false);
		Qi.get(h);
		GLog.p(Messages.get(Origin.class, "chosen", k.title()));
	}

	/** for the manual's description */
	public String summary() {
		return Messages.get(this, "summary", kind.title()) + "\n" + kind.desc();
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("kind", kind.name());
		bundle.put("chosen", chosen);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		try {
			kind = Kind.valueOf(bundle.getString("kind"));
		} catch (Exception e) {
			kind = Kind.COMMONER;
		}
		chosen = bundle.getBoolean("chosen");
	}
}
