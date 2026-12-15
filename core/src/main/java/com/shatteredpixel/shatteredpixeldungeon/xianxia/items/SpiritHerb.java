/*
 * Xianxia Dungeon, a mod of Shattered Pixel Dungeon (GPLv3).
 */

package com.shatteredpixel.shatteredpixeldungeon.xianxia.items;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.Art;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.ArtsBook;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.DaoBook;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.Injury;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.Qi;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.XianxiaHooks;
import com.watabou.utils.Random;

import java.util.ArrayList;

/**
 * Xianxia: 영약 (spirit herbs, 0.9, owner). Natural treasures grown with heaven and earth's qi, found in the dungeon.
 * Eaten raw they help a little; refined in the alchemy pot together with a seed, a pill or another herb they make the
 * strongest pills (Elixir.recipes). Eating one trains the alchemy art a little.
 */
public abstract class SpiritHerb extends Item {

	public static final String AC_EAT = "EAT";

	{
		stackable = true;
		defaultAction = AC_EAT;
	}

	protected abstract int icon();

	protected abstract void eat(Hero h);

	@Override
	public int image() {
		if (icon() >= 13) return ItemSpriteSheet.XIANXIA_HERBS3 + icon() - 13; //0.31
		if (icon() >= 7) return ItemSpriteSheet.XIANXIA_HERBS2 + icon() - 7; //0.30
		return ItemSpriteSheet.XIANXIA_HERBS + icon();
	}

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		actions.add(AC_EAT);
		return actions;
	}

	@Override
	public String actionName(String action, Hero hero) {
		if (action.equals(AC_EAT)) return Messages.get(SpiritHerb.class, "ac_eat");
		return super.actionName(action, hero);
	}

	@Override
	public void execute(Hero hero, String action) {
		super.execute(hero, action);
		if (!action.equals(AC_EAT)) return;
		detach(hero.belongings.backpack);
		eat(hero);
		XianxiaHooks.train(Art.ALCHEMY, 0.5f);
		com.shatteredpixel.shatteredpixeldungeon.xianxia.ArtPerks.onHerb(hero);
		hero.sprite.operate(hero.pos);
		hero.spendAndNext(1f);
	}

	@Override
	public String desc() {
		String use = Messages.get(this, "use");
		return Messages.get(this, "desc") + "\n\n" + Messages.get(this, "raw") + (use.contains("!!!") ? "" : "\n\n" + use);
	}

	@Override public boolean isUpgradable() { return false; }
	@Override public boolean isIdentified() { return true; }
	@Override public int value() { return 30 * quantity; }

	protected static void heal(Hero h, int amount) {
		int heal = Math.min(h.HT - h.HP, amount);
		if (heal <= 0) return;
		h.HP += heal;
		h.sprite.showStatusWithIcon(CharSprite.POSITIVE, Integer.toString(heal), com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText.HEALING);
	}

	// ---- loot ----

	/** 0.16: every herb, for the catalog */
	public static final Class<?>[] ALL = {Ginseng.class, Lingzhi.class, SnowLotus.class, VermilionFruit.class,
			BloodGrass.class, DragonFruit.class, NineLeaf.class,
			LotusSeed.class, FireFruit.class, IronShoot.class, MoonGrass.class, CloudMushroom.class, StoneMilk.class,
			FoTiRoot.class, BloodGinseng.class, FrostGrass.class, StarGrass.class, ThunderWood.class, DragonScaleFruit.class}; //0.31

	private static final Class<?>[] COMMON = {Ginseng.class, BloodGrass.class, SnowLotus.class,
			FireFruit.class, IronShoot.class, CloudMushroom.class, //0.30
			FrostGrass.class, StarGrass.class, ThunderWood.class}; //0.31
	private static final Class<?>[] UNCOMMON = {Lingzhi.class, VermilionFruit.class, NineLeaf.class,
			LotusSeed.class, MoonGrass.class, //0.30
			FoTiRoot.class, BloodGinseng.class}; //0.31

	/** mostly common herbs, a third uncommon, 3% the dragon blood fruit */
	public static Item randomHerb() {
		return randomHerb(0);
	}

	/** 0.22: garden herbs of a better quality (the planting spell's grade) are rarer kinds more often */
	public static Item randomHerb(int quality) {
		int roll = Random.Int(100);
		if (roll < 3 + 3 * quality) return new DragonFruit();
		if (roll < 5 + 4 * quality) return new StoneMilk(); //0.30
		if (roll < 7 + 5 * quality) return new DragonScaleFruit(); //0.31
		Class<?>[] pool = roll < 35 + 8 * quality ? UNCOMMON : COMMON;
		try {
			return (Item) pool[Random.Int(pool.length)].newInstance();
		} catch (Exception e) {
			return new Ginseng();
		}
	}

	// ========== the herbs ==========

	/** 백년인삼: heals 40% and restores 40% qi */
	public static class Ginseng extends SpiritHerb {
		@Override protected int icon() { return 0; }
		@Override protected void eat(Hero h) {
			heal(h, Math.round(h.HT * 0.4f));
			Qi qi = Qi.get(h);
			qi.gain(qi.max() * 0.4f);
		}
	}

	/** 천년영지: +3 max HP for good, heals 20% */
	public static class Lingzhi extends SpiritHerb {
		@Override protected int icon() { return 1; }
		@Override protected void eat(Hero h) {
			Elixir.Marrow m = Buff.affect(h, Elixir.Marrow.class);
			m.hp += 3;
			h.updateHT(true);
			heal(h, Math.round(h.HT * 0.2f));
			GLog.p(Messages.get(Elixir.MarrowPill.class, "taken", m.hp));
			com.shatteredpixel.shatteredpixeldungeon.xianxia.Lifespan.addYears(h, 5 + 5 * com.shatteredpixel.shatteredpixeldungeon.xianxia.Realm.of(h.lvl).ordinal()); //0.24
		}
		@Override public int value() { return 60 * quantity; }
	}

	/** 설련화: clears injury and harmful states, heals 20% */
	public static class SnowLotus extends SpiritHerb {
		@Override protected int icon() { return 2; }
		@Override protected void eat(Hero h) {
			Buff.detach(h, Injury.class);
			PotionOfHealing.cure(h);
			heal(h, Math.round(h.HT * 0.2f));
			h.sprite.emitter().burst(Speck.factory(Speck.CALM), 6);
		}
	}

	/** 주과: the main method +100 progress */
	public static class VermilionFruit extends SpiritHerb {
		@Override protected int icon() { return 3; }
		@Override protected void eat(Hero h) {
			DaoBook.get(h).addExp(100f);
			h.sprite.emitter().burst(Speck.factory(Speck.STAR), 6);
		}
		@Override public int value() { return 60 * quantity; }
	}

	/** 혈영초: heals 25% and boils the blood (bursting qi for 10 turns) */
	public static class BloodGrass extends SpiritHerb {
		@Override protected int icon() { return 4; }
		@Override protected void eat(Hero h) {
			heal(h, Math.round(h.HT * 0.25f));
			Buff.prolong(h, Elixir.Fury.class, 10f);
		}
	}

	/** 용혈과: dragon blood: +1 strength for good */
	public static class DragonFruit extends SpiritHerb {
		@Override protected int icon() { return 5; }
		@Override protected void eat(Hero h) {
			h.STR++;
			h.sprite.showStatus(CharSprite.POSITIVE, Messages.get(DragonFruit.class, "str"));
			GLog.p(Messages.get(DragonFruit.class, "taken"));
			com.shatteredpixel.shatteredpixeldungeon.xianxia.Lifespan.addShare(h, 0.05f); //0.24
		}
		@Override public int value() { return 200 * quantity; }
	}

	/** 구엽영초: insight into every art (+8 experience each) */
	public static class NineLeaf extends SpiritHerb {
		@Override protected int icon() { return 6; }
		@Override protected void eat(Hero h) {
			ArtsBook book = ArtsBook.get(h);
			for (Art a : Art.values()) book.addExp(a, 8f);
			h.sprite.emitter().burst(Speck.factory(Speck.STAR), 6);
		}
		@Override public int value() { return 60 * quantity; }
	}

	// ========== 0.30 (owner: more spirit herbs and recipes for them) ==========

	/** 청령연자: lotus seeds of a spirit pond: meditation x2 for 150 turns, qi +30% */
	public static class LotusSeed extends SpiritHerb {
		@Override protected int icon() { return 7; }
		@Override protected void eat(Hero h) {
			Buff.prolong(h, SpiritPill.Gathered.class, 150f);
			Qi qi = Qi.get(h);
			qi.gain(qi.max() * 0.3f);
			h.sprite.emitter().burst(Speck.factory(Speck.CALM), 6);
		}
		@Override public int value() { return 50 * quantity; }
	}

	/** 화령과: a fire spirit fruit: the qi fills up and burns go out */
	public static class FireFruit extends SpiritHerb {
		@Override protected int icon() { return 8; }
		@Override protected void eat(Hero h) {
			Qi qi = Qi.get(h);
			qi.gain(qi.max());
			Buff.detach(h, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning.class);
			h.sprite.emitter().burst(Speck.factory(Speck.STAR), 6);
		}
	}

	/** 금강죽순: a diamond bamboo shoot: iron skin for 30 turns, heals 10% */
	public static class IronShoot extends SpiritHerb {
		@Override protected int icon() { return 9; }
		@Override protected void eat(Hero h) {
			Buff.prolong(h, Elixir.IronSkin.class, Elixir.IronSkin.DURATION);
			heal(h, Math.round(h.HT * 0.1f));
		}
	}

	/** 월광초: moonlight grass: insight into the weapon in hand (its art +12 experience) */
	public static class MoonGrass extends SpiritHerb {
		@Override protected int icon() { return 10; }
		@Override protected void eat(Hero h) {
			ArtsBook.get(h).addExp(XianxiaHooks.weaponArt(h), 12f);
			h.sprite.emitter().burst(Speck.factory(Speck.STAR), 6);
		}
		@Override public int value() { return 50 * quantity; }
	}

	/** 운무버섯: a cloud mist mushroom: the body fades into mist (invisible 10 turns) */
	public static class CloudMushroom extends SpiritHerb {
		@Override protected int icon() { return 11; }
		@Override protected void eat(Hero h) {
			Buff.affect(h, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility.class, 10f);
		}
	}

	/** 공청석유: stone milk dripped for ten thousand years: the main method +200 progress, max qi +3 for good */
	public static class StoneMilk extends SpiritHerb {
		@Override protected int icon() { return 12; }
		@Override protected void eat(Hero h) {
			DaoBook.get(h).addExp(200f);
			Elixir.QiCap c = Buff.affect(h, Elixir.QiCap.class);
			c.amount += 3;
			h.sprite.emitter().burst(Speck.factory(Speck.BLUE_LIGHT), 8);
		}
		@Override public int value() { return 200 * quantity; }
	}

	// ========== 0.31 ==========

	/** 천년하수오: a thousand-year fo-ti root: the hair turns black again: lifespan +3 years, heals 20% */
	public static class FoTiRoot extends SpiritHerb {
		@Override protected int icon() { return 13; }
		@Override protected void eat(Hero h) {
			com.shatteredpixel.shatteredpixeldungeon.xianxia.Lifespan.addYears(h, 3);
			heal(h, Math.round(h.HT * 0.2f));
		}
		@Override public int value() { return 50 * quantity; }
	}

	/** 혈삼: a blood-red ginseng: heals half the max HP */
	public static class BloodGinseng extends SpiritHerb {
		@Override protected int icon() { return 14; }
		@Override protected void eat(Hero h) {
			heal(h, Math.round(h.HT * 0.5f));
		}
		@Override public int value() { return 45 * quantity; }
	}

	/** 한빙초: frost grass: puts out burning, cures poison, qi +20% */
	public static class FrostGrass extends SpiritHerb {
		@Override protected int icon() { return 15; }
		@Override protected void eat(Hero h) {
			Buff.detach(h, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning.class);
			Buff.detach(h, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison.class);
			Qi qi = Qi.get(h);
			qi.gain(qi.max() * 0.2f);
			h.sprite.emitter().burst(com.shatteredpixel.shatteredpixeldungeon.effects.particles.SnowParticle.FACTORY, 6);
		}
	}

	/** 칠성초: seven-star grass: the eyes see every creature of the floor for 10 turns */
	public static class StarGrass extends SpiritHerb {
		@Override protected int icon() { return 16; }
		@Override protected void eat(Hero h) {
			Buff.affect(h, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MindVision.class, 10f);
			com.shatteredpixel.shatteredpixeldungeon.Dungeon.observe();
		}
	}

	/** 뇌격목: a sliver of lightning-struck wood: haste 5 turns, qi +20% */
	public static class ThunderWood extends SpiritHerb {
		@Override protected int icon() { return 17; }
		@Override protected void eat(Hero h) {
			Buff.prolong(h, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste.class, 5f);
			Qi qi = Qi.get(h);
			qi.gain(qi.max() * 0.2f);
			h.sprite.emitter().burst(com.shatteredpixel.shatteredpixeldungeon.effects.particles.SparkParticle.FACTORY, 6);
		}
	}

	/** 용린과: a rare dragon-scale fruit: max HP +5 for good and iron skin for 30 turns */
	public static class DragonScaleFruit extends SpiritHerb {
		@Override protected int icon() { return 18; }
		@Override protected void eat(Hero h) {
			Elixir.Marrow m = Buff.affect(h, Elixir.Marrow.class);
			m.hp += 5;
			h.updateHT(true);
			Buff.prolong(h, Elixir.IronSkin.class, Elixir.IronSkin.DURATION);
			GLog.p(Messages.get(Elixir.MarrowPill.class, "taken", m.hp));
		}
		@Override public int value() { return 80 * quantity; }
	}
}
