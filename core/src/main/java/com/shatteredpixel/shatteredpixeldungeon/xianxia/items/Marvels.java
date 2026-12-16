/*
 * Xianxia Dungeon, a mod of Shattered Pixel Dungeon (GPLv3).
 */

package com.shatteredpixel.shatteredpixeldungeon.xianxia.items;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CorrosiveGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Freezing;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.StenchGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corrosion;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.Lightning;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.Art;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.Qi;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.Realm;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.mobs.Encounters;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;
import java.util.HashSet;

/**
 * 0.48 (owner: rare equipment made when rare chances line up, like gathering every kind of ring): marvels (기보).
 * Each needs a set of items held at the same time (worn or in the bags; a cursed worn item doesn't count) and is made
 * from the cultivation manual's "기보" action (`WndMarvels` = `show`). Making one uses every needed item up; a base
 * weapon/armor passes its level on. Designs and numbers Claude's.
 */
public class Marvels {

	/** one item a marvel needs */
	public interface Need {
		boolean matches(Item i);
		String label();
	}

	static Need of(Class<? extends Item> c) {
		return new Need() {
			@Override public boolean matches(Item i) { return i.getClass() == c; }
			@Override public String label() { return Messages.get(c, "name"); }
		};
	}

	public enum Marvel {
		MYRIAD_RING, FIVEFOLD_ARMOR, CALAMITY_SWORD, LONGEVITY_PEARL, THUNDER_SEAL, GU_KING_BAND,
		//0.49: from the upper realm's materials
		TRI_PATH_SEAL, DRAGON_SCALE_ARMOR, BLOOD_SEA_HALBERD, HEAVEN_SWORD, VEILING_RING;

		public String title() { return Messages.get(Marvels.class, "m_" + name().toLowerCase()); }
		public String desc() { return Messages.get(Marvels.class, "m_" + name().toLowerCase() + "_desc"); }
		public String source() { return Messages.get(Marvels.class, "m_" + name().toLowerCase() + "_src"); }

		@SuppressWarnings("unchecked")
		public ArrayList<Need> needs() {
			ArrayList<Need> n = new ArrayList<>();
			switch (this) {
				case MYRIAD_RING:
					for (Class<?> c : Generator.Category.RING.classes) n.add(of((Class<? extends Item>) c));
					break;
				case FIVEFOLD_ARMOR:
					n.add(of(MonsterLoot.SwordShard.class)); n.add(of(MonsterLoot.SpiritRattan.class));
					n.add(of(MonsterLoot.FoxPearl.class)); n.add(of(MonsterLoot.IronPlate.class));
					n.add(of(MonsterLoot.PhantomCrystal.class));
					n.add(new Need() {
						@Override public boolean matches(Item i) { return i instanceof Armor && !(i instanceof FivefoldArmor) && ((Armor) i).tier >= 4; }
						@Override public String label() { return Messages.get(Marvels.class, "need_armor"); }
					});
					break;
				case CALAMITY_SWORD:
					n.add(of(BossLoot.RotLotus.class)); n.add(of(BossLoot.CloudHerb.class)); n.add(of(BossLoot.StoneHeart.class));
					n.add(of(BossLoot.SoulFlower.class)); n.add(of(BossLoot.CalamityFruit.class));
					n.add(new Need() {
						@Override public boolean matches(Item i) { return i instanceof MeleeWeapon && !(i instanceof CalamitySword) && ((MeleeWeapon) i).tier >= 4; }
						@Override public String label() { return Messages.get(Marvels.class, "need_weapon"); }
					});
					break;
				case LONGEVITY_PEARL:
					n.add(of(SpiritHerb.StoneMilk.class)); n.add(of(SpiritHerb.DragonScaleFruit.class));
					n.add(of(SpiritHerb.BloodGinseng.class)); n.add(of(Encounters.ThousandLingzhi.class));
					break;
				case THUNDER_SEAL:
					for (int k = 0; k < 5; k++) n.add(of(BossLoot.ThunderShard.class));
					n.add(of(Elixir.TribulationWardPill.class));
					break;
				case GU_KING_BAND:
					n.add(of(MonsterLoot.GuKingCore.class));
					n.add(of(MonsterLoot.BloodGrass.class)); n.add(of(MonsterLoot.HeartSap.class));
					n.add(of(MonsterLoot.FoxTailPowder.class)); n.add(of(MonsterLoot.IronMarrow.class));
					n.add(of(MonsterLoot.DreamHerb.class));
					break;
				case TRI_PATH_SEAL:
					for (int k = 0; k < 2; k++) {
						n.add(of(UpperLoot.SwordHeartJade.class)); n.add(of(UpperLoot.BloodSoulCrystal.class)); n.add(of(UpperLoot.YaoKingBone.class));
					}
					break;
				case DRAGON_SCALE_ARMOR:
					n.add(of(UpperLoot.DragonReverseScale.class));
					n.add(of(UpperLoot.YaoKingBone.class)); n.add(of(UpperLoot.YaoKingBone.class));
					n.add(new Need() {
						@Override public boolean matches(Item i) { return i instanceof Armor && !(i instanceof DragonScaleArmor) && ((Armor) i).tier >= 5; }
						@Override public String label() { return Messages.get(Marvels.class, "need_armor5"); }
					});
					break;
				case BLOOD_SEA_HALBERD:
					n.add(of(UpperLoot.SeaHeartBlood.class));
					n.add(of(UpperLoot.BloodSoulCrystal.class)); n.add(of(UpperLoot.BloodSoulCrystal.class));
					n.add(weapon5(BloodSeaHalberd.class));
					break;
				case HEAVEN_SWORD:
					n.add(of(UpperLoot.SwordIntentShard.class));
					n.add(of(UpperLoot.SwordHeartJade.class)); n.add(of(UpperLoot.SwordHeartJade.class));
					n.add(weapon5(HeavenSword.class));
					break;
				case VEILING_RING:
					for (int k = 0; k < 4; k++) n.add(of(UpperLoot.HeavenArmorShard.class));
					n.add(of(UpperLoot.SwordHeartJade.class)); n.add(of(UpperLoot.BloodSoulCrystal.class)); n.add(of(UpperLoot.YaoKingBone.class));
					break;
			}
			return n;
		}

		Item make() {
			switch (this) {
				case MYRIAD_RING: return new MyriadRing();
				case FIVEFOLD_ARMOR: return new FivefoldArmor();
				case CALAMITY_SWORD: return new CalamitySword();
				case LONGEVITY_PEARL: return new LongevityPearl();
				case THUNDER_SEAL: return new ThunderSeal();
				case GU_KING_BAND: return new GuKingBand();
				case TRI_PATH_SEAL: return new TriPathSeal();
				case DRAGON_SCALE_ARMOR: return new DragonScaleArmor();
				case BLOOD_SEA_HALBERD: return new BloodSeaHalberd();
				case HEAVEN_SWORD: return new HeavenSword();
				default: return new VeilingRing();
			}
		}
	}

	static Need weapon5(Class<?> product) {
		return new Need() {
			@Override public boolean matches(Item i) { return i instanceof MeleeWeapon && i.getClass() != product && ((MeleeWeapon) i).tier >= 5; }
			@Override public String label() { return Messages.get(Marvels.class, "need_weapon5"); }
		};
	}

	private static boolean usable(Hero h, Item i) {
		return !(i.cursed && i instanceof EquipableItem && ((EquipableItem) i).isEquipped(h));
	}

	/** the item matched to each need (null where nothing fits); a stack serves as many needs as it has items */
	public static Item[] match(Hero h, Marvel m) {
		ArrayList<Need> needs = m.needs();
		Item[] got = new Item[needs.size()];
		java.util.HashMap<Item, Integer> used = new java.util.HashMap<>();
		for (int k = 0; k < needs.size(); k++) {
			for (Item i : h.belongings) {
				if (!needs.get(k).matches(i) || !usable(h, i)) continue;
				int u = used.containsKey(i) ? used.get(i) : 0;
				if (u >= i.quantity()) continue;
				used.put(i, u + 1);
				got[k] = i;
				break;
			}
		}
		return got;
	}

	public static int have(Item[] got) {
		int n = 0;
		for (Item i : got) if (i != null) n++;
		return n;
	}

	public static void show() {
		Hero h = Dungeon.hero;
		if (h == null) return;
		Marvel[] all = Marvel.values();
		String[] opts = new String[all.length];
		for (int k = 0; k < all.length; k++) {
			Item[] got = match(h, all[k]);
			opts[k] = Messages.get(Marvels.class, "row", all[k].title(), have(got), got.length);
		}
		GameScene.show(new WndOptions(new ItemSprite(ItemSpriteSheet.MARVELS), Messages.get(Marvels.class, "title"),
				Messages.get(Marvels.class, "intro"), opts) {
			@Override protected void onSelect(int index) { detail(all[index]); }
		});
	}

	static void detail(Marvel m) {
		Hero h = Dungeon.hero;
		Item[] got = match(h, m);
		ArrayList<Need> needs = m.needs();
		StringBuilder sb = new StringBuilder(m.desc());
		sb.append("\n\n").append(Messages.get(Marvels.class, "needs"));
		for (int k = 0; k < needs.size(); k++) {
			sb.append("\n").append(got[k] != null ? "+ _" + needs.get(k).label() + "_" : "- " + needs.get(k).label());
		}
		sb.append("\n\n").append(m.source());
		final boolean ready = have(got) == got.length;
		GameScene.show(new WndOptions(new ItemSprite(ItemSpriteSheet.MARVELS + m.ordinal()), m.title(), sb.toString(),
				Messages.get(Marvels.class, ready ? "craft" : "missing"), Messages.get(Marvels.class, "back")) {
			@Override protected boolean enabled(int index) { return index != 0 || ready; }
			@Override protected void onSelect(int index) {
				if (index == 0) craft(m);
				else show();
			}
		});
	}

	static void craft(Marvel m) {
		Hero h = Dungeon.hero;
		Item[] got = match(h, m);
		if (have(got) < got.length) return;
		int level = 0;
		HashSet<Item> done = new HashSet<>();
		for (Item i : got) {
			if ((i instanceof Armor || i instanceof MeleeWeapon) && !(i instanceof MonsterLoot.Material)) level = Math.max(level, i.level());
			if (i instanceof EquipableItem && ((EquipableItem) i).isEquipped(h) && done.add(i)) {
				((EquipableItem) i).doUnequip(h, false, false);
				continue;
			}
			if (i.quantity() > 1) i.detach(h.belongings.backpack);
			else if (done.add(i)) i.detachAll(h.belongings.backpack);
		}
		Item made = m.make();
		if (level > 0) made.level(level);
		made.identify();
		if (!made.collect()) Dungeon.level.drop(made, h.pos).sprite.drop();
		GLog.p(Messages.get(Marvels.class, "made", made.name()));
		if (h.sprite != null) {
			h.sprite.operate(h.pos);
			h.sprite.emitter().burst(Speck.factory(Speck.STAR), 12);
		}
		Sample.INSTANCE.play(Assets.Sounds.EVOKE);
		h.spendAndNext(1f);
	}

	// ================= hooks =================

	/** the five-element armor's immunities (Char.isImmune) */
	public static boolean immune(Char ch, Class<?> effect) {
		if (!(ch instanceof Hero) || !(((Hero) ch).belongings.armor() instanceof FivefoldArmor)) return false;
		for (Class<?> c : FivefoldArmor.IMMUNE) if (c.isAssignableFrom(effect)) return true;
		return false;
	}

	public static float lifeShare(Hero h) { return h.buff(LongevityPearl.Pearl.class) != null ? 0.3f : 0f; }

	public static float hpMult(Hero h) { return h.buff(LongevityPearl.Pearl.class) != null ? 1.1f : 1f; }

	public static float regenDelay(Char ch) { return ch.buff(LongevityPearl.Pearl.class) != null ? 0.5f : 1f; }

	/** 0.49: the three paths' seal */
	public static float damageMult(Hero h) { return h.buff(TriPathSeal.Seal3.class) != null ? 1.15f : 1f; }
	public static float takenMult(Hero h) { return h.buff(TriPathSeal.Seal3.class) != null ? 0.9f : 1f; }
	/** 0.49: the heaven-veiling ring halves what heaven's watch notices */
	public static float watchMult(Hero h) { return h != null && h.buff(VeilingRing.Veil.class) != null ? 0.5f : 1f; }

	public static float tribulationMult(Hero h) { return h.buff(ThunderSeal.Seal.class) != null ? 0.6f : 1f; }

	/** struck: the thunder seal answers a blow from beside */
	public static void onStruck(Hero h, Char enemy, int damage) {
		if (enemy == null || !enemy.isAlive() || damage <= 0 || h.buff(ThunderSeal.Seal.class) == null) return;
		if (!Dungeon.level.adjacent(h.pos, enemy.pos) || Random.Int(4) != 0) return;
		int dmg = Random.NormalIntRange(3 + Dungeon.depth, 6 + 2 * Dungeon.depth);
		if (h.sprite != null && h.sprite.parent != null && enemy.sprite != null) {
			h.sprite.parent.add(new Lightning(h.pos, enemy.pos, null));
		}
		enemy.damage(dmg, new Electricity());
		if (enemy.isAlive() && !Char.hasProp(enemy, Char.Property.BOSS)) Buff.prolong(enemy, Paralysis.class, 1f);
	}

	/** hit: the gu king's band poisons and bites deeper into the poisoned; the calamity sword burns and arcs */
	public static int onHit(Hero h, Char enemy, int damage) {
		if (h.buff(GuKingBand.Band.class) != null) {
			if (enemy.buff(Poison.class) != null) damage = Math.round(damage * 1.2f);
			if (Random.Int(10) < 3) Buff.affect(enemy, Poison.class).extend(3 + Dungeon.depth / 4f);
		}
		return damage;
	}

	// ================= the marvels =================

	/** a marvel worn in a ring slot: always known, never cursed, not upgradable */
	public static abstract class MarvelRing extends Ring {
		protected abstract int icon();
		@Override public void reset() { super.reset(); image = ItemSpriteSheet.MARVELS + icon(); }
		@Override public int image() { return ItemSpriteSheet.MARVELS + icon(); }
		@Override public ItemSprite.Glowing glowing() { return new ItemSprite.Glowing(0xFFE070, 2f); }
		@Override public boolean isKnown() { return true; }
		@Override public boolean isIdentified() { return true; }
		@Override public boolean isUpgradable() { return false; }
		@Override public String name() { return Messages.get(this, "name"); }
		@Override public String desc() { return Messages.get(this, "desc"); }
		@Override public String info() { return desc(); }
		@Override public void onHeroGainExp(float levelPercent, Hero hero) { }
		@Override public Item random() { return this; }
		@Override public int value() { return 0; }
	}

	/** 만환귀일환: every kind of ring in one; each power at 1 + realm/2 (max +5), through unseen phantom rings */
	public static class MyriadRing extends MarvelRing {
		{ unique = true; }
		private final ArrayList<Buff> phantoms = new ArrayList<>();
		private int shownLevel = -1;
		@Override protected int icon() { return 0; }

		static int power() {
			Hero h = Dungeon.hero;
			return h == null ? 0 : Math.min(4, Realm.of(h.lvl).ordinal() / 2);
		}

		@Override public String info() { return Messages.get(this, "desc", power() + 1); }

		@Override
		public void activate(Char ch) {
			super.activate(ch);
			clear();
			shownLevel = power();
			for (Class<?> k : Generator.Category.RING.classes) {
				Ring p = (Ring) Reflection.newInstance(k);
				if (p == null) continue;
				p.cursed = false;
				p.level(shownLevel);
				HashSet<Buff> before = new HashSet<>(ch.buffs());
				p.activate(ch);
				for (Buff b : ch.buffs()) if (!before.contains(b)) phantoms.add(b);
			}
			if (ch instanceof Hero && Dungeon.hero == ch) ((Hero) ch).updateHT(false);
		}

		private void clear() {
			for (Buff b : phantoms) b.detach();
			phantoms.clear();
		}

		@Override
		public boolean doUnequip(Hero hero, boolean collect, boolean single) {
			if (super.doUnequip(hero, collect, single)) {
				clear();
				hero.updateHT(false);
				return true;
			}
			return false;
		}

		@Override protected RingBuff buff() { return new Myriad(); }

		public class Myriad extends RingBuff {
			@Override public boolean act() {
				if (power() != shownLevel && target != null) activate(target);
				return super.act();
			}
		}
	}

	/** 장생영주: lifespan +30%, max HP +10%, regeneration twice as fast */
	public static class LongevityPearl extends MarvelRing {
		{ unique = true; }
		@Override protected int icon() { return 3; }
		@Override protected RingBuff buff() { return new Pearl(); }
		public class Pearl extends RingBuff { }
		@Override public void activate(Char ch) {
			super.activate(ch);
			if (ch instanceof Hero && Dungeon.hero == ch) ((Hero) ch).updateHT(false);
		}
		@Override public boolean doUnequip(Hero hero, boolean collect, boolean single) {
			if (super.doUnequip(hero, collect, single)) { hero.updateHT(false); return true; }
			return false;
		}
	}

	/** 뇌정천인: tribulation strikes x0.6, a quarter of the blows from beside are answered by lightning */
	public static class ThunderSeal extends MarvelRing {
		{ unique = true; }
		@Override protected int icon() { return 4; }
		@Override protected RingBuff buff() { return new Seal(); }
		public class Seal extends RingBuff {
			{ immunities.add(Electricity.class); }
		}
	}

	/** 만독고왕환: immune to poisons and foul gases; hits poison (30%), poisoned foes take +20% */
	public static class GuKingBand extends MarvelRing {
		{ unique = true; }
		@Override protected int icon() { return 5; }
		@Override protected RingBuff buff() { return new Band(); }
		public class Band extends RingBuff {
			{
				immunities.add(Poison.class);
				immunities.add(ToxicGas.class);
				immunities.add(CorrosiveGas.class);
				immunities.add(Corrosion.class);
				immunities.add(StenchGas.class);
				immunities.add(Ooze.class);
			}
		}
	}

	/** 오행현천갑: tier 5, damage taken -20%, immune to burning, frost, chill and ooze */
	public static class FivefoldArmor extends Robes.XianxiaArmor {
		static final Class<?>[] IMMUNE = {Burning.class, Frost.class, Chill.class, Freezing.class, Ooze.class};
		{ image = ItemSpriteSheet.MARVELS + 1; unique = true; }
		public FivefoldArmor() { super(5); }
		@Override public ItemSprite.Glowing glowing() { return new ItemSprite.Glowing(0xFFE070, 2f); }
		@Override public int STRReq(int lvl) { return 10; }
		@Override public int proc(Char attacker, Char defender, int damage) {
			return super.proc(attacker, defender, Math.round(damage * 0.8f));
		}
	}

	/** 겁화천도검: tier 6 sword; a quarter of hits set ablaze, a fifth arc to two more foes, kills give qi */
	public static class CalamitySword extends Arms.XianxiaWeapon {
		{
			image = ItemSpriteSheet.MARVELS + 2;
			hitSound = Assets.Sounds.HIT_SLASH;
			hitSoundPitch = 0.9f;
			tier = 6;
			unique = true;
		}
		@Override public Art art() { return Art.SWORD; }
		@Override public ItemSprite.Glowing glowing() { return new ItemSprite.Glowing(0xFF6020, 1.5f); }
		@Override public int STRReq(int lvl) { return 10; }
		@Override public int proc(Char attacker, Char defender, int damage) {
			if (Random.Int(4) == 0) Buff.affect(defender, Burning.class).reignite(defender);
			if (Random.Int(5) == 0) {
				int jumps = 0;
				for (int o : PathFinder.NEIGHBOURS8) {
					if (jumps >= 2) break;
					Char c = Actor.findChar(defender.pos + o);
					if (c == null || c == attacker || c.alignment == attacker.alignment) continue;
					c.damage(Math.max(1, damage / 2), new Electricity());
					if (attacker.sprite != null && attacker.sprite.parent != null) attacker.sprite.parent.add(new Lightning(defender.pos, c.pos, null));
					jumps++;
				}
			}
			if (attacker instanceof Hero && damage >= defender.HP + defender.shielding() && ((Hero) attacker).heroClass.isXianxia()) {
				Qi.get((Hero) attacker).gain(3);
			}
			return super.proc(attacker, defender, damage);
		}
	}

	// ================= 0.49: the upper realm's marvels =================

	/** 삼도귀일인: damage +15%, damage taken -10% */
	public static class TriPathSeal extends MarvelRing {
		{ unique = true; }
		@Override protected int icon() { return 6; }
		@Override protected RingBuff buff() { return new Seal3(); }
		public class Seal3 extends RingBuff { }
	}

	/** 천기차폐환: heaven's watch gains half as much */
	public static class VeilingRing extends MarvelRing {
		{ unique = true; }
		@Override protected int icon() { return 10; }
		@Override protected RingBuff buff() { return new Veil(); }
		public class Veil extends RingBuff { }
	}

	/** 교룡역린갑: tier 6, damage taken -20% (-40% standing in water), immune to ooze */
	public static class DragonScaleArmor extends Robes.XianxiaArmor {
		{ image = ItemSpriteSheet.MARVELS + 7; unique = true; }
		public DragonScaleArmor() { super(6); }
		@Override public ItemSprite.Glowing glowing() { return new ItemSprite.Glowing(0x60C0FF, 2f); }
		@Override public int STRReq(int lvl) { return 10; }
		@Override public int proc(Char attacker, Char defender, int damage) {
			boolean wet = Dungeon.level != null && Dungeon.level.water[defender.pos];
			return super.proc(attacker, defender, Math.round(damage * (wet ? 0.6f : 0.8f)));
		}
	}

	/** 혈해마극: tier 7 halberd, reach 2; heals 15% of the damage, a third of hits bleed */
	public static class BloodSeaHalberd extends Arms.XianxiaWeapon {
		{
			image = ItemSpriteSheet.MARVELS + 8;
			hitSound = Assets.Sounds.HIT_STAB;
			hitSoundPitch = 0.8f;
			tier = 7;
			RCH = 2;
			DLY = 1.2f;
			unique = true;
		}
		@Override public Art art() { return Art.WEAPONRY; }
		@Override public ItemSprite.Glowing glowing() { return new ItemSprite.Glowing(0xC01020, 1.5f); }
		@Override public int STRReq(int lvl) { return 10; }
		@Override public int proc(Char attacker, Char defender, int damage) {
			if (Random.Int(3) == 0) Buff.affect(defender, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding.class).set(Math.max(1, damage / 3f));
			int heal = Math.min(attacker.HT - attacker.HP, Math.round(damage * 0.15f));
			if (heal > 0) {
				attacker.HP += heal;
				if (attacker.sprite != null) attacker.sprite.showStatusWithIcon(CharSprite.POSITIVE, Integer.toString(heal), com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText.HEALING);
			}
			return super.proc(attacker, defender, damage);
		}
	}

	/** 천외비검: tier 8 sword, accuracy +20%; three hits in ten send a flying sword at another foe within 4 for 60% */
	public static class HeavenSword extends Arms.XianxiaWeapon {
		{
			image = ItemSpriteSheet.MARVELS + 9;
			hitSound = Assets.Sounds.HIT_SLASH;
			hitSoundPitch = 1.1f;
			tier = 8;
			ACC = 1.2f;
			unique = true;
		}
		@Override public Art art() { return Art.SWORD; }
		@Override public ItemSprite.Glowing glowing() { return new ItemSprite.Glowing(0xE0F0FF, 1.5f); }
		@Override public int STRReq(int lvl) { return 10; }
		@Override public int proc(Char attacker, Char defender, int damage) {
			if (Random.Int(10) < 3) {
				ArrayList<Char> others = new ArrayList<>();
				for (Char c : Actor.chars()) {
					if (c == defender || c == attacker || !c.isAlive() || c.alignment == attacker.alignment) continue;
					if (c.alignment != Char.Alignment.ENEMY || Dungeon.level.distance(attacker.pos, c.pos) > 4) continue;
					if (!Dungeon.level.heroFOV[c.pos]) continue;
					others.add(c);
				}
				if (!others.isEmpty()) {
					Char c = Random.element(others);
					final int dmg = Math.max(1, Math.round(damage * 0.6f));
					if (attacker.sprite != null && attacker.sprite.parent != null) {
						com.shatteredpixel.shatteredpixeldungeon.xianxia.HeroFx.swordQi(attacker, c.pos, () -> { if (c.isAlive()) c.damage(dmg, attacker); });
					} else c.damage(dmg, attacker);
				}
			}
			return super.proc(attacker, defender, damage);
		}
	}
}
