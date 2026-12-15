/*
 * Xianxia Dungeon, a mod of Shattered Pixel Dungeon (GPLv3).
 */

package com.shatteredpixel.shatteredpixeldungeon.xianxia.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChampionEnemy;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.FactionShops;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.GimmickRooms;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.XianxiaHooks;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.items.DaoLoot;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.items.Treasure;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.mobs.UpperMob.Faction;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;

/**
 * 0.40 (owner): the upper realm's quests, sections 10-13 of docs/owner/quest_design_draft.md.
 * <ul>
 * <li>10 비승 선배의 잔혼: a {@link SeniorSoul} on floor 27 asks for three relics (27: carried by a monster, 28: lying hidden
 *   out of sight, 29: carried by {@link SeniorKiller}, the senior's own martial brother). With all three it comes to the
 *   hero: an upper-grade treasure and a line about the next boss.</li>
 * <li>11 천정 현상수배: a {@link BountyBoard} on each band's shop floor (27/31/35/39) names one of the band's monsters, which
 *   appears titled and strengthened ({@link Bounty}: health x2, blows x1.3, a faction's extra effect) on one of the next two
 *   floors. Slain: gold, +20 contribution with every faction, a quarter of the time a method manual.</li>
 * <li>12 선역 쟁탈전: arriving on a band's first floor, the three factions' envoys offer a side. The chosen faction's monsters
 *   keep a {@link Truce} (stand still until struck) for the band, the opposing one's fight with {@link Zeal} (x1.2); the band's
 *   boss slain gives that faction +100 contribution and a treasure (x1.5 contribution when it is the hero's sect's; choosing
 *   against the sect costs the sect 50).</li>
 * <li>13 심마의 전조: on floors 39..41 one {@link OmenFragment} each, an image of a past choice (feeding the old man; not
 *   robbing the dead / devouring souls; staying loyal to the sect). A good past lets the hero talk it away, otherwise it must
 *   be broken (an {@link OmenShade} fight). Each one gone weakens one path of the final heart demon (cooldowns +2), all
 *   three take away its merged form's quicker skills.</li>
 * </ul>
 */
public class UpperQuests {

	public static final int SENIOR = 0, BOARD = 1, ENVOYS = 2, FRAGMENT = 3;
	/** dev tools: put this quest's piece on the current floor (-1 = off) */
	public static int forceHere = -1;

	static final String[] TITLES = {"blood_gardener", "cloudless_sky", "nine_graves", "silver_tongue", "thousand_cuts",
			"ash_wind", "moon_eater", "iron_vow"};

	public static class State extends Buff {
		{ revivePersists = true; }
		public int senior = 0; //0 not met, 1 asked, 2 done
		public boolean soulPlaced, soulCame, killerSlain;
		public boolean[] relicPlaced = new boolean[3];
		public boolean[] relicFound = new boolean[3];
		public int[] boardPlaced = {-1, -1, -1, -1}; //per band: the floor the bounty target appears on (-1 = no board yet)
		public boolean[] bountySpawned = new boolean[4], bountyDone = new boolean[4];
		public int[] bountyTitle = new int[4];
		public int[] territory = {-1, -1, -1, -1}; //per band: chosen faction ordinal, -2 declined, -1 not offered
		public boolean[] territoryPaid = new boolean[4];
		public boolean[] fragmentPlaced = new boolean[3];
		public int omens = 0; //bits: fragments resolved or broken

		@Override public boolean act() { spend(TICK * 1000); return true; }

		@Override public void storeInBundle(Bundle b) {
			super.storeInBundle(b);
			b.put("senior", senior); b.put("soul_placed", soulPlaced); b.put("soul_came", soulCame); b.put("killer_slain", killerSlain);
			b.put("relic_placed", relicPlaced); b.put("relic_found", relicFound);
			b.put("board_placed", boardPlaced); b.put("bounty_spawned", bountySpawned); b.put("bounty_done", bountyDone);
			b.put("bounty_title", bountyTitle); b.put("territory", territory); b.put("territory_paid", territoryPaid);
			b.put("fragment_placed", fragmentPlaced); b.put("omens", omens);
		}

		@Override public void restoreFromBundle(Bundle b) {
			super.restoreFromBundle(b);
			senior = b.getInt("senior"); soulPlaced = b.getBoolean("soul_placed"); soulCame = b.getBoolean("soul_came");
			killerSlain = b.getBoolean("killer_slain");
			relicPlaced = b.getBooleanArray("relic_placed"); relicFound = b.getBooleanArray("relic_found");
			boardPlaced = b.getIntArray("board_placed"); bountySpawned = b.getBooleanArray("bounty_spawned");
			bountyDone = b.getBooleanArray("bounty_done"); bountyTitle = b.getIntArray("bounty_title");
			territory = b.getIntArray("territory"); territoryPaid = b.getBooleanArray("territory_paid");
			fragmentPlaced = b.getBooleanArray("fragment_placed"); omens = b.getInt("omens");
		}
	}

	public static State state(Hero h) {
		State s = h.buff(State.class);
		return s != null ? s : Buff.affect(h, State.class);
	}

	static int band(int depth) {
		return UpperMobs.band(depth);
	}

	static boolean bandStart(int depth) {
		return XianxiaHooks.isUpper(depth) && (depth - XianxiaHooks.UPPER_FIRST) % XianxiaHooks.UPPER_BAND == 0;
	}

	// ===================== the turn hook =====================

	/** XianxiaHooks.tick */
	public static void tick(final Hero h) {
		if (!h.heroClass.isXianxia() || Dungeon.branch != 0) return;
		boolean regular = Dungeon.level instanceof RegularLevel && !Dungeon.bossLevel();
		int d = Dungeon.depth;
		if (forceHere >= 0 && regular) {
			if (force(h, forceHere)) forceHere = -1;
			return;
		}
		if (!XianxiaHooks.isUpper(d)) return;
		final State s = state(h);

		if (regular) {
			//10: the senior's remnant soul and its relics
			if (!s.soulPlaced && d == XianxiaHooks.UPPER_FIRST && placeSoul(h, false)) s.soulPlaced = true;
			for (int i = 0; i < 3; i++) {
				if (!s.relicPlaced[i] && d >= XianxiaHooks.UPPER_FIRST + i && placeRelic(h, i)) s.relicPlaced[i] = true;
			}
			if (s.senior == 1 && !s.soulCame && allRelics(h) && placeSoul(h, true)) s.soulCame = true;

			//11: the bounty board and its target
			int b = band(d);
			if (bandStart(d) && d < XianxiaHooks.UPPER_LAST && s.boardPlaced[b] < 0 && placeBoard(h, s, b)) {
				s.boardPlaced[b] = d + Random.IntRange(1, 2);
				s.bountyTitle[b] = Random.Int(TITLES.length);
			}
			if (s.boardPlaced[b] == d && !s.bountySpawned[b] && placeBounty(h, s, b)) s.bountySpawned[b] = true;

			//12: the envoys' offer on a band's first floor
			if (bandStart(d) && s.territory[b] == -1) {
				s.territory[b] = -2;
				Game.runOnRenderThread(() -> offerTerritory(h, s, b));
			}

			//13: the omens of the heart demon
			int f = d - (XianxiaHooks.UPPER_LAST - 3);
			if (f >= 0 && f < 3 && !s.fragmentPlaced[f] && placeFragment(h, f)) s.fragmentPlaced[f] = true;
		}

		//12: keep the truce and the zeal on this band's monsters
		int chosen = s.territory[band(d)];
		if (chosen >= 0) {
			Faction friend = Faction.values()[chosen];
			Faction foe = opposite(friend);
			for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
				if (!(m instanceof UpperMob) || m instanceof UpperBoss || m.alignment != Char.Alignment.ENEMY) continue;
				Faction mf = ((UpperMob) m).faction();
				if (mf == friend && m.buff(Truce.class) == null && m.buff(Provoked.class) == null) {
					Buff.affect(m, Truce.class);
					m.state = m.PASSIVE;
				} else if (mf == foe && m.buff(Zeal.class) == null) {
					Buff.affect(m, Zeal.class);
				}
			}
		}
	}

	static boolean force(Hero h, int kind) {
		State s = state(h);
		switch (kind) {
			case SENIOR: return placeSoul(h, false);
			case BOARD: {
				int b = band(Math.max(Dungeon.depth, XianxiaHooks.UPPER_FIRST));
				if (!placeBoard(h, s, b)) return false;
				s.boardPlaced[b] = Dungeon.depth;
				s.bountySpawned[b] = false;
				s.bountyDone[b] = false;
				s.bountyTitle[b] = Random.Int(TITLES.length);
				return true;
			}
			case ENVOYS: {
				int b = band(Math.max(Dungeon.depth, XianxiaHooks.UPPER_FIRST));
				Game.runOnRenderThread(() -> offerTerritory(h, s, b));
				return true;
			}
			default: {
				for (int f = 0; f < 3; f++) {
					if ((s.omens & (1 << f)) == 0) return placeFragment(h, f);
				}
				return true;
			}
		}
	}

	/** XianxiaHooks.onEnemyDeath */
	public static void onEnemyDeath(Mob mob) {
		Hero h = Dungeon.hero;
		if (h == null) return;
		State s = h.buff(State.class);
		if (s == null) return;
		if (mob.buff(RelicCarrier.class) != null) {
			LowerEvents.drop(new SeniorRelic().kind(0), mob.pos);
		}
		if (mob instanceof SeniorKiller) {
			s.killerSlain = true;
			LowerEvents.drop(new SeniorRelic().kind(2), mob.pos);
			GLog.w(Messages.get(UpperQuests.class, "killer_slain"));
		}
		Bounty bounty = mob.buff(Bounty.class);
		if (bounty != null) {
			int b = band(Dungeon.depth);
			s.bountyDone[b] = true;
			GLog.p(Messages.get(UpperQuests.class, "bounty_done", title(bounty.title)));
			new Gold(bountyGold()).doPickUp(h, h.pos);
			for (Faction f : Faction.values()) FactionShops.gain(h, f, 20);
			if (Random.Int(4) == 0) LowerEvents.drop(DaoLoot.method(DaoLoot.maxGrade(Dungeon.depth)), mob.pos);
		}
		if (mob instanceof UpperBoss && UpperMobs.bossFor(Dungeon.depth) == mob.getClass()) {
			int b = band(Dungeon.depth);
			if (s.territory[b] >= 0 && !s.territoryPaid[b]) {
				s.territoryPaid[b] = true;
				Faction f = Faction.values()[s.territory[b]];
				Sects.Sect sect = Sects.memberOf(h);
				int gain = sect != null && sect.faction == f ? 150 : 100;
				GLog.p(Messages.get(UpperQuests.class, "territory_won", FactionShops.title(f)));
				FactionShops.gain(h, f, gain);
				LowerEvents.drop(Treasure.random(Dungeon.depth, 1), mob.pos);
			}
		}
		if (mob instanceof OmenShade) {
			s.omens |= 1 << ((OmenShade) mob).fragment;
			GLog.n(Messages.get(OmenFragment.class, "broken"));
		}
	}

	static int bountyGold() {
		return 200 + 20 * Dungeon.depth;
	}

	static String title(int t) {
		return Messages.get(UpperQuests.class, "title_" + TITLES[Math.max(0, Math.min(TITLES.length - 1, t))]);
	}

	static Faction opposite(Faction f) {
		return f == Faction.ORTHODOX ? Faction.DEMONIC : Faction.ORTHODOX;
	}

	// ===================== 10. the senior's remnant soul =====================

	static boolean allRelics(Hero h) {
		boolean[] have = new boolean[3];
		for (Item it : h.belongings.backpack.items) {
			if (it instanceof SeniorRelic) have[((SeniorRelic) it).kind] = true;
		}
		return have[0] && have[1] && have[2];
	}

	static boolean placeSoul(Hero h, boolean came) {
		int c;
		if (came) {
			c = -1;
			for (int n : com.watabou.utils.PathFinder.NEIGHBOURS8) if (LowerEvents.free(h.pos + n)) { c = h.pos + n; break; }
		} else {
			c = LowerEvents.spot(h, 1);
		}
		if (c < 0) return false;
		SeniorSoul soul = new SeniorSoul();
		soul.pos = c;
		GameScene.add(soul);
		GLog.w(Messages.get(UpperQuests.class, came ? "soul_came" : "soul_hint"));
		return true;
	}

	static boolean placeRelic(Hero h, int i) {
		switch (i) {
			case 0: {
				ArrayList<Mob> carriers = new ArrayList<>();
				for (Mob m : Dungeon.level.mobs) {
					if (m instanceof UpperMob && !(m instanceof UpperBoss) && m.alignment == Char.Alignment.ENEMY) carriers.add(m);
				}
				if (carriers.isEmpty()) return false;
				Buff.affect(Random.element(carriers), RelicCarrier.class);
				return true;
			}
			case 1: {
				int c = LowerEvents.spot(h, 0);
				if (c < 0) return false;
				Dungeon.level.drop(new SeniorRelic().kind(1), c);
				return true;
			}
			default: {
				int c = LowerEvents.spot(h, 1);
				if (c < 0) return false;
				SeniorKiller k = new SeniorKiller();
				k.pos = c;
				GameScene.add(k);
				return true;
			}
		}
	}

	public static class SeniorSoul extends GimmickRooms.Fixture {
		{ spriteClass = NpcSprites.Echo.class; }
		@Override public int tintColor() { return 0xA0D0FF; }
		@Override public float tintScale() { return 1f; }

		@Override
		public boolean interact(Char c) {
			if (c != Dungeon.hero) return true;
			final Hero h = (Hero) c;
			final State s = state(h);
			if (s.senior == 0) {
				s.senior = 1;
				Game.runOnRenderThread(() -> GameScene.show(new WndOptions(sprite(), Messages.titleCase(name()),
						Messages.get(SeniorSoul.class, "ask"), Messages.get(SeniorSoul.class, "ok"))));
			} else if (s.senior == 1 && allRelics(h)) {
				s.senior = 2;
				for (Item it : h.belongings.backpack.items.toArray(new Item[0])) {
					if (it instanceof SeniorRelic) it.detachAll(h.belongings.backpack);
				}
				String text = Messages.get(SeniorSoul.class, "done");
				if (s.killerSlain) text = Messages.get(SeniorSoul.class, "brother") + "\n\n" + text;
				text += "\n\n" + Messages.get(SeniorSoul.class, "tip_" + nextBoss());
				final String shown = text;
				Game.runOnRenderThread(() -> GameScene.show(new WndOptions(sprite(), Messages.titleCase(name()), shown,
						Messages.get(SeniorSoul.class, "ok"))));
				Sects.give(h, Treasure.random(Dungeon.depth, 3));
				Encounters.vanish(this);
			} else if (s.senior == 1) {
				GLog.i(Messages.get(SeniorSoul.class, "waiting"));
			} else {
				Encounters.vanish(this);
			}
			return true;
		}

		static int nextBoss() {
			for (int d = Dungeon.depth; d <= XianxiaHooks.UPPER_LAST; d++) if (UpperMobs.bossFor(d) != null) return d;
			return XianxiaHooks.UPPER_LAST;
		}
	}

	public static class SeniorRelic extends Item {
		{ unique = true; }
		public int kind = 0;
		public SeniorRelic kind(int k) { kind = k; return this; }
		@Override public int image() { return ItemSpriteSheet.TREASURES + (kind == 0 ? 1 : kind == 1 ? 3 : 0); }
		@Override public boolean isUpgradable() { return false; }
		@Override public boolean isIdentified() { return true; }
		@Override public ItemSprite.Glowing glowing() { return new ItemSprite.Glowing(0xA0D0FF, 2f); }
		@Override public String name() { return Messages.get(this, "name_" + kind); }
		@Override public String desc() { return Messages.get(this, "desc_" + kind) + "\n\n" + Messages.get(this, "desc"); }

		@Override
		public boolean doPickUp(Hero hero, int pos) {
			boolean ok = super.doPickUp(hero, pos);
			if (ok) {
				State s = state(hero);
				if (!s.relicFound[kind]) {
					s.relicFound[kind] = true;
					GLog.p(Messages.get(SeniorRelic.class, "found", name()));
				}
			}
			return ok;
		}

		@Override public void storeInBundle(Bundle b) { super.storeInBundle(b); b.put("kind", kind); }
		@Override public void restoreFromBundle(Bundle b) { super.restoreFromBundle(b); kind = b.getInt("kind"); }
	}

	/** the upper monster carrying the first relic */
	public static class RelicCarrier extends Buff {
		{ revivePersists = true; }
		@Override public boolean act() { spend(TICK * 1000); return true; }
	}

	/** the cultivator who killed the senior (his own martial brother) */
	public static class SeniorKiller extends SwordCultivator {
		{ properties.add(Char.Property.MINIBOSS); }
		@Override protected float hpFactor() { return 2.5f; }
		@Override protected float dmgFactor() { return 1.2f; }
		@Override public String name() { return Messages.get(SeniorKiller.class, "name"); }
		@Override public String description() { return Messages.get(SeniorKiller.class, "desc"); }
	}

	// ===================== 11. the heavenly court's bounty =====================

	static boolean placeBoard(Hero h, State s, int b) {
		int c = LowerEvents.spot(h, 1);
		if (c < 0) return false;
		BountyBoard board = new BountyBoard();
		board.band = b;
		board.pos = c;
		GameScene.add(board);
		GLog.i(Messages.get(UpperQuests.class, "board_hint"));
		return true;
	}

	static boolean placeBounty(Hero h, State s, int b) {
		int c = LowerEvents.spot(h, 1);
		if (c < 0) return false;
		ArrayList<Class<? extends Mob>> pool = UpperMobs.rotation(Math.max(Dungeon.depth, XianxiaHooks.UPPER_FIRST));
		Mob m = Reflection.newInstance(Random.element(pool));
		if (m == null) return false;
		m.pos = c;
		GameScene.add(m);
		Bounty bt = Buff.affect(m, Bounty.class);
		bt.title = s.bountyTitle[b];
		bt.boost(m);
		GLog.n(Messages.get(UpperQuests.class, "bounty_here", title(bt.title), m.name()));
		return true;
	}

	public static class BountyBoard extends GimmickRooms.Fixture {
		{ spriteClass = NpcSprites.LeyFlag.class; }
		public int band = 0;
		@Override public int tintColor() { return 0xFFE080; }
		@Override public float tintScale() { return 1f; }

		@Override
		public boolean interact(Char c) {
			if (c != Dungeon.hero) return true;
			State s = state((Hero) c);
			String text;
			if (s.bountyDone[band]) text = Messages.get(BountyBoard.class, "done");
			else text = Messages.get(BountyBoard.class, "notice", title(s.bountyTitle[band]), bountyGold());
			final String shown = text;
			Game.runOnRenderThread(() -> GameScene.show(new WndOptions(sprite(), Messages.titleCase(name()), shown,
					Messages.get(BountyBoard.class, "ok"))));
			return true;
		}

		@Override public void storeInBundle(Bundle b) { super.storeInBundle(b); b.put("band", band); }
		@Override public void restoreFromBundle(Bundle b) { super.restoreFromBundle(b); band = b.getInt("band"); }
	}

	/** a wanted monster: twice the health, harder blows and its faction's extra effect */
	public static class Bounty extends ChampionEnemy {
		{ color = 0xFFD040; rays = 6; }
		public int title = 0;
		private boolean boosted = false;

		void boost(Char host) {
			if (boosted) return;
			boosted = true;
			host.HT *= 2;
			host.HP = host.HT;
		}

		@Override public float meleeDamageFactor() { return 1.3f; }

		@Override
		public void onAttackProc(Char enemy) {
			if (!(target instanceof UpperMob) || Random.Int(4) != 0) return;
			switch (((UpperMob) target).faction()) {
				case ORTHODOX: Buff.prolong(enemy, Paralysis.class, 1f); break;
				case DEMONIC: Buff.affect(enemy, Bleeding.class).set(Math.max(3, target.HT / 20f)); break;
				default: Buff.prolong(enemy, Cripple.class, 3f); break;
			}
		}

		@Override public void fx(boolean on) { if (target.sprite != null) super.fx(on); }
		@Override public String name() { return Messages.get(Bounty.class, "name"); }
		@Override public String desc() { return Messages.get(Bounty.class, "desc", title(title)); }
		@Override public void storeInBundle(Bundle b) { super.storeInBundle(b); b.put("title", title); b.put("boosted", boosted); }
		@Override public void restoreFromBundle(Bundle b) { super.restoreFromBundle(b); title = b.getInt("title"); boosted = b.getBoolean("boosted"); }
	}

	// ===================== 12. the struggle for the immortal domain =====================

	static void offerTerritory(final Hero h, final State s, final int b) {
		GameScene.show(new WndOptions(Messages.get(UpperQuests.class, "envoys_title"), Messages.get(UpperQuests.class, "envoys"),
				Messages.get(UpperQuests.class, "side_orthodox"), Messages.get(UpperQuests.class, "side_demonic"),
				Messages.get(UpperQuests.class, "side_yao"), Messages.get(UpperQuests.class, "side_none")) {
			@Override protected void onSelect(int index) {
				if (index < 0 || index > 2) {
					s.territory[b] = -2;
					GLog.i(Messages.get(UpperQuests.class, "side_declined"));
					return;
				}
				Faction f = Faction.values()[index];
				s.territory[b] = index;
				s.territoryPaid[b] = false;
				GLog.p(Messages.get(UpperQuests.class, "side_taken", FactionShops.title(f), FactionShops.title(opposite(f))));
				Sects.Sect sect = Sects.memberOf(h);
				if (sect != null && opposite(sect.faction) == f && sect.faction != f) {
					FactionShops.State fs = FactionShops.state(h);
					fs.contrib[sect.faction.ordinal()] = Math.max(0, fs.contrib[sect.faction.ordinal()] - 50);
					GLog.n(Messages.get(UpperQuests.class, "side_sect_angry", sect.title()));
				}
			}
		});
	}

	/** a monster of the hero's side: it stands still until struck */
	public static class Truce extends Buff {
		@Override public boolean act() { spend(TICK * 1000); return true; }
	}

	/** a monster that was struck while under a truce */
	public static class Provoked extends Buff {
		@Override public boolean act() { spend(TICK * 1000); return true; }
	}

	/** UpperMob.damage: striking a monster under a truce ends it */
	public static void onStruck(Mob m) {
		Truce t = m.buff(Truce.class);
		if (t == null) return;
		t.detach();
		Buff.affect(m, Provoked.class);
		m.state = m.HUNTING;
		if (Dungeon.hero != null) m.aggro(Dungeon.hero);
	}

	/** a monster of the side the hero fights against: x1.2 */
	public static class Zeal extends ChampionEnemy {
		{ color = 0xFF6040; rays = 3; }
		@Override public float meleeDamageFactor() { return 1.2f; }
		@Override public float damageTakenFactor() { return 1f / 1.2f; }
		@Override public void fx(boolean on) { if (target.sprite != null) super.fx(on); }
		@Override public String name() { return Messages.get(Zeal.class, "name"); }
		@Override public String desc() { return Messages.get(Zeal.class, "desc"); }
	}

	// ===================== 13. the omens of the heart demon =====================

	/** HeartDemon.cooldown: +2 for a path whose omen is gone */
	public static int heartCooldown(int path) {
		Hero h = Dungeon.hero;
		State s = h == null ? null : h.buff(State.class);
		return s != null && (s.omens & (1 << path)) != 0 ? 2 : 0;
	}

	/** all three omens gone: the merged heart demon loses its quicker skills */
	public static boolean allOmens() {
		Hero h = Dungeon.hero;
		State s = h == null ? null : h.buff(State.class);
		return s != null && s.omens == 7;
	}

	static boolean placeFragment(Hero h, int f) {
		int c = LowerEvents.spot(h, 1);
		if (c < 0) return false;
		OmenFragment o = new OmenFragment();
		o.fragment = f;
		o.pos = c;
		GameScene.add(o);
		GLog.n(Messages.get(UpperQuests.class, "fragment_hint"));
		return true;
	}

	/** whether the past choice this fragment is made from was a good one */
	static boolean goodPast(Hero h, int f) {
		Encounters.State e = h.buff(Encounters.State.class);
		Sects.State st = h.buff(Sects.State.class);
		switch (f) {
			case 0: return e != null && e.beggarChoice == 1;
			case 1: return e == null || (!e.sageRobbed && !e.soulAbsorbed);
			default: return st == null || !st.betrayed;
		}
	}

	public static class OmenFragment extends GimmickRooms.Fixture {
		{ spriteClass = NpcSprites.Echo.class; }
		public int fragment = 0;
		@Override public int tintColor() { return 0x7020A0; }
		@Override public float tintStrength() { return 0.7f; }
		@Override public float tintScale() { return 1f; }

		@Override
		public boolean interact(Char c) {
			if (c != Dungeon.hero) return true;
			final Hero h = (Hero) c;
			final boolean good = goodPast(h, fragment);
			Game.runOnRenderThread(() -> GameScene.show(new WndOptions(sprite(), Messages.titleCase(name()),
					Messages.get(OmenFragment.class, "accuse_" + fragment) + "\n\n" + Messages.get(OmenFragment.class, good ? "can_talk" : "cannot_talk"),
					Messages.get(OmenFragment.class, "talk"), Messages.get(OmenFragment.class, "break"), Messages.get(OmenFragment.class, "leave")) {
				@Override protected boolean enabled(int index) { return index != 0 || good; }
				@Override protected void onSelect(int index) {
					if (index == 0) resolve(h);
					else if (index == 1) fight(h);
				}
			}));
			return true;
		}

		void resolve(Hero h) {
			state(h).omens |= 1 << fragment;
			GLog.p(Messages.get(OmenFragment.class, "resolved"));
			if (sprite != null) sprite.emitter().burst(Speck.factory(Speck.LIGHT), 10);
			Sample.INSTANCE.play(Assets.Sounds.CHARGEUP);
			Encounters.vanish(this);
		}

		void fight(Hero h) {
			OmenShade shade = new OmenShade();
			shade.copy(h);
			shade.fragment = fragment;
			shade.pos = pos;
			destroy();
			if (sprite != null) sprite.killAndErase();
			GameScene.add(shade);
			LowerEvents.say(shade, CharSprite.NEGATIVE, "rise");
		}

		@Override public void storeInBundle(Bundle b) { super.storeInBundle(b); b.put("fragment", fragment); }
		@Override public void restoreFromBundle(Bundle b) { super.restoreFromBundle(b); fragment = b.getInt("fragment"); }
	}

	/** a fragment broken by force: a shadow of the hero, without the mirror room's braziers */
	public static class OmenShade extends LowerEvents.MirrorDemon {
		{
			state = HUNTING;
		}
		public int fragment = 0;
		@Override public boolean shielded() { return false; }
		@Override public float tintStrength() { return 0.75f; }
		@Override public void rewards(int diff) { }
		@Override public String name() { return Messages.get(OmenShade.class, "name"); }
		@Override public String description() { return Messages.get(OmenShade.class, "desc"); }
		@Override public void storeInBundle(Bundle b) { super.storeInBundle(b); b.put("fragment", fragment); }
		@Override public void restoreFromBundle(Bundle b) { super.restoreFromBundle(b); fragment = b.getInt("fragment"); }
	}
}
