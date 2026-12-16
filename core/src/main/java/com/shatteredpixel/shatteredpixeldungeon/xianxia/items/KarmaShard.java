/*
 * Xianxia Dungeon, a mod of Shattered Pixel Dungeon (GPLv3).
 */

package com.shatteredpixel.shatteredpixeldungeon.xianxia.items;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.Karma;
import com.watabou.noosa.audio.Sample;

import java.util.ArrayList;

/**
 * Xianxia 0.46: 업화 결정, what a slain karma avatar leaves. Refining one burns a piece of karma into a lasting blessing
 * (`Karma.Boon`: +3% damage and max HP a stack, 10 stacks, 15 at karma level 9+).
 */
public class KarmaShard extends Item {

	public static final String AC_REFINE = "REFINE";

	{
		stackable = true;
		defaultAction = AC_REFINE;
	}

	@Override public int image() { return ItemSpriteSheet.MONSTER_LOOT + 21; }
	@Override public ItemSprite.Glowing glowing() { return new ItemSprite.Glowing(0xD02040); }
	@Override public boolean isUpgradable() { return false; }
	@Override public boolean isIdentified() { return true; }
	@Override public int value() { return 60 * quantity; }

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> a = super.actions(hero);
		a.add(AC_REFINE);
		return a;
	}

	@Override
	public String actionName(String action, Hero hero) {
		if (action.equals(AC_REFINE)) return Messages.get(this, "ac_refine");
		return super.actionName(action, hero);
	}

	@Override
	public void execute(Hero hero, String action) {
		super.execute(hero, action);
		if (!action.equals(AC_REFINE)) return;
		if (!Karma.Boon.add(hero)) {
			GLog.w(Messages.get(this, "full"));
			return;
		}
		detach(hero.belongings.backpack);
		if (hero.sprite != null) {
			hero.sprite.operate(hero.pos);
			hero.sprite.emitter().burst(Speck.factory(Speck.UP), 6);
		}
		Sample.INSTANCE.play(Assets.Sounds.BURNING);
		GLog.p(Messages.get(this, "refined"));
		hero.spendAndNext(1f);
	}
}
