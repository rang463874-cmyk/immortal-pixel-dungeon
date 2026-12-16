/*
 * Xianxia Dungeon, a mod of Shattered Pixel Dungeon (GPLv3).
 */

package com.shatteredpixel.shatteredpixeldungeon.xianxia.items;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.HeavenWatch;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.XianxiaHooks;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.mobs.BloodSeaPatriarch;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.mobs.Elites;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.mobs.FloodDragonKing;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.mobs.SwordImmortal;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.mobs.UpperMob;
import com.watabou.utils.Random;

/**
 * 0.49 (owner: marvels from the upper realm's materials): materials only the upper realm gives. Upper monsters drop
 * their faction's material (`FACTION_CHANCE` 8%, +10% per elite affix), heavenly soldiers a soldier's shard (35%), and the
 * three realm bosses one material each, always. They only go into marvels (`Marvels`).
 */
public class UpperLoot {

	public static final float FACTION_CHANCE = 0.08f, ELITE_BONUS = 0.10f, SOLDIER_CHANCE = 0.35f;

	public static abstract class UpperMaterial extends Item {
		{ stackable = true; }
		protected abstract int icon();
		@Override public int image() { return ItemSpriteSheet.UPPER_LOOT + icon(); }
		@Override public boolean isUpgradable() { return false; }
		@Override public boolean isIdentified() { return true; }
		@Override public int value() { return 80 * quantity; }
		@Override public String desc() { return Messages.get(this, "desc") + "\n\n" + Messages.get(UpperLoot.class, "marvel_note"); }
	}

	/** 검심옥: orthodox cultivators */
	public static class SwordHeartJade extends UpperMaterial { @Override protected int icon() { return 0; } }
	/** 혈백정: demonic cultivators */
	public static class BloodSoulCrystal extends UpperMaterial { @Override protected int icon() { return 1; } }
	/** 천요골: upper yao beasts */
	public static class YaoKingBone extends UpperMaterial { @Override protected int icon() { return 2; } }
	/** 천병 영갑편: heavenly soldiers */
	public static class HeavenArmorShard extends UpperMaterial { @Override protected int icon() { return 3; } }

	public static abstract class BossMaterial extends UpperMaterial {
		@Override public ItemSprite.Glowing glowing() { return new ItemSprite.Glowing(0xFFF0A0, 1.5f); }
	}
	/** 교룡 역린: the flood dragon king */
	public static class DragonReverseScale extends BossMaterial { @Override protected int icon() { return 4; } }
	/** 혈해 심혈: the blood sea patriarch */
	public static class SeaHeartBlood extends BossMaterial { @Override protected int icon() { return 5; } }
	/** 검선 검의: the sword immortal */
	public static class SwordIntentShard extends BossMaterial { @Override protected int icon() { return 6; } }

	public static final Class<?>[] ALL = {SwordHeartJade.class, BloodSoulCrystal.class, YaoKingBone.class, HeavenArmorShard.class,
			DragonReverseScale.class, SeaHeartBlood.class, SwordIntentShard.class};

	/** XianxiaHooks.onEnemyDeath */
	public static void onDeath(Mob mob) {
		if (Dungeon.level == null || Dungeon.level.solid[mob.pos]) return;
		Item drop = null;
		if (mob instanceof FloodDragonKing) drop = new DragonReverseScale();
		else if (mob instanceof BloodSeaPatriarch) drop = new SeaHeartBlood();
		else if (mob instanceof SwordImmortal) drop = new SwordIntentShard();
		else if (mob instanceof HeavenWatch.HeavenlySoldier) {
			if (Random.Float() < SOLDIER_CHANCE) drop = new HeavenArmorShard();
		} else if (mob instanceof UpperMob && mob.EXP > 0) {
			if (Random.Float() < FACTION_CHANCE + ELITE_BONUS * Elites.count(mob)) {
				switch (((UpperMob) mob).faction()) {
					case ORTHODOX: drop = new SwordHeartJade(); break;
					case DEMONIC: drop = new BloodSoulCrystal(); break;
					default: drop = new YaoKingBone(); break;
				}
			}
		}
		if (drop != null) XianxiaHooks.dropAt(drop, mob.pos);
	}
}
