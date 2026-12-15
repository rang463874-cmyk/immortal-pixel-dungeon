/*
 * Xianxia Dungeon, a mod of Shattered Pixel Dungeon (GPLv3).
 */

package com.shatteredpixel.shatteredpixeldungeon.xianxia;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;

import java.util.HashMap;

/**
 * Xianxia 0.34 (owner: attack effects for ordinary monsters too): when a monster that isn't a boss lands a melee blow,
 * a picture shows on the one it hit: claw streaks (beasts with claws, ghosts), a closing bite (rats, wolves, snakes,
 * insects), a shock burst (golems, slimes, brutes, fists) or the hero's blade slash (armed people, the default). The
 * colour follows the monster's nature: fire, ice, lightning, acid, demonic, undead, else blood red / steel white.
 * Pictures by tools/xianxiaart/make_mob_fx.py. The xianxia casters' bolts also burst on the target (`boltHit`).
 * Nothing is drawn without a GameScene or out of the hero's sight.
 */
public class MobFx {

	public enum Style { SLASH, CLAW, BITE, SMASH }

	private static final HashMap<String, Style> STYLES = new HashMap<>();
	private static void put(Style s, String... names) {
		for (String n : names) STYLES.put(n, s);
	}
	static {
		put(Style.BITE, "Rat", "Albino", "FetidRat", "Crab", "GreatCrab", "HermitCrab", "Piranha", "PhantomPiranha", "Snake",
				"Spinner", "FungalSpinner", "Bat", "Ghoul", "Swarm", "Mimic", "GoldenMimic", "CrystalMimic", "EbonyMimic",
				"GuInsect", "Jiangshi", "Insect", "BloodWolf", "YaoPursuer", "IronCub", "SpiritFox", "QiFox", "ThunderJiao",
				"InnerBeast", "Vine");
		put(Style.CLAW, "Scorpio", "Acidic", "RipperDemon", "Succubus", "Wraith", "TormentedSpirit", "Bee", "IronBear",
				"BloodShade", "BloodGhost", "NineTailFox", "ThunderHawk", "DemonAvatar", "TribulationPhantom");
		put(Style.SMASH, "Golem", "Slime", "CausticSlime", "Elemental", "FireElemental", "FrostElemental", "ShockElemental",
				"ChaosElemental", "Brute", "ArmoredBrute", "Monk", "Senior", "DM100", "DM200", "DM201", "LeyGolem", "PillMutant",
				"AncientRemnant", "CrystalGuardian", "SoulPilgrim", "GolemSpriteT", "Statue");
	}

	public static Style style(Char ch) {
		for (Class<?> c = ch.getClass(); c != null && c != Mob.class && c != Object.class; c = c.getSuperclass()) {
			Style s = STYLES.get(c.getSimpleName());
			if (s != null) return s;
		}
		if (Char.hasProp(ch, Char.Property.INORGANIC)) return Style.SMASH;
		return Style.SLASH;
	}

	/** r, g, b of the picture's tint */
	private static float[] colour(Char ch, Style s) {
		if (Char.hasProp(ch, Char.Property.FIERY)) return new float[]{1f, 0.55f, 0.15f};
		if (Char.hasProp(ch, Char.Property.ICY)) return new float[]{0.55f, 0.85f, 1f};
		if (Char.hasProp(ch, Char.Property.ELECTRIC)) return new float[]{1f, 0.95f, 0.35f};
		if (Char.hasProp(ch, Char.Property.ACIDIC)) return new float[]{0.55f, 1f, 0.3f};
		if (Char.hasProp(ch, Char.Property.DEMONIC)) return new float[]{0.9f, 0.2f, 0.35f};
		if (Char.hasProp(ch, Char.Property.UNDEAD)) return new float[]{0.7f, 0.55f, 1f};
		switch (s) {
			case CLAW: case BITE: return new float[]{1f, 0.3f, 0.25f};
			case SMASH: return new float[]{1f, 0.85f, 0.6f};
			default: return new float[]{0.92f, 0.94f, 1f};
		}
	}

	private static boolean on() {
		return ShatteredPixelDungeon.scene() instanceof GameScene && Dungeon.level != null;
	}

	/** Char.attack, after a blow lands (//Xianxia): melee blows of monsters that aren't bosses */
	public static void melee(Char attacker, Char target, int dmg) {
		if (!(attacker instanceof Mob) || Char.hasProp(attacker, Char.Property.BOSS)) return;
		if (!on() || target == null || target.sprite == null || attacker.sprite == null) return;
		if (!Dungeon.level.adjacent(attacker.pos, target.pos)) return;
		if (target.pos < 0 || target.pos >= Dungeon.level.length() || !Dungeon.level.heroFOV[target.pos]) return;
		Style s = style(attacker);
		PointF a = DungeonTilemap.tileCenterToWorld(attacker.pos);
		PointF b = DungeonTilemap.tileCenterToWorld(target.pos);
		float ang = (float) Math.toDegrees(Math.atan2(b.y - a.y, b.x - a.x));
		boolean kill = dmg >= target.HP + target.shielding();
		GameScene.effect(new Fx(s, colour(attacker, s), b, ang, kill));
	}

	/** the casters' bolts (LowerMob/UpperMob.castBolt): a burst where the bolt hits */
	public static void boltHit(int boltType, int cell) {
		if (!on() || cell < 0 || cell >= Dungeon.level.length() || !Dungeon.level.heroFOV[cell]) return;
		SpiritRoot.Element e = null;
		float[] tint = null;
		switch (boltType) {
			case MagicMissile.FIRE: case MagicMissile.SHAMAN_RED: e = SpiritRoot.Element.FIRE; break;
			case MagicMissile.FROST: case MagicMissile.SHAMAN_BLUE: e = SpiritRoot.Element.WATER; break;
			case MagicMissile.FOLIAGE: e = SpiritRoot.Element.WOOD; break;
			case MagicMissile.EARTH: e = SpiritRoot.Element.EARTH; break;
			case MagicMissile.SHAMAN_PURPLE: case MagicMissile.LIGHT_MISSILE: e = SpiritRoot.Element.METAL; break;
			case MagicMissile.SHADOW: tint = new float[]{0.6f, 0.3f, 0.9f}; break;
			case MagicMissile.CORROSION: case MagicMissile.POISON: tint = new float[]{0.55f, 1f, 0.3f}; break;
			default: tint = new float[]{0.85f, 0.85f, 1f};
		}
		if (e != null) HeroFx.impact(e, cell, false);
		else GameScene.effect(new Fx(Style.SMASH, tint, DungeonTilemap.tileCenterToWorld(cell), 0, false));
	}

	private static class Fx extends Image {
		private final Style style;
		private final float life, base, dx, dy;
		private final PointF at;
		private float left;

		Fx(Style style, float[] c, PointF at, float ang, boolean kill) {
			super(asset(style));
			this.style = style;
			this.at = at;
			hardlight(c[0], c[1], c[2]);
			float size = style == Style.SLASH ? 20f : style == Style.SMASH ? 16f : 15f;
			if (kill) size *= 1.25f;
			base = size / width;
			life = left = style == Style.BITE ? 0.32f : style == Style.SMASH ? 0.3f : 0.26f;
			origin.set(width / 2f, height / 2f);
			switch (style) {
				case SLASH: angle = ang + Random.Float(-25f, 25f); break;
				case CLAW: angle = ang - 45f + Random.Float(-20f, 20f); break; //the picture's streaks run bottom-left to top-right
				case BITE: angle = ang + 90f; break; //the jaws close across the blow
				default: angle = Random.Float(360f);
			}
			double r = Math.toRadians(ang);
			dx = (float) Math.cos(r) * 5f;
			dy = (float) Math.sin(r) * 5f;
			update(0);
		}

		private static String asset(Style s) {
			switch (s) {
				case CLAW: return "effects/xianxia_mob_claw.png";
				case BITE: return "effects/xianxia_mob_bite.png";
				case SMASH: return "effects/xianxia_mob_smash.png";
				default: return "effects/xianxia_slash_line.png";
			}
		}

		private void update(float p) {
			float m = 0;
			switch (style) {
				case SLASH: case CLAW:
					m = p - 0.5f;
					scale.set(base);
					break;
				case BITE: //the jaws snap shut
					scale.set(base, base * (p < 0.45f ? 1.35f - 0.75f * p / 0.45f : 0.6f));
					break;
				default:
					scale.set(base * (0.5f + 0.7f * Math.min(1f, p / 0.5f)));
			}
			x = at.x + dx * m - origin.x;
			y = at.y + dy * m - origin.y;
			alpha(p < 0.5f ? 1f : 1f - (p - 0.5f) / 0.5f);
		}

		@Override
		public void update() {
			super.update();
			left -= Game.elapsed;
			if (left <= 0) { killAndErase(); return; }
			update(1f - left / life);
		}
	}
}
