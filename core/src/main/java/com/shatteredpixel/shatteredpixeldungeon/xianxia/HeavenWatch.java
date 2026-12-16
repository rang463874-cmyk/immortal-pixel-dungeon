/*
 * Xianxia Dungeon, a mod of Shattered Pixel Dungeon (GPLv3).
 */

package com.shatteredpixel.shatteredpixeldungeon.xianxia;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.Lightning;
import com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.items.SpiritPill;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.mobs.Elites;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.mobs.NpcSprites;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.mobs.SwordCultivator;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.mobs.UpperBoss;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;

import java.util.ArrayList;

/**
 * 0.43 (owner): 천도의 감시 (the heavenly dao's watch), the upper realm's pressure. A 천기 (heaven's secret) gauge
 * 0..100 rises with strong arts (qi spent), slaughter (kills, more for kills in quick succession and for elites) and
 * forbidden arts (burning lifespan; the demonic and ghost paths draw more notice, the Buddhist less), and sinks slowly,
 * faster while the hero meditates. At {@link #LIGHTNING} heaven sends three waves of marked lightning around the hero
 * (never lethal, like the tribulations), at {@link #SOLDIERS} heavenly soldiers come down to hunt the hero. Only on the
 * upper realm's regular floors; punishments wait while a boss lives.
 */
public class HeavenWatch extends Buff {

	{
		type = buffType.NEUTRAL;
		revivePersists = true;
	}

	public static final float MAX = 100f;
	public static final float LIGHTNING = 60f;
	public static final float SOLDIERS = 100f;
	static final float DECAY = 0.04f, REST_DECAY = 0.16f;
	static final int BOLT_WAVES = 3;

	public float gauge = 0f;
	private float lastKill = -100f;
	private int wavesLeft = 0;
	private int[] marked = null;
	private boolean warned = false;

	public static HeavenWatch get(Hero h) {
		HeavenWatch w = h.buff(HeavenWatch.class);
		return w != null ? w : Buff.affect(h, HeavenWatch.class);
	}

	static boolean watching() {
		Hero h = Dungeon.hero;
		return h != null && h.heroClass.isXianxia() && Dungeon.level != null && Dungeon.branch == 0
				&& XianxiaHooks.isUpper(Dungeon.depth);
	}

	/** the path's weight on heaven's scales */
	static float pathMult(Hero h) {
		if (h.heroClass == HeroClass.DEMONIC || h.heroClass == HeroClass.GHOST) return 1.3f;
		if (h.heroClass == HeroClass.BUDDHIST) return 0.8f;
		return 1f;
	}

	public static void add(Hero h, float amount) {
		if (!watching() || amount <= 0) return;
		HeavenWatch w = get(h);
		w.gauge = Math.min(MAX, w.gauge + amount * pathMult(h) * com.shatteredpixel.shatteredpixeldungeon.xianxia.items.Marvels.watchMult(h)); //0.49: the veiling ring
		BuffIndicator.refreshHero();
	}

	/** Qi.pay: strong arts are seen */
	public static void onQi(Char ch, int amount) {
		if (ch instanceof Hero) add((Hero) ch, amount * 0.06f);
	}

	/** Lifespan.burnLife: a forbidden art */
	public static void onForbidden(Hero h, float amount) {
		add(h, amount);
	}

	/** XianxiaHooks.onEnemyDeath */
	public static void onKill(Hero h, Mob m) {
		if (!watching()) return;
		HeavenWatch w = get(h);
		if (m instanceof HeavenlySoldier) {
			w.gauge = Math.max(0, w.gauge - 8);
			Qi.get(h).gain(5);
			if (XianxiaChallenges.pillsAllowed() && Random.Float() < 0.3f && !Dungeon.level.solid[m.pos]) XianxiaHooks.dropAt(new SpiritPill(), m.pos);
			BuffIndicator.refreshHero();
			return;
		}
		float now = Actor.now();
		float g = 1.2f;
		if (now - w.lastKill <= 5) g += 1.8f; //slaughter
		g += 2f * Elites.count(m);
		w.lastKill = now;
		add(h, g);
	}

	private static boolean bossAlive() {
		for (Mob m : Dungeon.level.mobs) if (m instanceof UpperBoss && m.isAlive()) return true;
		return false;
	}

	@Override
	public boolean act() {
		Hero h = (Hero) target;
		if (marked != null) strike(h);
		if (gauge > 0) {
			gauge = Math.max(0, gauge - DECAY - (h.resting ? REST_DECAY : 0));
		}
		if (watching() && h.isAlive() && marked == null && wavesLeft <= 0 && !bossAlive()) {
			if (gauge >= SOLDIERS) {
				descend(h);
				gauge = 45f;
				warned = false;
			} else if (gauge >= LIGHTNING) {
				GLog.n(Messages.get(HeavenWatch.class, "lightning"));
				wavesLeft = BOLT_WAVES;
				gauge -= 20f;
				warned = false;
			} else if (gauge >= LIGHTNING - 15 && !warned) {
				warned = true;
				GLog.w(Messages.get(HeavenWatch.class, "warn"));
			}
		}
		if (marked == null && wavesLeft > 0 && watching()) markWave(h);
		if (!watching()) { marked = null; wavesLeft = 0; }
		spend(TICK);
		return true;
	}

	private void markWave(Hero h) {
		wavesLeft--;
		ArrayList<Integer> cells = new ArrayList<>();
		cells.add(h.pos);
		ArrayList<Integer> pool = new ArrayList<>();
		for (int c = 0; c < Dungeon.level.length(); c++) {
			if (c != h.pos && !Dungeon.level.solid[c] && Dungeon.level.distance(h.pos, c) <= 2) pool.add(c);
		}
		int n = 4 + Dungeon.depth / 10;
		while (n-- > 0 && !pool.isEmpty()) cells.add(pool.remove(Random.Int(pool.size())));
		marked = new int[cells.size()];
		for (int i = 0; i < marked.length; i++) marked[i] = cells.get(i);
		showMarks();
		h.interrupt();
	}

	private void showMarks() {
		if (marked == null) return;
		for (int c : marked) {
			TargetedCell tc = GameScene.targetedCell(c, 1);
			if (tc != null) tc.hardlight(0.6f, 0.8f, 1f);
		}
	}

	private void strike(Hero h) {
		int[] cells = marked;
		marked = null;
		if (h.sprite != null && h.sprite.parent != null) {
			ArrayList<Lightning.Arc> arcs = new ArrayList<>();
			for (int c : cells) {
				PointF to = DungeonTilemap.tileCenterToWorld(c);
				arcs.add(new Lightning.Arc(new PointF(to.x + Random.Float(-6, 6), to.y - 80), to));
			}
			h.sprite.parent.addToFront(new Lightning(arcs, null));
			PixelScene.shake(1, 0.2f);
		}
		Sample.INSTANCE.play(Assets.Sounds.LIGHTNING);
		for (int c : cells) {
			Char ch = Actor.findChar(c);
			if (ch == null || !ch.isAlive()) continue;
			if (ch == h) {
				int dmg = Math.round(h.HT * 0.12f);
				dmg = Math.min(dmg, h.HP - 1); //heaven punishes, it doesn't kill
				if (dmg > 0) h.damage(dmg, this);
				GLog.n(Messages.get(HeavenWatch.class, "struck"));
			} else if (ch instanceof Mob && !(ch instanceof HeavenlySoldier)) {
				ch.damage(Math.max(1, ch.HT / 6), this);
			}
		}
	}

	private void descend(Hero h) {
		int n = 2 + (Dungeon.depth - XianxiaHooks.UPPER_FIRST) / 8;
		ArrayList<Integer> far = new ArrayList<>(), near = new ArrayList<>();
		for (int c = 0; c < Dungeon.level.length(); c++) {
			if (!Dungeon.level.passable[c] || Actor.findChar(c) != null) continue;
			int d = Dungeon.level.distance(h.pos, c);
			if (d >= 5 && d <= 10) far.add(c);
			else if (d >= 3 && d <= 14) near.add(c);
		}
		if (far.isEmpty()) far = near;
		int made = 0;
		while (n-- > 0 && !far.isEmpty()) {
			HeavenlySoldier s = new HeavenlySoldier();
			s.pos = far.remove(Random.Int(far.size()));
			s.state = s.HUNTING;
			GameScene.add(s, 1f);
			s.aggro(h);
			made++;
		}
		if (made > 0) {
			GLog.n(Messages.get(HeavenWatch.class, "soldiers"));
			Sample.INSTANCE.play(Assets.Sounds.CHALLENGE);
			h.interrupt();
		}
	}

	@Override
	public void fx(boolean on) {
		if (on) showMarks();
	}

	@Override
	public int icon() {
		return watching() && gauge >= 1 ? BuffIndicator.LIGHT : BuffIndicator.NONE;
	}

	@Override
	public void tintIcon(Image icon) {
		float f = Math.min(1f, gauge / MAX);
		icon.hardlight(1f, 1f - 0.6f * f, 1f - f);
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString((int) gauge);
	}

	@Override
	public String name() {
		return Messages.get(this, "name");
	}

	@Override
	public String desc() {
		return Messages.get(this, "desc", (int) gauge, (int) LIGHTNING, (int) SOLDIERS);
	}

	@Override
	public void storeInBundle(Bundle b) {
		super.storeInBundle(b);
		b.put("gauge", gauge);
		b.put("waves", wavesLeft);
		if (marked != null) b.put("marked", marked);
		b.put("warned", warned);
	}

	@Override
	public void restoreFromBundle(Bundle b) {
		super.restoreFromBundle(b);
		gauge = b.getFloat("gauge");
		wavesLeft = b.getInt("waves");
		marked = b.contains("marked") ? b.getIntArray("marked") : null;
		warned = b.getBoolean("warned");
	}

	/** 천병: a heavenly soldier sent down to hunt the one heaven watches */
	public static class HeavenlySoldier extends SwordCultivator {
		{
			spriteClass = SoldierSprite.class;
		}

		public HeavenlySoldier() {
			super();
			HT = Math.round(HT * 1.25f);
			HP = HT;
			EXP = Math.max(1, EXP / 2);
		}

		@Override public int baseMin() { return Math.round(super.baseMin() * 1.15f); }
		@Override public int baseMax() { return Math.round(super.baseMax() * 1.15f); }
		@Override public int tintColor() { return 0xFFE070; }
		@Override public String name() { return Messages.get(HeavenWatch.class, "soldier_name"); }
		@Override public String description() { return Messages.get(HeavenWatch.class, "soldier_desc"); }
	}

	public static class SoldierSprite extends NpcSprites.OrthodoxPursuer {
		@Override
		public void resetColor() {
			super.resetColor();
			tint(0xFFD040, 0.35f);
		}
	}
}
