/*
 * Xianxia Dungeon, a mod of Shattered Pixel Dungeon (GPLv3).
 */

package com.shatteredpixel.shatteredpixeldungeon.xianxia.items;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Random;

import java.util.ArrayList;

/**
 * Xianxia 0.32 (owner: more kinds of armor): seven genre-common robes and armors of the cultivation world, each with
 * one trait of its own (written in its description). They lie on a fifth of the floors (XianxiaHooks.onCreateItems)
 * at a tier fitting the depth, and are in the catalog's armor list.
 */
public class Robes {

	public static abstract class XianxiaArmor extends Armor {
		public XianxiaArmor(int tier) { super(tier); }
	}

	public static final Class<?>[] ALL = {CyanRobe.class, RattanArmor.class, SilkVest.class, BloodRobe.class,
			CloudRobe.class, GoldThreadArmor.class, DarkIronArmor.class};

	/** a random kind of a tier that fits the depth (two tiers below the floor's best up to it), with a random level */
	public static Item random(int depth) {
		int top = Math.min(5, 1 + Math.max(1, Math.min(depth, 26)) / 5);
		ArrayList<XianxiaArmor> pool = new ArrayList<>();
		for (Class<?> c : ALL) {
			try {
				XianxiaArmor a = (XianxiaArmor) c.newInstance();
				if (a.tier <= top && a.tier >= top - 2) pool.add(a);
			} catch (Exception ignored) { }
		}
		if (pool.isEmpty()) pool.add(new CyanRobe());
		return Random.element(pool).random();
	}

	static boolean adjacent(Char a, Char b) {
		return a != null && b != null && Dungeon.level.adjacent(a.pos, b.pos);
	}

	/** 청사도포: a light cyan silk robe of a wandering daoist: evasion +20% */
	public static class CyanRobe extends XianxiaArmor {
		{ image = ItemSpriteSheet.XIANXIA_ARMOR; }
		public CyanRobe() { super(1); }
		@Override public float evasionFactor(Char owner, float evasion) {
			return super.evasionFactor(owner, evasion) * 1.2f;
		}
	}

	/** 등갑: oil-soaked rattan armor, tough against every blow: damage taken -15% */
	public static class RattanArmor extends XianxiaArmor {
		{ image = ItemSpriteSheet.XIANXIA_ARMOR + 1; }
		public RattanArmor() { super(2); }
		@Override public int proc(Char attacker, Char defender, int damage) {
			return super.proc(attacker, defender, Math.round(damage * 0.85f));
		}
	}

	/** 천잠보의: a vest of heavenly silkworm silk: attacks from afar deal 35% less */
	public static class SilkVest extends XianxiaArmor {
		{ image = ItemSpriteSheet.XIANXIA_ARMOR + 2; }
		public SilkVest() { super(2); }
		@Override public int proc(Char attacker, Char defender, int damage) {
			if (attacker != null && !adjacent(attacker, defender)) damage = Math.round(damage * 0.65f);
			return super.proc(attacker, defender, damage);
		}
	}

	/** 혈의: a demonic blood robe with thorns of blood: one hit in four makes the attacker bleed */
	public static class BloodRobe extends XianxiaArmor {
		{ image = ItemSpriteSheet.XIANXIA_ARMOR + 3; }
		public BloodRobe() { super(3); }
		@Override public int proc(Char attacker, Char defender, int damage) {
			if (attacker != null && attacker != defender && attacker.isAlive() && damage > 0 && Random.Int(4) == 0) {
				Buff.affect(attacker, Bleeding.class).set(Math.max(1, damage / 2f));
			}
			return super.proc(attacker, defender, damage);
		}
	}

	/** 운무법의: a robe woven of cloud and mist: evasion +15%, moves 10% faster, one hit in eight hides the wearer for 2 turns */
	public static class CloudRobe extends XianxiaArmor {
		{ image = ItemSpriteSheet.XIANXIA_ARMOR + 4; }
		public CloudRobe() { super(3); }
		@Override public float evasionFactor(Char owner, float evasion) {
			return super.evasionFactor(owner, evasion) * 1.15f;
		}
		@Override public float speedFactor(Char owner, float speed) {
			return super.speedFactor(owner, speed) * 1.1f;
		}
		@Override public int proc(Char attacker, Char defender, int damage) {
			if (Random.Int(8) == 0) Buff.affect(defender, Invisibility.class, 2f);
			return super.proc(attacker, defender, damage);
		}
	}

	/** 금사보갑: gold thread armor: one hit in five sends half its damage back to an adjacent attacker */
	public static class GoldThreadArmor extends XianxiaArmor {
		{ image = ItemSpriteSheet.XIANXIA_ARMOR + 5; }
		public GoldThreadArmor() { super(4); }
		@Override public int proc(Char attacker, Char defender, int damage) {
			if (attacker != null && attacker != defender && attacker.isAlive() && damage > 1
					&& adjacent(attacker, defender) && Random.Int(5) == 0) {
				attacker.damage(damage / 2, this);
			}
			return super.proc(attacker, defender, damage);
		}
	}

	/** 현철중갑: dark iron plate: every blow is 2 + level lighter, but evasion -20% */
	public static class DarkIronArmor extends XianxiaArmor {
		{ image = ItemSpriteSheet.XIANXIA_ARMOR + 6; }
		public DarkIronArmor() { super(5); }
		@Override public float evasionFactor(Char owner, float evasion) {
			return super.evasionFactor(owner, evasion) * 0.8f;
		}
		@Override public int proc(Char attacker, Char defender, int damage) {
			damage = Math.max(0, damage - (2 + buffedLvl()));
			return super.proc(attacker, defender, damage);
		}
	}
}
