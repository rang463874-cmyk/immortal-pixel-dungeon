/*
 * Xianxia Dungeon, a mod of Shattered Pixel Dungeon (GPLv3).
 */

package com.shatteredpixel.shatteredpixeldungeon.xianxia;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.DeviceCompat;

/**
 * Xianxia 0.45 (owner): 업장 (karmic burden) levels for replaying, like an ascension ladder. Level n holds the rules
 * of every level below it. Reincarnating after the final boss at the highest open level opens the next one (kept in
 * the settings, not the save). The level is picked on the hero select screen; it raises the final score.
 */
public class Karma {

	public static final int MAX = 10;

	private static final String KEY_MAX = "xianxia_karma_max";
	private static final String KEY_LAST = "xianxia_karma_last";

	/** set by WndKarma on the hero select screen, taken by onInitHero */
	public static int pending = 0;

	public static int maxUnlocked() {
		if (DeviceCompat.isDebug()) return MAX;
		return SPDSettings.getInt(KEY_MAX, 0, 0, MAX);
	}

	public static int last() {
		return SPDSettings.getInt(KEY_LAST, 0, 0, MAX);
	}

	public static void remember(int level) {
		SPDSettings.put(KEY_LAST, level);
	}

	/** the running hero's level */
	public static int level() {
		Hero h = Dungeon.hero;
		if (h == null) return 0;
		Mark m = h.buff(Mark.class);
		return m == null ? 0 : m.level;
	}

	private static boolean at(int n) {
		return level() >= n;
	}

	public static void onInitHero(Hero h) {
		if (pending > 0 && !Dungeon.daily) Buff.affect(h, Mark.class).level = Math.min(MAX, pending);
		pending = 0;
	}

	/** Rebirth.reincarnate after the final boss: the next level opens when this run was at the highest one */
	public static void onFinalVictory() {
		int lv = level();
		int max = SPDSettings.getInt(KEY_MAX, 0, 0, MAX);
		if (lv >= max && max < MAX) {
			SPDSettings.put(KEY_MAX, max + 1);
			GLog.p(Messages.get(Karma.class, "unlocked", max + 1));
		}
	}

	// ---- the rules (cumulative) ----

	/** 1: regular foes +15% HP, 10: +15% more */
	public static float mobHpMult() {
		return 1f + (at(1) ? 0.15f : 0f) + (at(10) ? 0.15f : 0f);
	}

	/** 2: meditation and kills give 15% less exp */
	public static float expMult() { return at(2) ? 0.85f : 1f; }

	/** 3: elites half again as often */
	public static float eliteMult() { return at(3) ? 1.5f : 1f; }

	/** 4: foes deal +10%, 10: +15% more */
	public static float dealtMult() {
		return 1f + (at(4) ? 0.10f : 0f) + (at(10) ? 0.15f : 0f);
	}

	/** 5: tribulation lightning +25% */
	public static float tribulationMult() { return at(5) ? 1.25f : 1f; }

	/** 6: lifespan -20% */
	public static float lifeMult() { return at(6) ? 0.8f : 1f; }

	/** 7: shops (gold and contribution) +25% */
	public static float shopMult() { return at(7) ? 1.25f : 1f; }

	/** 8: bosses +25% HP */
	public static float bossHpMult() { return at(8) ? 1.25f : 1f; }

	/** 9: natural regeneration takes twice as long */
	public static float regenDelay() { return at(9) ? 2f : 1f; }

	/** 10: no revival from pills, talismans or threads */
	public static boolean noRevive() { return at(10); }

	public static float scoreMult() { return 1f + 0.25f * level(); }

	/** Level.createMob, before the elite roll */
	public static void onMobCreated(Mob m) {
		float f = mobHpMult();
		if (f <= 1f || m == null || m.alignment != Char.Alignment.ENEMY) return;
		m.HT = Math.max(1, Math.round(m.HT * f));
		m.HP = m.HT;
	}

	/** UpperBoss.act, once per boss */
	public static void boostBoss(Mob m) {
		float f = bossHpMult();
		if (f <= 1f) return;
		boolean full = m.HP >= m.HT;
		m.HT = Math.max(1, Math.round(m.HT * f));
		if (full) m.HP = m.HT;
	}

	// ---- text ----

	public static String title(int level) {
		return Messages.get(Karma.class, "title", level);
	}

	/** every rule of a level, for the picker and the buff */
	public static String describe(int level) {
		if (level <= 0) return Messages.get(Karma.class, "none");
		StringBuilder sb = new StringBuilder();
		for (int i = 1; i <= level; i++) {
			if (sb.length() > 0) sb.append("\n");
			sb.append("- ").append(Messages.get(Karma.class, "l" + i));
		}
		sb.append("\n\n").append(Messages.get(Karma.class, "score", Math.round((1f + 0.25f * level) * 100)));
		return sb.toString();
	}

	/** the run's karmic burden, shown among the buffs */
	public static class Mark extends Buff {
		{
			type = buffType.NEUTRAL;
			revivePersists = true;
		}

		public int level;
		/** 0.46: floors whose karma avatar was placed, and the karma method handed out */
		public final java.util.HashSet<Integer> avatars = new java.util.HashSet<>();
		public boolean methodGiven = false;

		@Override public int icon() { return BuffIndicator.CORRUPT; }
		@Override public String iconTextDisplay() { return Integer.toString(level); }
		@Override public String name() { return title(level); }
		@Override public String desc() { return describe(level); }

		@Override public void storeInBundle(Bundle b) {
			super.storeInBundle(b);
			b.put("level", level);
			int[] a = new int[avatars.size()];
			int i = 0;
			for (int d : avatars) a[i++] = d;
			b.put("avatars", a);
			b.put("method_given", methodGiven);
		}
		@Override public void restoreFromBundle(Bundle b) {
			super.restoreFromBundle(b);
			level = b.getInt("level");
			avatars.clear();
			if (b.contains("avatars")) for (int d : b.getIntArray("avatars")) avatars.add(d);
			methodGiven = b.getBoolean("method_given");
		}
	}

	// ---- 0.46: what the higher levels open (Claude's design) ----

	/** levels at which something new opens, for the picker */
	public static final int[] CONTENT_LEVELS = {2, 3, 5, 6, 7, 9};

	/** the level the fate picker on the hero select screen is for: the pending pick, or the running hero's */
	public static int selected() {
		return Dungeon.hero != null && Dungeon.hero.buff(Mark.class) != null ? level() : pending;
	}

	/** 7: a reincarnation from such a run raises the chosen perk by two levels */
	public static int perkSteps() { return level() >= 7 ? 2 : 1; }

	/** the opened content of a level, for the picker */
	public static String contentOf(int level) {
		StringBuilder sb = new StringBuilder();
		for (int n : CONTENT_LEVELS) {
			if (n > level) break;
			sb.append("\n+ ").append(Messages.get(Karma.class, "c" + n));
		}
		return sb.length() == 0 ? "" : "\n\n" + Messages.get(Karma.class, "content") + sb;
	}

	/** 업화 결정's lasting blessing: +3% damage and max HP a stack */
	public static class Boon extends Buff {
		{
			type = buffType.POSITIVE;
			revivePersists = true;
		}

		public int stacks;

		public static int cap() { return level() >= 9 ? 15 : 10; }

		public static float mult(Char ch) {
			Boon b = ch == null ? null : ch.buff(Boon.class);
			return b == null ? 1f : 1f + 0.03f * b.stacks;
		}

		/** false when already full */
		public static boolean add(Hero h) {
			Boon b = Buff.affect(h, Boon.class);
			if (b.stacks >= cap()) return false;
			b.stacks++;
			h.updateHT(false);
			return true;
		}

		@Override public int icon() { return BuffIndicator.UPGRADE; }
		@Override public void tintIcon(com.watabou.noosa.Image icon) { icon.hardlight(0xFF4040); }
		@Override public String iconTextDisplay() { return Integer.toString(stacks); }
		@Override public String name() { return Messages.get(Karma.class, "boon_name"); }
		@Override public String desc() { return Messages.get(Karma.class, "boon_desc", 3 * stacks, stacks, cap()); }

		@Override public void storeInBundle(Bundle b) { super.storeInBundle(b); b.put("stacks", stacks); }
		@Override public void restoreFromBundle(Bundle b) { super.restoreFromBundle(b); stacks = b.getInt("stacks"); }
	}
}
