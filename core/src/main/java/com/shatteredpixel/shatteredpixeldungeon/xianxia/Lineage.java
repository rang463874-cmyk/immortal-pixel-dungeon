/*
 * Xianxia Dungeon, a mod of Shattered Pixel Dungeon (GPLv3).
 */

package com.shatteredpixel.shatteredpixeldungeon.xianxia;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amok;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.Lightning;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.Splash;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.FlameParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.mobs.SpiritSummon;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.DeviceCompat;
import com.watabou.utils.PathFinder;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Collections;

/**
 * Xianxia 0.35 (owner, Dec 15 2026): more playable lineages, all opened by rebirths.
 * - The Buddhist cultivator (불수, HeroClass.BUDDHIST): Buddha power (불력) that fills while resting and when struck;
 *   a sturdy body, exorcism (undead/demonic foes take more) and karma (업보): every life taken that isn't a demon or
 *   a ghost weighs on the heart and slows meditation, and fades with time. Techniques: Vajra body, Buddha light.
 * - The ghost cultivator (귀수, HeroClass.GHOST): yin qi (음기) from kills, souls (혼백) gathered from the dead and spent
 *   on ghost soldiers; a frail body that drinks a little life with each blow. Techniques: raise ghost, ghost wail.
 * - The yao cultivator splits into races (`Race`, picked on the hero select screen): the fox clan (요호족, tails grow
 *   with the realm, charm), the insect clan (충족, venom, swarms), the carp clan (어족, a carp that leaps the dragon gate:
 *   carp -> jiao -> dragon -> true dragon with the realm) and the four sacred beasts' clan (사신수족: azure dragon,
 *   white tiger, vermilion bird, black tortoise). Each race keeps the yao kit and adds a passive and a technique.
 * Numbers and designs are Claude's.
 */
public class Lineage {

	public enum Race {
		FOX(0), INSECT(1), CARP(2), AZURE(3), TIGER(3), PHOENIX(3), TORTOISE(3);

		public final int rebirths;

		Race(int rebirths) {
			this.rebirths = rebirths;
		}

		public boolean unlocked() {
			return DeviceCompat.isDebug() || Rebirth.count() >= rebirths;
		}

		/** one of the four sacred beasts */
		public boolean symbol() {
			return ordinal() >= AZURE.ordinal();
		}

		public String title() {
			return Messages.get(Lineage.class, "race_" + name().toLowerCase());
		}

		public String desc() {
			return Messages.get(Lineage.class, "race_" + name().toLowerCase() + "_desc");
		}
	}

	/** picked on the hero select screen, moved into the buff by onInitHero */
	public static Race pending = null;

	// ---- 0.36.1: the owner's race illustrations ----

	/** the race being looked at in WndYaoRace, shown on the hero select screen; null = the last race picked */
	public static Race previewRace = null;

	private static final String LAST_RACE = "xianxia_last_race";

	public static void remember(Race r) {
		com.shatteredpixel.shatteredpixeldungeon.SPDSettings.put(LAST_RACE, r.name());
	}

	/** the race the yao cultivator's select screen shows */
	public static Race shownRace() {
		if (previewRace != null) return previewRace;
		try {
			return Race.valueOf(com.shatteredpixel.shatteredpixeldungeon.SPDSettings.getString(LAST_RACE, Race.FOX.name()));
		} catch (Exception e) {
			return Race.FOX;
		}
	}

	/** the race's illustration (the carp's by growth stage 0..3), or null if the owner hasn't drawn one */
	public static String splash(Race r, int stage) {
		switch (r) {
			case CARP: return "splashes/yao_carp_" + Math.max(0, Math.min(3, stage)) + ".jpg";
			case AZURE: case TIGER: case PHOENIX: case TORTOISE:
				return "splashes/yao_" + r.name().toLowerCase() + ".jpg";
			default: return null;
		}
	}

	/** where the character stands in the illustration (x share), for portrait screens */
	public static float splashFocus(Race r, int stage) {
		switch (r) {
			case CARP: return new float[]{0.33f, 0.30f, 0.20f, 0.22f}[Math.max(0, Math.min(3, stage))];
			case AZURE: return 0.23f;
			case TIGER: return 0.32f;
			case PHOENIX: return 0.21f;
			case TORTOISE: return 0.17f;
			default: return HeroClass.YAO.splashFocus();
		}
	}

	/** 0.36.2: the hero's sprite sheet: the yao races have their own (the carp's by growth stage) */
	public static String sheet(Hero h) {
		if (h == null) return HeroClass.YAO.spritesheet();
		Race r = race(h);
		if (r == null) return h.heroClass.spritesheet();
		switch (r) {
			case FOX: return "sprites/yao_fox.png";
			case INSECT: return "sprites/yao_insect.png";
			case CARP: return "sprites/yao_carp_" + carpStage(h) + ".png";
			case AZURE: return "sprites/yao_azure.png";
			case TIGER: return "sprites/yao_tiger.png";
			case PHOENIX: return "sprites/yao_phoenix.png";
			case TORTOISE: return "sprites/yao_tortoise.png";
			default: return h.heroClass.spritesheet();
		}
	}

	// ---- the yao bloodline ----

	public static class Blood extends Buff {
		{
			revivePersists = true;
		}

		public Race race = Race.FOX;
		public int stage = -1; //the carp's last announced stage
		private int timer = 0;

		public void set(Race r) {
			race = r;
			immunities.clear();
			if (r == Race.INSECT) immunities.add(Poison.class);
			if (r == Race.PHOENIX) immunities.add(Burning.class);
		}

		@Override
		public boolean act() {
			Hero h = (Hero) target;
			if (race == Race.AZURE && h.HP < h.HT && ++timer >= 6) { //the azure dragon's spring of life
				timer = 0;
				h.HP = Math.min(h.HT, h.HP + 1 + realm(h));
			}
			if (race == Race.CARP) {
				int s = carpStage(h);
				if (stage < 0) stage = s;
				else if (s > stage) {
					stage = s;
					h.updateHT(true);
					GLog.p(Messages.get(Lineage.class, "carp_stage_" + s));
					if (h.sprite != null) {
						h.sprite.showStatus(CharSprite.POSITIVE, Messages.get(Lineage.class, "carp_name_" + s));
						h.sprite.emitter().burst(Speck.factory(Speck.STAR), 12);
					}
					//0.36.1 (owner): the new form's illustration
					final int shown = s;
					com.watabou.noosa.Game.runOnRenderThread(() -> {
						if (h.sprite instanceof com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite)
							((com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite) h.sprite).refreshSheet();
						if (com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon.scene() instanceof GameScene)
							GameScene.show(new WndSplash(splash(Race.CARP, shown),
									Messages.get(Lineage.class, "carp_name_" + shown),
									Messages.get(Lineage.class, "carp_stage_" + shown)));
					});
				}
			}
			spend(TICK);
			return true;
		}

		@Override
		public void storeInBundle(Bundle b) {
			super.storeInBundle(b);
			b.put("race", race.name());
			b.put("stage", stage);
			b.put("timer", timer);
		}

		@Override
		public void restoreFromBundle(Bundle b) {
			super.restoreFromBundle(b);
			try { set(Race.valueOf(b.getString("race"))); } catch (Exception e) { set(Race.FOX); }
			stage = b.getInt("stage");
			timer = b.getInt("timer");
		}
	}

	public static Race race(Hero h) {
		if (h == null || h.heroClass != HeroClass.YAO) return null;
		Blood b = h.buff(Blood.class);
		return b == null ? Race.FOX : b.race;
	}

	private static boolean is(Hero h, Race r) {
		return race(h) == r;
	}

	private static int realm(Hero h) {
		return Realm.of(h.lvl).ordinal();
	}

	/** the fox's tails: one more per realm, nine at most */
	public static int tails(Hero h) {
		return Math.min(9, 1 + realm(h));
	}

	/** the carp's way to the dragon: 0 carp, 1 jiao (from the golden core), 2 dragon (soul formation), 3 true dragon (immortal) */
	public static int carpStage(Hero h) {
		if (Qi.immortal(h)) return 3;
		int r = realm(h);
		return r >= 4 ? 2 : r >= 2 ? 1 : 0;
	}

	private static boolean inWater(Hero h) {
		return Dungeon.level != null && h.pos >= 0 && h.pos < Dungeon.level.length() && Dungeon.level.water[h.pos];
	}

	// ---- karma and souls ----

	/** the Buddhist's karma: lives taken weigh on meditation and fade with time */
	public static class Karma extends Buff {
		{
			type = buffType.NEUTRAL;
			revivePersists = true;
		}

		public static final int MAX = 30, FADE = 40;
		public int karma = 0;
		private int timer = 0;

		@Override
		public boolean act() {
			if (karma > 0 && ++timer >= FADE) {
				timer = 0;
				karma--;
				BuffIndicator.refreshHero();
			}
			spend(TICK);
			return true;
		}

		@Override public int icon() { return karma > 0 ? BuffIndicator.CORRUPT : BuffIndicator.NONE; }
		@Override public void tintIcon(Image icon) { icon.hardlight(0xFFCC55); }
		@Override public String iconTextDisplay() { return Integer.toString(karma); }
		@Override public float iconFadePercent() { return 1f - karma / (float) MAX; }
		@Override public String desc() {
			return Messages.get(this, "desc", karma, MAX, Math.round((1f - meditationMult((Hero) target)) * 100), FADE);
		}

		@Override
		public void storeInBundle(Bundle b) {
			super.storeInBundle(b);
			b.put("karma", karma);
			b.put("timer", timer);
		}

		@Override
		public void restoreFromBundle(Bundle b) {
			super.restoreFromBundle(b);
			karma = b.getInt("karma");
			timer = b.getInt("timer");
		}
	}

	/** the ghost cultivator's souls, gathered from the dead */
	public static class Souls extends Buff {
		{
			type = buffType.POSITIVE;
			revivePersists = true;
		}

		public int souls = 0;

		public static int max(Hero h) {
			return 3 + realm(h) + QuestBoons.extraSouls(h); //0.37: a gathered outer disciple
		}

		@Override public int icon() { return BuffIndicator.CORRUPT; }
		@Override public void tintIcon(Image icon) { icon.hardlight(0x88FFCC); }
		@Override public String iconTextDisplay() { return Integer.toString(souls); }
		@Override public float iconFadePercent() { return 1f - souls / (float) Math.max(1, max((Hero) target)); }
		@Override public String desc() { return Messages.get(this, "desc", souls, max((Hero) target)); }

		@Override
		public void storeInBundle(Bundle b) {
			super.storeInBundle(b);
			b.put("souls", souls);
		}

		@Override
		public void restoreFromBundle(Bundle b) {
			super.restoreFromBundle(b);
			souls = b.getInt("souls");
		}
	}

	public static class Vajra extends FlavourBuff {
		{
			type = buffType.POSITIVE;
			announced = true;
		}
		public static final float TAKEN = 0.5f;
		@Override public int icon() { return BuffIndicator.ARMOR; }
		@Override public void tintIcon(Image icon) { icon.hardlight(0xFFCC55); }
		@Override public float iconFadePercent() { return Math.max(0, 1f - visualcooldown() / 10f); }
		@Override public String desc() { return Messages.get(this, "desc", dispTurns()); }
	}

	public static class Pounce extends FlavourBuff {
		{
			type = buffType.POSITIVE;
			announced = true;
		}
		@Override public int icon() { return BuffIndicator.WEAPON; }
		@Override public void tintIcon(Image icon) { icon.hardlight(0xE0E0FF); }
		@Override public float iconFadePercent() { return Math.max(0, 1f - visualcooldown() / 5f); }
		@Override public String desc() { return Messages.get(this, "desc", dispTurns()); }
	}

	// ---- start and every turn ----

	public static void onInitHero(Hero h) {
		if (h.heroClass == HeroClass.YAO) {
			Buff.affect(h, Blood.class).set(pending != null ? pending : Race.FOX);
		}
		pending = null;
		if (h.heroClass == HeroClass.BUDDHIST) Buff.affect(h, Karma.class);
		if (h.heroClass == HeroClass.GHOST) Buff.affect(h, Souls.class);
	}

	/** XianxiaHooks.tick: older yao saves are of the fox clan */
	public static void tick(Hero h) {
		if (h.heroClass == HeroClass.YAO && h.buff(Blood.class) == null) Buff.affect(h, Blood.class).set(Race.FOX);
	}

	// ---- passives (XianxiaHooks) ----

	public static float hpMult(Hero h) {
		switch (h.heroClass) {
			case BUDDHIST: return 1.1f;
			case GHOST: return 0.9f;
			case YAO: break;
			default: return 1f;
		}
		switch (race(h)) {
			case INSECT: return 0.9f;
			case CARP: return 1f + 0.08f * carpStage(h);
			case TORTOISE: return 1.1f;
			default: return 1f;
		}
	}

	public static float damageMult(Hero h) {
		float m = 1f;
		Race r = race(h);
		if (r == Race.CARP) {
			m *= 1f + 0.06f * carpStage(h);
			if (inWater(h)) m *= 1.2f;
		}
		if (r == Race.TIGER) m *= 1.12f;
		if (h.buff(Pounce.class) != null) m *= 2f;
		return m;
	}

	public static float takenMult(Hero h) {
		float m = 1f;
		if (h.heroClass == HeroClass.BUDDHIST) m *= 0.9f;
		if (h.heroClass == HeroClass.GHOST) m *= 1.05f;
		if (is(h, Race.TORTOISE)) m *= 0.9f;
		if (h.buff(Vajra.class) != null) m *= Vajra.TAKEN;
		return m;
	}

	public static float evasionMult(Hero h) {
		Race r = race(h);
		if (r == Race.FOX) return 1f + 0.03f * tails(h);
		if (r == Race.CARP && inWater(h)) return 1.3f;
		return 1f;
	}

	public static float accuracyMult(Hero h) {
		return is(h, Race.TIGER) ? 1.1f : 1f;
	}

	public static int armor(Hero h) {
		return is(h, Race.TORTOISE) ? Random.IntRange(0, 1 + realm(h)) : 0;
	}

	public static float meditationMult(Hero h) {
		if (h.heroClass == HeroClass.BUDDHIST) {
			Karma k = h.buff(Karma.class);
			return 1.3f - 0.02f * (k == null ? 0 : k.karma);
		}
		if (h.heroClass == HeroClass.GHOST) return 0.9f;
		return 1f;
	}

	private static boolean unclean(Char ch) {
		return Char.hasProp(ch, Char.Property.UNDEAD) || Char.hasProp(ch, Char.Property.DEMONIC);
	}

	private static boolean big(Char ch) {
		return Char.hasProp(ch, Char.Property.BOSS) || Char.hasProp(ch, Char.Property.MINIBOSS);
	}

	/** XianxiaHooks.onHeroHit: a blow landed */
	public static int onHit(Hero h, Char enemy, int dmg) {
		if (h.buff(Pounce.class) != null) Buff.detach(h, Pounce.class);
		if (h.heroClass == HeroClass.BUDDHIST && unclean(enemy)) dmg = Math.round(dmg * 1.25f);
		if (h.heroClass == HeroClass.GHOST && dmg > 0 && h.HP < h.HT) {
			int heal = Math.min(h.HT - h.HP, Math.max(1, Math.round(dmg * 0.05f)));
			h.HP += heal;
			if (h.sprite != null) h.sprite.emitter().burst(ShadowParticle.UP, 2);
		}
		Race r = race(h);
		if (r == Race.INSECT && enemy.isAlive() && !Char.hasProp(enemy, Char.Property.INORGANIC) && Random.Float() < 0.2f) {
			Buff.affect(enemy, Poison.class).extend(2 + realm(h));
		}
		if (r == Race.PHOENIX && enemy.isAlive() && !Char.hasProp(enemy, Char.Property.FIERY) && Random.Float() < 0.15f) {
			Buff.affect(enemy, Burning.class).reignite(enemy);
		}
		return dmg;
	}

	/** XianxiaHooks.onEnemyDeath */
	public static void onKill(Hero h, Mob mob) {
		if (Char.hasProp(mob, Char.Property.INORGANIC)) return;
		if (h.heroClass == HeroClass.BUDDHIST && !unclean(mob) && mob.alignment == Char.Alignment.ENEMY) {
			Karma k = Buff.affect(h, Karma.class);
			if (k.karma < Karma.MAX) k.karma++;
			BuffIndicator.refreshHero();
		}
		if (h.heroClass == HeroClass.GHOST) {
			Souls s = Buff.affect(h, Souls.class);
			if (s.souls < Souls.max(h)) {
				s.souls++;
				if (mob.sprite != null && mob.sprite.visible) mob.sprite.emitter().burst(ShadowParticle.UP, 6);
			}
			BuffIndicator.refreshHero();
		}
	}

	// ---- techniques ----

	/** whether this class/race knows the technique (Technique.known) */
	public static boolean allows(Hero h, Technique t) {
		Race r = race(h);
		switch (t) {
			case FOX_CHARM: return r == Race.FOX;
			case SWARM_CALL: return r == Race.INSECT;
			case TIDE_BREATH: return r == Race.CARP;
			case SACRED_BEAST: return r != null && r.symbol();
			default: return true;
		}
	}

	public static String desc(Hero h, Technique t, float p) {
		String key = t.name();
		switch (t) {
			case VAJRA_BODY: return Messages.get(Technique.class, key + "_desc", Math.round((1 - Vajra.TAKEN) * 100), Math.round(8 * p));
			case BUDDHA_LIGHT: return Messages.get(Technique.class, key + "_desc", 4, Math.round(100 * p), Math.round(15 * p));
			case SOUL_SUMMON: return Messages.get(Technique.class, key + "_desc");
			case GHOST_WAIL: return Messages.get(Technique.class, key + "_desc", 3, Math.round(80 * p), Math.round(4 * p));
			case FOX_CHARM: return Messages.get(Technique.class, key + "_desc", h == null ? 4 : 3 + tails(h) / 2);
			case SWARM_CALL: return Messages.get(Technique.class, key + "_desc", h == null ? 2 : swarmSize(h));
			case TIDE_BREATH: return Messages.get(Technique.class, key + "_desc", Math.round((1.2f + 0.4f * (h == null ? 0 : carpStage(h))) * 100 * p));
			case SACRED_BEAST: {
				Race r = race(h);
				if (r == null || !r.symbol()) r = Race.AZURE;
				return Messages.get(Technique.class, key + "_desc_" + r.name().toLowerCase());
			}
			default: return null;
		}
	}

	private static int swarmSize(Hero h) {
		return Math.min(5, 2 + realm(h) / 2);
	}

	private static int roll(Hero h, float mult) {
		return Math.max(1, Math.round(h.damageRoll() * mult));
	}

	private static ArrayList<Integer> freeAround(int pos) {
		ArrayList<Integer> spots = new ArrayList<>();
		for (int n : PathFinder.NEIGHBOURS8) {
			int c = pos + n;
			if (Dungeon.level.passable[c] && Actor.findChar(c) == null) spots.add(c);
		}
		Collections.shuffle(spots, new java.util.Random(Random.Long()));
		return spots;
	}

	private static ArrayList<Mob> enemiesWithin(Hero h, int r) {
		ArrayList<Mob> list = new ArrayList<>();
		for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
			if (m.alignment == Char.Alignment.ENEMY && Dungeon.level.heroFOV[m.pos] && Dungeon.level.distance(h.pos, m.pos) <= r) list.add(m);
		}
		return list;
	}

	private static void heal(Hero h, int amount) {
		amount = Math.min(h.HT - h.HP, amount);
		if (amount <= 0) return;
		h.HP += amount;
		if (h.sprite != null) h.sprite.emitter().burst(Speck.factory(Speck.HEALING), 2);
	}

	/** Technique.cast: returns false when this technique isn't one of the lineages' */
	public static boolean cast(Hero h, Technique t, int cell, float p) {
		switch (t) {
			case VAJRA_BODY:
				Qi.get(h).pay(t.cost);
				Buff.affect(h, Vajra.class, 8f * p);
				h.sprite.operate(h.pos);
				h.sprite.emitter().burst(Speck.factory(Speck.LIGHT), 8);
				Sample.INSTANCE.play(Assets.Sounds.CHARGEUP);
				h.spendAndNext(1f);
				return true;

			case BUDDHA_LIGHT: {
				Qi.get(h).pay(t.cost);
				for (Mob m : enemiesWithin(h, 4)) {
					m.damage(roll(h, (unclean(m) ? 2.5f : 1f) * p), t);
					if (m.isAlive()) Buff.prolong(m, Blindness.class, 2f);
					if (m.sprite != null) m.sprite.emitter().burst(Speck.factory(Speck.LIGHT), 4);
				}
				heal(h, Math.round(h.HT * 0.15f * p));
				GameScene.flash(0x80FFDD88);
				h.sprite.operate(h.pos);
				Sample.INSTANCE.play(Assets.Sounds.CHARGEUP);
				h.spendAndNext(1f);
				return true;
			}

			case SOUL_SUMMON: {
				Souls s = h.buff(Souls.class);
				if (s == null || s.souls <= 0) {
					GLog.w(Messages.get(Lineage.class, "no_souls"));
					return true;
				}
				ArrayList<Integer> spots = freeAround(h.pos);
				if (spots.isEmpty()) {
					GLog.w(Messages.get(Technique.class, "bad_cell"));
					return true;
				}
				Qi.get(h).pay(t.cost);
				s.souls--;
				SpiritSummon w = new SpiritSummon.Wraith().setup(h, p * (1f + 0.1f * realm(h)));
				w.pos = spots.get(0);
				GameScene.add(w);
				if (w.sprite != null) w.sprite.emitter().burst(ShadowParticle.CURSE, 8);
				Sample.INSTANCE.play(Assets.Sounds.GHOST);
				BuffIndicator.refreshHero();
				h.spendAndNext(1f);
				return true;
			}

			case GHOST_WAIL: {
				Qi.get(h).pay(t.cost);
				for (Mob m : enemiesWithin(h, 3)) {
					m.damage(roll(h, 0.8f * p), t);
					if (m.isAlive() && !big(m)) Buff.affect(m, Terror.class, 4f * p).object = h.id();
					if (m.sprite != null) m.sprite.emitter().burst(ShadowParticle.CURSE, 5);
				}
				h.sprite.centerEmitter().start(ShadowParticle.UP, 0.05f, 10);
				Sample.INSTANCE.play(Assets.Sounds.GHOST);
				PixelScene.shake(1, 0.3f);
				Invisibility.dispel();
				h.spendAndNext(1f);
				return true;
			}

			case FOX_CHARM: {
				Char ch = Actor.findChar(cell);
				if (ch == null || ch == h || ch.alignment != Char.Alignment.ENEMY || !Dungeon.level.heroFOV[cell]) {
					GLog.w(Messages.get(Technique.class, "no_target"));
					return true;
				}
				Qi.get(h).pay(t.cost);
				int turns = 3 + tails(h) / 2;
				if (big(ch)) {
					Buff.prolong(ch, Weakness.class, turns);
					Buff.prolong(ch, Vertigo.class, 2f);
				} else {
					Buff.affect(ch, Charm.class, turns * p).object = h.id();
					if (tails(h) >= 5) Buff.affect(ch, Amok.class, 3f);
				}
				if (ch.sprite != null) ch.sprite.centerEmitter().burst(Speck.factory(Speck.HEART), 6);
				h.sprite.zap(cell);
				Sample.INSTANCE.play(Assets.Sounds.CHARMS);
				h.spendAndNext(1f);
				return true;
			}

			case SWARM_CALL: {
				ArrayList<Integer> spots = freeAround(h.pos);
				if (spots.isEmpty()) {
					GLog.w(Messages.get(Technique.class, "bad_cell"));
					return true;
				}
				Qi.get(h).pay(t.cost);
				int n = Math.min(spots.size(), swarmSize(h));
				for (int i = 0; i < n; i++) {
					SpiritSummon b = new SpiritSummon.Insect().setup(h, 0.7f * p);
					b.pos = spots.get(i);
					GameScene.add(b);
				}
				Sample.INSTANCE.play(Assets.Sounds.BEE);
				h.spendAndNext(1f);
				return true;
			}

			case TIDE_BREATH: {
				Ballistica path = new Ballistica(h.pos, cell, Ballistica.STOP_SOLID);
				if (path.dist == null || path.dist < 1) {
					GLog.w(Messages.get(Technique.class, "bad_cell"));
					return true;
				}
				Qi.get(h).pay(t.cost);
				int stage = carpStage(h);
				int range = 5 + stage;
				float mult = (1.2f + 0.4f * stage) * p;
				for (int c : path.subPath(1, Math.min(path.dist, range))) {
					Splash.at(c, stage >= 2 ? 0xFFE080 : 0x4488FF, 4);
					Char ch = Actor.findChar(c);
					if (ch == null || ch == h || ch.alignment == Char.Alignment.ALLY) continue;
					ch.damage(roll(h, mult), t);
					if (ch.isAlive() && stage >= 2 && !big(ch)) Buff.prolong(ch, Paralysis.class, 1f);
				}
				h.sprite.zap(cell);
				Sample.INSTANCE.play(Assets.Sounds.WATER);
				Invisibility.dispel();
				h.spendAndNext(1f);
				return true;
			}

			case SACRED_BEAST: {
				Race r = race(h);
				if (r == null || !r.symbol()) return true;
				if (r == Race.AZURE) {
					ArrayList<Mob> foes = enemiesWithin(h, 8);
					if (foes.isEmpty()) {
						GLog.w(Messages.get(Technique.class, "no_target"));
						return true;
					}
					Qi.get(h).pay(t.cost);
					Collections.sort(foes, (a, b) -> Dungeon.level.distance(h.pos, a.pos) - Dungeon.level.distance(h.pos, b.pos));
					ArrayList<Lightning.Arc> arcs = new ArrayList<>();
					for (int i = 0; i < Math.min(3, foes.size()); i++) {
						Mob m = foes.get(i);
						if (m.sprite != null) arcs.add(new Lightning.Arc(new PointF(m.sprite.center().x, m.sprite.center().y - 80), m.sprite.center()));
						m.damage(roll(h, 1.3f * p), t);
					}
					if (!arcs.isEmpty()) h.sprite.parent.addToFront(new Lightning(arcs, null));
					heal(h, Math.round(h.HT * 0.1f));
					Sample.INSTANCE.play(Assets.Sounds.LIGHTNING);
				} else if (r == Race.TIGER) {
					Qi.get(h).pay(t.cost);
					Buff.affect(h, Pounce.class, 5f);
					h.sprite.centerEmitter().start(Speck.factory(Speck.SCREAM), 0.3f, 2);
					Sample.INSTANCE.play(Assets.Sounds.CHALLENGE);
				} else if (r == Race.PHOENIX) {
					Qi.get(h).pay(t.cost);
					for (Mob m : enemiesWithin(h, 2)) {
						m.damage(roll(h, 1.2f * p), t);
						if (m.isAlive() && !Char.hasProp(m, Char.Property.FIERY)) Buff.affect(m, Burning.class).reignite(m);
						if (m.sprite != null) m.sprite.emitter().burst(FlameParticle.FACTORY, 6);
					}
					h.sprite.emitter().burst(FlameParticle.FACTORY, 14);
					Sample.INSTANCE.play(Assets.Sounds.BURNING);
				} else {
					Qi.get(h).pay(t.cost);
					Buff.affect(h, Barrier.class).setShield(Math.round(h.HT * 0.3f * p));
					h.sprite.emitter().burst(Speck.factory(Speck.FORGE), 6);
					Sample.INSTANCE.play(Assets.Sounds.CHARGEUP);
				}
				h.sprite.operate(h.pos);
				h.spendAndNext(1f);
				return true;
			}

			default:
				return false;
		}
	}
}
