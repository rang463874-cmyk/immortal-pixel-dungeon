/*
 * Xianxia Dungeon, a mod of Shattered Pixel Dungeon (GPLv3).
 */

package com.shatteredpixel.shatteredpixeldungeon.xianxia.items;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.Art;
import com.watabou.utils.Random;

import java.util.ArrayList;

/**
 * Xianxia 0.30 (owner: more kinds of weapons): six genre-common melee weapons of the cultivation world. Each names the
 * art it trains (XianxiaHooks.weaponArt): swords the sword art, the emei piercers the fist art, the rest weaponry.
 * They lie on a fifth of the floors (XianxiaHooks.onCreateItems) at a tier fitting the depth.
 */
public class Arms {

	public static abstract class XianxiaWeapon extends MeleeWeapon {
		public abstract Art art();
	}

	/** every kind, for the catalog and the floors */
	public static final Class<?>[] ALL = {TwinSwords.class, IronFan.class, EmeiPiercers.class, ChainWhip.class,
			Guandao.class, HeavyJian.class,
			WillowSaber.class, PlumSpear.class, WolfFangClub.class, UniverseRings.class, BloodSaber.class, SkyHalberd.class}; //0.31

	/** a random kind of a tier that fits the depth (two tiers below the floor's best up to it), with a random level */
	public static Item random(int depth) {
		int top = Math.min(5, 1 + Math.max(1, Math.min(depth, 26)) / 5);
		ArrayList<XianxiaWeapon> pool = new ArrayList<>();
		for (Class<?> c : ALL) {
			try {
				XianxiaWeapon w = (XianxiaWeapon) c.newInstance();
				if (w.tier <= top && w.tier >= top - 2) pool.add(w);
			} catch (Exception ignored) { }
		}
		if (pool.isEmpty()) pool.add(new TwinSwords());
		return Random.element(pool).random();
	}

	/** 0.31: the hero strikes a foe that hasn't noticed them (like the vanilla dagger's surprise attack) */
	public static boolean surprised(Char owner) {
		if (!(owner instanceof Hero)) return false;
		Char enemy = ((Hero) owner).attackTarget();
		return enemy instanceof Mob && ((Mob) enemy).surprisedBy(owner);
	}

	/** 쌍검: a pair of light swords, fast and light */
	public static class TwinSwords extends XianxiaWeapon {
		{
			image = ItemSpriteSheet.XIANXIA_ARMS;
			hitSound = Assets.Sounds.HIT_SLASH;
			hitSoundPitch = 1.2f;
			tier = 2;
			DLY = 0.67f;
		}
		@Override public Art art() { return Art.SWORD; }
		@Override public int max(int lvl) { return Math.round(3.34f * (tier + 1)) + lvl * Math.round(0.67f * (tier + 1)); }
	}

	/** 철선: an iron fan: parries well and its gusts make foes reel */
	public static class IronFan extends XianxiaWeapon {
		{
			image = ItemSpriteSheet.XIANXIA_ARMS + 1;
			hitSound = Assets.Sounds.HIT_CRUSH;
			hitSoundPitch = 1.3f;
			tier = 2;
		}
		@Override public Art art() { return Art.WEAPONRY; }
		@Override public int max(int lvl) { return 4 * (tier + 1) + lvl * (tier + 1); }
		@Override public int defenseFactor(Char owner) { return 2 + buffedLvl() / 2; }
		@Override public int proc(Char attacker, Char defender, int damage) {
			if (Random.Int(5) == 0 && defender.isAlive()) Buff.prolong(defender, Vertigo.class, 2f);
			return super.proc(attacker, defender, damage);
		}
	}

	/** 아미자: emei piercers spun around the fingers, unerring */
	public static class EmeiPiercers extends XianxiaWeapon {
		{
			image = ItemSpriteSheet.XIANXIA_ARMS + 2;
			hitSound = Assets.Sounds.HIT_STAB;
			hitSoundPitch = 1.2f;
			tier = 2;
			ACC = 1.3f;
		}
		@Override public Art art() { return Art.FIST; }
		@Override public int max(int lvl) { return 4 * (tier + 1) + lvl * (tier + 1); }
	}

	/** 구절편: a nine-section chain whip that strikes from two tiles */
	public static class ChainWhip extends XianxiaWeapon {
		{
			image = ItemSpriteSheet.XIANXIA_ARMS + 3;
			hitSound = Assets.Sounds.HIT;
			hitSoundPitch = 1.1f;
			tier = 3;
			RCH = 2;
			ACC = 0.9f;
		}
		@Override public Art art() { return Art.WEAPONRY; }
		@Override public int max(int lvl) { return 4 * (tier + 1) + lvl * (tier + 1); }
	}

	/** 청룡언월도: a crescent moon blade on a long pole, slow and heavy, reach two */
	public static class Guandao extends XianxiaWeapon {
		{
			image = ItemSpriteSheet.XIANXIA_ARMS + 4;
			hitSound = Assets.Sounds.HIT_SLASH;
			hitSoundPitch = 0.8f;
			tier = 4;
			DLY = 1.5f;
			RCH = 2;
		}
		@Override public Art art() { return Art.WEAPONRY; }
		@Override public int max(int lvl) { return Math.round(6.67f * (tier + 1)) + lvl * Math.round(1.33f * (tier + 1)); }
	}

	/** 현철중검: a dark iron heavy sword without an edge; a blow can stagger */
	public static class HeavyJian extends XianxiaWeapon {
		{
			image = ItemSpriteSheet.XIANXIA_ARMS + 5;
			hitSound = Assets.Sounds.HIT_CRUSH;
			hitSoundPitch = 0.7f;
			tier = 5;
			DLY = 1.2f;
		}
		@Override public Art art() { return Art.SWORD; }
		@Override public int max(int lvl) { return 6 * (tier + 1) + lvl * (tier + 1); }
		@Override public int proc(Char attacker, Char defender, int damage) {
			if (Random.Int(5) == 0 && defender.isAlive() && !Char.hasProp(defender, Char.Property.BOSS)
					&& !Char.hasProp(defender, Char.Property.MINIBOSS)) {
				Buff.prolong(defender, Paralysis.class, 1f);
			}
			return super.proc(attacker, defender, damage);
		}
	}

	// ========== 0.31: six more ==========

	/** 유엽도: a willow-leaf saber, light; a blow from hiding cuts deep (+60%) */
	public static class WillowSaber extends XianxiaWeapon {
		{
			image = ItemSpriteSheet.XIANXIA_ARMS2;
			hitSound = Assets.Sounds.HIT_SLASH;
			hitSoundPitch = 1.15f;
			tier = 1;
		}
		@Override public Art art() { return Art.SWORD; }
		@Override public int damageRoll(Char owner) {
			int d = super.damageRoll(owner);
			return surprised(owner) ? Math.round(d * 1.6f) : d;
		}
	}

	/** 매화창: a plum-blossom spear, quick for a spear: reach two, accuracy +10% */
	public static class PlumSpear extends XianxiaWeapon {
		{
			image = ItemSpriteSheet.XIANXIA_ARMS2 + 1;
			hitSound = Assets.Sounds.HIT_STAB;
			hitSoundPitch = 1.1f;
			tier = 2;
			RCH = 2;
			ACC = 1.1f;
		}
		@Override public Art art() { return Art.WEAPONRY; }
		@Override public int max(int lvl) { return 4 * (tier + 1) + lvl * (tier + 1); }
	}

	/** 낭아봉: a wolf-fang club studded with spikes that go through armor */
	public static class WolfFangClub extends XianxiaWeapon {
		{
			image = ItemSpriteSheet.XIANXIA_ARMS2 + 2;
			hitSound = Assets.Sounds.HIT_CRUSH;
			hitSoundPitch = 0.9f;
			tier = 3;
		}
		@Override public Art art() { return Art.WEAPONRY; }
		@Override public int max(int lvl) { return 4 * (tier + 1) + lvl * (tier + 1); }
		@Override public int proc(Char attacker, Char defender, int damage) {
			damage += Random.IntRange(0, defender.drRoll());
			return super.proc(attacker, defender, damage);
		}
	}

	/** 건곤권: a pair of steel rings worn on the hands: fast, and a lock of the rings weakens */
	public static class UniverseRings extends XianxiaWeapon {
		{
			image = ItemSpriteSheet.XIANXIA_ARMS2 + 3;
			hitSound = Assets.Sounds.HIT_CRUSH;
			hitSoundPitch = 1.2f;
			tier = 3;
			DLY = 0.8f;
		}
		@Override public Art art() { return Art.FIST; }
		@Override public int max(int lvl) { return 4 * (tier + 1) + lvl * (tier + 1); }
		@Override public int proc(Char attacker, Char defender, int damage) {
			if (Random.Int(5) == 0 && defender.isAlive()) Buff.prolong(defender, Weakness.class, 3f);
			return super.proc(attacker, defender, damage);
		}
	}

	/** 혈영도: a demonic saber that drinks blood: heals 15% of the damage dealt */
	public static class BloodSaber extends XianxiaWeapon {
		{
			image = ItemSpriteSheet.XIANXIA_ARMS2 + 4;
			hitSound = Assets.Sounds.HIT_SLASH;
			hitSoundPitch = 0.9f;
			tier = 4;
		}
		@Override public Art art() { return Art.SWORD; }
		@Override public int max(int lvl) { return 4 * (tier + 1) + lvl * (tier + 1); }
		@Override public int proc(Char attacker, Char defender, int damage) {
			if (damage > 0 && attacker.HP < attacker.HT) {
				attacker.HP = Math.min(attacker.HT, attacker.HP + Math.max(1, Math.round(damage * 0.15f)));
				if (attacker.sprite != null) attacker.sprite.emitter().burst(Speck.factory(Speck.HEALING), 1);
			}
			return super.proc(attacker, defender, damage);
		}
	}

	/** 방천화극: a crescent halberd: reach two, slow, and its hook cripples (25%) */
	public static class SkyHalberd extends XianxiaWeapon {
		{
			image = ItemSpriteSheet.XIANXIA_ARMS2 + 5;
			hitSound = Assets.Sounds.HIT_SLASH;
			hitSoundPitch = 0.75f;
			tier = 5;
			DLY = 1.5f;
			RCH = 2;
		}
		@Override public Art art() { return Art.WEAPONRY; }
		@Override public int max(int lvl) { return Math.round(6.67f * (tier + 1)) + lvl * Math.round(1.33f * (tier + 1)); }
		@Override public int proc(Char attacker, Char defender, int damage) {
			if (Random.Int(4) == 0 && defender.isAlive()) Buff.prolong(defender, Cripple.class, 3f);
			return super.proc(attacker, defender, damage);
		}
	}
}
