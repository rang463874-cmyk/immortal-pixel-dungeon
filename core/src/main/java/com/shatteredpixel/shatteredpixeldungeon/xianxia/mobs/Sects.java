/*
 * Xianxia Dungeon, a mod of Shattered Pixel Dungeon (GPLv3).
 */

package com.shatteredpixel.shatteredpixeldungeon.xianxia.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.DaoBook;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.FactionShops;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.GimmickRooms;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.Gongfa;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.items.Elixir;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.items.MethodManual;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.items.RecipeScroll;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.items.Treasure;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.mobs.UpperMob.Faction;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;

/**
 * 0.39 (owner): sect entry and sect missions, section 9 of docs/owner/quest_design_draft.md.
 * <p>
 * An outer-sect steward ({@link Envoy}) of the hero's lineage's sect waits on one of floors 2..4: 태청검종 (orthodox),
 * 대비선사 (Buddhist), 혈해마종 (demonic), 유명귀문 (ghost), 만요곡 (yao). Accepting his entry trial (slay {@link #TRIAL_KILLS}
 * monsters) makes the hero an outer disciple and sends a {@link SectToken} (옥패), from which missions are taken anywhere.
 * The wanderer belongs to no sect: a steward of a random faction offers it a guest elder's (객경) token at once, missions
 * pay 25% less and guests never rise in rank.
 * <p>
 * Ranks follow the faction's shop contribution ({@link FactionShops}): inner disciple at 100 (two pills of stipend on the
 * first floor after each boss), true disciple at 300 and 5 missions (one of the lineage's own methods), elder at 800 once
 * in the upper realm (the sect's guardian treasure, faction shop prices x0.75). Missions: HUNT (slay N), ESCORT (take a
 * {@link Junior} to this floor's down stairs), SUPPRESS (a rival sect's camp on the next floor: {@link CampLeader} and
 * followers), SEARCH (a lost senior on the next floor, half the time possessed by a heart demon). A demonic, ghost or yao
 * true disciple is offered to sell the sect's secrets: a treasure and two recipe scrolls, the rival's favour, expulsion
 * and the sect's pursuers.
 */
public class Sects {

	public static final int TRIAL_KILLS = 5;
	public static final int INNER = 100, TRUE = 300, TRUE_MISSIONS = 5, ELDER = 800;
	public static final float GUEST_MULT = 0.75f;
	public static final float ELDER_PRICE = 0.75f;
	private static final int[] STIPEND_DEPTHS = {6, 11, 16, 21, 27, 31, 35, 39};

	public static final int R_NONE = 0, R_OUTER = 1, R_INNER = 2, R_TRUE = 3, R_ELDER = 4;
	public static final int M_NONE = 0, M_HUNT = 1, M_ESCORT = 2, M_SUPPRESS = 3, M_SEARCH = 4;

	/** dev tools: put the steward on this floor now */
	public static boolean forceEnvoy = false;

	public enum Sect {
		TAIQING(Faction.ORTHODOX, 0xC8E0FF), GREAT_MERCY(Faction.ORTHODOX, 0xFFC860), BLOOD_SEA(Faction.DEMONIC, 0xC02030),
		NETHER_GATE(Faction.DEMONIC, 0x60C0A0), MYRIAD_YAO(Faction.YAO, 0x70C050);
		public final Faction faction;
		public final int colour;
		Sect(Faction f, int c) { faction = f; colour = c; }
		public String title() { return Messages.get(Sects.class, "sect_" + name().toLowerCase()); }
		public static Sect of(Faction f) {
			return f == Faction.ORTHODOX ? TAIQING : f == Faction.DEMONIC ? BLOOD_SEA : MYRIAD_YAO;
		}
	}

	/** the sect a hero's lineage belongs to (null for the wanderer, who can only be a guest) */
	public static Sect natural(Hero h) {
		switch (h.heroClass) {
			case ORTHODOX: return Sect.TAIQING;
			case BUDDHIST: return Sect.GREAT_MERCY;
			case DEMONIC: return Sect.BLOOD_SEA;
			case GHOST: return Sect.NETHER_GATE;
			case YAO: return Sect.MYRIAD_YAO;
			default: return null;
		}
	}

	// ===================== state =====================

	public static class State extends Buff {
		{ revivePersists = true; }
		public int envoyDepth = -1;
		public boolean envoyPlaced = false;
		public String sect = null;
		public boolean guest = false, betrayed = false, betrayOffered = false;
		public int rank = R_NONE;
		public int trialKills = -1; //-1: no trial running
		public int missions = 0;
		public int mType = M_NONE, mNeed, mProg, mReward, mDepth = -1, mSpawned = -1, mGiven = -1, mTarget = -1;
		public ArrayList<Integer> stipends = new ArrayList<>();

		public Sect sect() { return sect == null ? null : Sect.valueOf(sect); }

		@Override public boolean act() { spend(TICK * 1000); return true; }

		@Override public void storeInBundle(Bundle b) {
			super.storeInBundle(b);
			b.put("envoy_depth", envoyDepth); b.put("envoy_placed", envoyPlaced);
			if (sect != null) b.put("sect", sect);
			b.put("guest", guest); b.put("betrayed", betrayed); b.put("betray_offered", betrayOffered);
			b.put("rank", rank); b.put("trial_kills", trialKills); b.put("missions", missions);
			b.put("m_type", mType); b.put("m_need", mNeed); b.put("m_prog", mProg); b.put("m_reward", mReward);
			b.put("m_depth", mDepth); b.put("m_spawned", mSpawned); b.put("m_given", mGiven); b.put("m_target", mTarget);
			int[] st = new int[stipends.size()];
			for (int i = 0; i < st.length; i++) st[i] = stipends.get(i);
			b.put("stipends", st);
		}

		@Override public void restoreFromBundle(Bundle b) {
			super.restoreFromBundle(b);
			envoyDepth = b.getInt("envoy_depth"); envoyPlaced = b.getBoolean("envoy_placed");
			sect = b.contains("sect") ? b.getString("sect") : null;
			guest = b.getBoolean("guest"); betrayed = b.getBoolean("betrayed"); betrayOffered = b.getBoolean("betray_offered");
			rank = b.getInt("rank"); trialKills = b.getInt("trial_kills"); missions = b.getInt("missions");
			mType = b.getInt("m_type"); mNeed = b.getInt("m_need"); mProg = b.getInt("m_prog"); mReward = b.getInt("m_reward");
			mDepth = b.getInt("m_depth"); mSpawned = b.getInt("m_spawned"); mGiven = b.getInt("m_given"); mTarget = b.getInt("m_target");
			stipends.clear();
			if (b.contains("stipends")) for (int d : b.getIntArray("stipends")) stipends.add(d);
		}
	}

	public static State state(Hero h) {
		State s = h.buff(State.class);
		if (s == null) {
			s = Buff.affect(h, State.class);
			s.envoyDepth = Random.IntRange(2, 4);
		}
		return s;
	}

	/** a member (outer disciple or guest) of a sect */
	public static Sect memberOf(Hero h) {
		State s = h == null ? null : h.buff(State.class);
		return s == null || s.rank == R_NONE ? null : s.sect();
	}

	/** FactionShops.price: an elder buys at three quarters in its own faction's shops */
	public static float priceMult(Hero h, Faction shop) {
		State s = h == null ? null : h.buff(State.class);
		if (s == null || s.rank < R_ELDER || s.sect() == null) return 1f;
		return s.sect().faction == shop ? ELDER_PRICE : 1f;
	}

	static String rankTitle(State s) {
		if (s.guest) return Messages.get(Sects.class, "rank_guest");
		return Messages.get(Sects.class, "rank_" + s.rank);
	}

	// ===================== the turn hook =====================

	/** XianxiaHooks.tick */
	public static void tick(Hero h) {
		if (!h.heroClass.isXianxia()) return;
		State s = state(h);
		boolean regular = Dungeon.branch == 0 && Dungeon.level instanceof RegularLevel && !Dungeon.bossLevel();

		if (regular && (forceEnvoy || (!s.envoyPlaced && s.rank == R_NONE && !s.betrayed && Dungeon.depth >= s.envoyDepth))) {
			if (placeEnvoy(h, s)) {
				s.envoyPlaced = true;
				forceEnvoy = false;
			}
		}
		if (s.rank == R_NONE) return;

		promote(h, s);

		if (s.rank >= R_INNER && !s.guest && !s.stipends.contains(Dungeon.depth) && Dungeon.branch == 0) {
			for (int d : STIPEND_DEPTHS) {
				if (d == Dungeon.depth) {
					s.stipends.add(d);
					GLog.p(Messages.get(Sects.class, "stipend", s.sect().title()));
					give(h, Elixir.randomPill());
					give(h, Elixir.randomPill());
				}
			}
		}

		missionTick(h, s, regular);
	}

	static boolean placeEnvoy(Hero h, State s) {
		int c = LowerEvents.spot(h, 1);
		if (c < 0) return false;
		Envoy e = new Envoy();
		Sect sect = natural(h);
		if (sect == null) sect = Sect.of(Random.element(Faction.values()));
		e.sect = sect.name();
		e.pos = c;
		GameScene.add(e);
		GLog.i(Messages.get(Sects.class, "envoy_hint", sect.title()));
		return true;
	}

	static void promote(Hero h, State s) {
		if (s.guest || s.betrayed) return;
		int contrib = FactionShops.contribution(h, s.sect().faction);
		if (s.rank == R_OUTER && contrib >= INNER) {
			s.rank = R_INNER;
			GLog.p(Messages.get(Sects.class, "promote_inner"));
			Sample.INSTANCE.play(Assets.Sounds.LEVELUP);
		}
		if (s.rank == R_INNER && contrib >= TRUE && s.missions >= TRUE_MISSIONS) {
			s.rank = R_TRUE;
			GLog.p(Messages.get(Sects.class, "promote_true", s.sect().title()));
			Sample.INSTANCE.play(Assets.Sounds.LEVELUP);
			Item m = secretMethod(h);
			if (m != null) give(h, m);
			HeroClass c = h.heroClass;
			if (c == HeroClass.DEMONIC || c == HeroClass.GHOST || c == HeroClass.YAO) {
				s.betrayOffered = true;
				GLog.w(Messages.get(Sects.class, "betray_hint"));
			}
		}
		if (s.rank == R_TRUE && contrib >= ELDER && Dungeon.depth >= 27) {
			s.rank = R_ELDER;
			GLog.p(Messages.get(Sects.class, "promote_elder", s.sect().title()));
			Sample.INSTANCE.play(Assets.Sounds.LEVELUP);
			give(h, Treasure.random(Dungeon.depth, 2));
		}
	}

	/** the true disciple's reward: the lowest unknown method of the hero's own lineage */
	static Item secretMethod(Hero h) {
		DaoBook book = DaoBook.get(h);
		Gongfa best = null;
		for (Gongfa g : Gongfa.values()) {
			if (g.cls != h.heroClass || !g.raceOk(h) || book.knows(g)) continue;
			if (best == null || g.grade < best.grade) best = g;
		}
		return best == null ? Elixir.randomPill() : new MethodManual(best);
	}

	static void give(Hero h, Item it) {
		if (it == null) return;
		if (!it.doPickUp(h, h.pos)) LowerEvents.drop(it, h.pos);
		else GLog.i(Messages.capitalize(Messages.get(h, "you_now_have", it.name())));
	}

	/** XianxiaHooks.onEnemyDeath */
	public static void onEnemyDeath(Mob mob) {
		Hero h = Dungeon.hero;
		if (h == null || mob.alignment != Char.Alignment.ENEMY) return;
		State s = h.buff(State.class);
		if (s == null) return;
		if (s.trialKills >= 0 && s.rank == R_NONE) {
			s.trialKills++;
			if (s.trialKills >= TRIAL_KILLS) admit(h, s);
			else GLog.i(Messages.get(Sects.class, "trial_progress", s.trialKills, TRIAL_KILLS));
		}
		if (s.mType == M_HUNT && !(mob instanceof LowerEvents.Prop)) {
			s.mProg++;
			if (s.mProg >= s.mNeed) complete(h, s);
		}
		if (s.mType == M_SUPPRESS && mob instanceof CampLeader) complete(h, s);
		if (s.mType == M_SEARCH && mob instanceof PossessedSenior) {
			GLog.i(Messages.get(Sects.class, "senior_freed"));
			complete(h, s);
		}
	}

	static void admit(Hero h, State s) {
		s.trialKills = -1;
		s.rank = R_OUTER;
		GLog.p(Messages.get(Sects.class, "admitted", s.sect().title()));
		give(h, new SectToken());
	}

	// ===================== missions =====================

	static int nextDepth() {
		int d = Dungeon.depth + 1;
		if (d % 5 == 0 && d <= 25) d++;
		return d;
	}

	static void assign(Hero h, State s) {
		int d = Math.max(1, Dungeon.depth);
		s.mType = Dungeon.depth >= 27 ? Random.element(new Integer[]{M_HUNT, M_SUPPRESS, M_SEARCH}) : 1 + Random.Int(4);
		s.mProg = 0;
		s.mGiven = Dungeon.depth;
		s.mSpawned = -1;
		s.mTarget = -1;
		float r = 20 + 3 * d;
		switch (s.mType) {
			case M_HUNT: s.mNeed = 6 + d / 3; break;
			case M_ESCORT:
				s.mNeed = 1; r *= 1.3f; s.mDepth = Dungeon.depth;
				spawnJunior(h, s);
				break;
			case M_SUPPRESS: s.mNeed = 1; r *= 1.6f; s.mDepth = nextDepth(); break;
			default: s.mNeed = 1; r *= 1.2f; s.mDepth = nextDepth(); break;
		}
		if (s.guest) r *= GUEST_MULT;
		s.mReward = Math.round(r);
	}

	static void spawnJunior(Hero h, State s) {
		int cell = -1;
		for (int n : com.watabou.utils.PathFinder.NEIGHBOURS8) {
			if (LowerEvents.free(h.pos + n)) { cell = h.pos + n; break; }
		}
		if (cell < 0) {
			s.mType = M_HUNT;
			s.mNeed = 6 + Dungeon.depth / 3;
			return;
		}
		Junior j = new Junior();
		j.sect = s.sect().name();
		j.pos = cell;
		GameScene.add(j);
		s.mTarget = j.id();
	}

	static void missionTick(Hero h, State s, boolean regular) {
		switch (s.mType) {
			case M_ESCORT: {
				Actor a = Actor.findById(s.mTarget);
				if (Dungeon.depth != s.mDepth || Dungeon.branch != 0 || !(a instanceof Junior)) {
					if (a instanceof Junior) Encounters.vanish((Junior) a);
					fail(h, s);
					return;
				}
				Junior j = (Junior) a;
				if (Dungeon.level.distance(j.pos, Dungeon.level.exit()) <= 1) {
					LowerEvents.say(j, CharSprite.POSITIVE, "arrived");
					Encounters.vanish(j);
					complete(h, s);
				}
				break;
			}
			case M_SUPPRESS: case M_SEARCH:
				if (s.mSpawned >= 0) {
					if (Dungeon.depth > s.mSpawned && Dungeon.branch == 0) fail(h, s);
				} else if (Dungeon.depth >= s.mDepth && Dungeon.branch == 0) {
					if (!regular) {
						s.mDepth = Dungeon.depth + 1;
					} else if (s.mType == M_SUPPRESS ? spawnCamp(h, s) : spawnSenior(h, s)) {
						s.mSpawned = Dungeon.depth;
					}
				}
				break;
		}
	}

	static Faction rivalOf(Sect sect) {
		return sect.faction == Faction.DEMONIC ? Faction.ORTHODOX : Faction.DEMONIC;
	}

	static boolean spawnCamp(Hero h, State s) {
		int c = LowerEvents.spot(h, 2);
		if (c < 0) return false;
		CampLeader l = new CampLeader();
		l.setRival(rivalOf(s.sect()));
		l.pos = c;
		GameScene.add(l);
		int n = 0;
		for (int off : com.watabou.utils.PathFinder.NEIGHBOURS8) {
			if (n >= 2 + Dungeon.depth / 10) break;
			if (Random.Int(2) == 0 || !LowerEvents.free(c + off)) continue;
			LowerMobs.Bandit b = new LowerMobs.Bandit();
			b.pos = c + off;
			GameScene.add(b);
			n++;
		}
		GLog.w(Messages.get(Sects.class, "camp_hint", FactionShops.title(rivalOf(s.sect()))));
		return true;
	}

	static boolean spawnSenior(Hero h, State s) {
		int c = LowerEvents.spot(h, 1);
		if (c < 0) return false;
		LostSenior ls = new LostSenior();
		ls.sect = s.sect().name();
		ls.possessed = Random.Int(2) == 0;
		ls.pos = c;
		GameScene.add(ls);
		GLog.w(Messages.get(Sects.class, "search_hint"));
		return true;
	}

	static void complete(Hero h, State s) {
		int reward = s.mReward;
		boolean camp = s.mType == M_SUPPRESS;
		s.mType = M_NONE;
		s.mProg = 0;
		s.missions++;
		GLog.p(Messages.get(Sects.class, "mission_done", s.sect().title()));
		FactionShops.gain(h, s.sect().faction, reward);
		if (camp) give(h, Elixir.randomPill());
		promote(h, s);
	}

	static void fail(Hero h, State s) {
		s.mType = M_NONE;
		s.mProg = 0;
		GLog.n(Messages.get(Sects.class, "mission_failed"));
	}

	static String missionText(State s) {
		switch (s.mType) {
			case M_HUNT: return Messages.get(Sects.class, "m_hunt", s.mNeed, s.mProg, s.mReward);
			case M_ESCORT: return Messages.get(Sects.class, "m_escort", s.mReward);
			case M_SUPPRESS: return Messages.get(Sects.class, "m_suppress", s.mDepth, s.mReward);
			case M_SEARCH: return Messages.get(Sects.class, "m_search", s.mDepth, s.mReward);
			default: return Messages.get(Sects.class, "m_none");
		}
	}

	static String statusText(Hero h, State s) {
		Sect sect = s.sect();
		StringBuilder sb = new StringBuilder();
		sb.append(Messages.get(Sects.class, "status", sect.title(), rankTitle(s), FactionShops.contribution(h, sect.faction), s.missions));
		if (!s.guest) {
			String next = null;
			if (s.rank == R_OUTER) next = Messages.get(Sects.class, "next_inner", INNER);
			else if (s.rank == R_INNER) next = Messages.get(Sects.class, "next_true", TRUE, TRUE_MISSIONS);
			else if (s.rank == R_TRUE) next = Messages.get(Sects.class, "next_elder", ELDER);
			if (next != null) sb.append("\n").append(next);
		} else {
			sb.append("\n").append(Messages.get(Sects.class, "guest_note"));
		}
		sb.append("\n\n").append(missionText(s));
		return sb.toString();
	}

	/** the betrayal: sell the sect's secrets to its rival */
	static void betray(Hero h, State s) {
		Sect sect = s.sect();
		Faction to = rivalOf(sect);
		GLog.n(Messages.get(Sects.class, "betrayed", sect.title()));
		give(h, Treasure.random(Dungeon.depth, 2));
		give(h, RecipeScroll.random(-1));
		give(h, RecipeScroll.random(-1));
		FactionShops.gain(h, to, 150);
		s.betrayed = true;
		s.betrayOffered = false;
		s.rank = R_NONE;
		s.mType = M_NONE;
		FactionShops.State fs = FactionShops.state(h);
		fs.pursuer = sect.faction.ordinal();
		fs.pursuitLeft = FactionShops.PURSUIT_FLOORS + 2;
		fs.pursuedDepths.clear();
		fs.pursuedDepths.add(Dungeon.depth);
		Item tok = h.belongings.getItem(SectToken.class);
		if (tok != null) tok.detachAll(h.belongings.backpack);
	}

	// ===================== the jade token =====================

	public static class SectToken extends Item {
		public static final String AC_CALL = "CALL";
		{
			image = ItemSpriteSheet.SECT_TOKEN;
			defaultAction = AC_CALL;
			unique = true;
		}

		@Override public int image() { return ItemSpriteSheet.SECT_TOKEN; }
		@Override public boolean isUpgradable() { return false; }
		@Override public boolean isIdentified() { return true; }
		@Override public int value() { return 0; }

		@Override
		public ItemSprite.Glowing glowing() {
			Hero h = Dungeon.hero;
			Sect s = h == null ? null : memberOf(h);
			return s == null ? null : new ItemSprite.Glowing(s.colour, 2f);
		}

		@Override
		public String name() {
			Hero h = Dungeon.hero;
			Sect s = h == null ? null : memberOf(h);
			return s == null ? super.name() : Messages.get(this, "name_of", s.title());
		}

		@Override
		public ArrayList<String> actions(Hero hero) {
			ArrayList<String> a = super.actions(hero);
			a.add(AC_CALL);
			return a;
		}

		@Override
		public String actionName(String action, Hero hero) {
			if (AC_CALL.equals(action)) return Messages.get(this, "ac_call");
			return super.actionName(action, hero);
		}

		@Override
		public void execute(final Hero h, String action) {
			super.execute(h, action);
			if (!AC_CALL.equals(action)) return;
			final State s = state(h);
			if (s.rank == R_NONE || s.sect() == null) {
				GLog.w(Messages.get(this, "silent"));
				return;
			}
			ArrayList<String> opts = new ArrayList<>();
			final boolean taking = s.mType == M_NONE;
			final boolean canTake = taking && s.mGiven != Dungeon.depth && Dungeon.branch == 0 && Dungeon.level instanceof RegularLevel && !Dungeon.bossLevel();
			opts.add(taking ? Messages.get(this, "opt_take") : Messages.get(this, "opt_abandon"));
			if (s.betrayOffered) opts.add(Messages.get(this, "opt_betray"));
			opts.add(Messages.get(this, "opt_close"));
			GameScene.show(new WndOptions(new ItemSprite(this), Messages.titleCase(name()), statusText(h, s), opts.toArray(new String[0])) {
				@Override protected boolean enabled(int index) { return index != 0 || !taking || canTake; }
				@Override protected void onSelect(int index) {
					if (index == 0) {
						if (taking) {
							assign(h, s);
							GameScene.show(new WndOptions(new ItemSprite(SectToken.this), Messages.titleCase(name()),
									Messages.get(SectToken.class, "given_" + s.mType) + "\n\n" + missionText(s), Messages.get(SectToken.class, "opt_close")));
						} else {
							if (s.mType == M_ESCORT) {
								Actor a = Actor.findById(s.mTarget);
								if (a instanceof Junior) Encounters.vanish((Junior) a);
							}
							fail(h, s);
						}
					} else if (index == 1 && s.betrayOffered) {
						GameScene.show(new WndOptions(new ItemSprite(SectToken.this), Messages.titleCase(name()),
								Messages.get(SectToken.class, "betray_warn"), Messages.get(SectToken.class, "opt_betray"), Messages.get(SectToken.class, "opt_close")) {
							@Override protected void onSelect(int i) {
								if (i == 0) betray(h, s);
							}
						});
					}
				}
			});
		}
	}

	// ===================== people =====================

	/** the cultivator picture, tinted and scaled by the char's Tinted values */
	public static class CultivatorSprite extends NpcSprites.SwordCultivator {
		@Override public void link(Char ch) { super.link(ch); UpperSprites.apply(this, ch, true); }
		@Override public void resetColor() { super.resetColor(); if (ch != null) UpperSprites.apply(this, ch, false); }
	}

	/** the outer-sect steward (외문 집사): the entry trial */
	public static class Envoy extends GimmickRooms.Fixture {
		{ spriteClass = CultivatorSprite.class; }
		public String sect = Sect.TAIQING.name();
		Sect sect() { return Sect.valueOf(sect); }
		@Override public int tintColor() { return sect().colour; }
		@Override public float tintStrength() { return 0.45f; }
		@Override public float tintScale() { return 1f; }
		@Override public String name() { return Messages.get(Envoy.class, "name", sect().title()); }

		@Override
		public boolean interact(Char c) {
			if (c != Dungeon.hero) return true;
			final Hero h = (Hero) c;
			final State s = state(h);
			if (s.rank != R_NONE || s.trialKills >= 0) {
				Encounters.vanish(this);
				return true;
			}
			final boolean guest = natural(h) == null;
			String key = guest ? "greet_guest" : "greet_" + sect.toLowerCase();
			Game.runOnRenderThread(() -> GameScene.show(new WndOptions(sprite(), Messages.titleCase(name()),
					Messages.get(Envoy.class, key, sect().title()),
					Messages.get(Envoy.class, guest ? "accept_guest" : "accept"), Messages.get(Envoy.class, "decline")) {
				@Override protected void onSelect(int index) {
					if (index != 0) return;
					s.sect = sect;
					if (guest) {
						s.guest = true;
						s.rank = R_OUTER;
						GLog.p(Messages.get(Sects.class, "guest_admitted", sect().title()));
						give(h, new SectToken());
					} else {
						s.trialKills = 0;
						GLog.i(Messages.get(Envoy.class, "trial_start", TRIAL_KILLS));
					}
					Encounters.vanish(Envoy.this);
				}
			}));
			return true;
		}

		@Override public void storeInBundle(Bundle b) { super.storeInBundle(b); b.put("sect", sect); }
		@Override public void restoreFromBundle(Bundle b) { super.restoreFromBundle(b); sect = b.getString("sect"); }
	}

	/** the young disciple of an escort mission: follows the hero and doesn't fight */
	public static class Junior extends Mob implements UpperSprites.Tinted {
		{
			spriteClass = CultivatorSprite.class;
			alignment = Alignment.ALLY;
			state = WANDERING;
			HP = HT = 10 + 5 * Math.max(1, Dungeon.depth);
			defenseSkill = 5 + Math.max(1, Dungeon.depth);
			EXP = 0;
			maxLvl = -1;
		}
		public String sect = Sect.TAIQING.name();
		@Override public int tintColor() { return Sect.valueOf(sect).colour; }
		@Override public float tintStrength() { return 0.3f; }
		@Override public float tintScale() { return 0.8f; }

		@Override protected Char chooseEnemy() { return null; }

		@Override
		protected boolean act() {
			Hero h = Dungeon.hero;
			if (h != null && Dungeon.level.distance(pos, h.pos) <= 1) {
				spend(TICK);
				return true;
			}
			state = WANDERING;
			if (h != null) target = h.pos;
			return super.act();
		}

		@Override
		public void die(Object cause) {
			super.die(cause);
			Hero h = Dungeon.hero;
			State s = h == null ? null : h.buff(State.class);
			if (s != null && s.mType == M_ESCORT && s.mTarget == id()) {
				GLog.n(Messages.get(Junior.class, "fallen"));
				fail(h, s);
			}
		}

		@Override public void storeInBundle(Bundle b) { super.storeInBundle(b); b.put("sect", sect); }
		@Override public void restoreFromBundle(Bundle b) { super.restoreFromBundle(b); sect = b.getString("sect"); }
	}

	/** the rival sect's camp leader of a suppression mission */
	public static class CampLeader extends LowerMob {
		{
			spriteClass = NpcSprites.UpBloodCultivator.class;
			properties.add(Char.Property.MINIBOSS);
		}
		public Faction rival = Faction.DEMONIC;
		public void setRival(Faction f) {
			rival = f;
			spriteClass = f == Faction.DEMONIC ? NpcSprites.UpBloodCultivator.class : NpcSprites.OrthodoxPursuer.class;
		}
		@Override public int tintColor() { return 0xFFFFFF; }
		@Override public float tintStrength() { return 0f; }
		@Override public float tintScale() { return 1f; }
		@Override protected float hpFactor() { return 2.6f; }
		@Override protected float dmgFactor() { return 1.25f; }
		@Override protected float accFactor() { return 1.2f; }
		@Override protected float armorFactor() { return 1.3f; }
		@Override public String name() { return Messages.get(CampLeader.class, "name_" + rival.name().toLowerCase()); }

		@Override public void storeInBundle(Bundle b) { super.storeInBundle(b); b.put("rival", rival.name()); }
		@Override public void restoreFromBundle(Bundle b) { super.restoreFromBundle(b); setRival(Faction.valueOf(b.getString("rival"))); }
	}

	/** the lost senior of a search mission */
	public static class LostSenior extends GimmickRooms.Fixture {
		{ spriteClass = CultivatorSprite.class; }
		public String sect = Sect.TAIQING.name();
		public boolean possessed = false;
		@Override public int tintColor() { return Sect.valueOf(sect).colour; }
		@Override public float tintStrength() { return 0.35f; }
		@Override public float tintScale() { return 1f; }

		@Override
		public boolean interact(Char c) {
			if (c != Dungeon.hero) return true;
			Hero h = (Hero) c;
			State s = state(h);
			if (possessed) {
				LowerEvents.say(this, CharSprite.NEGATIVE, "possessed");
				GLog.n(Messages.get(LostSenior.class, "possessed_log"));
				PossessedSenior p = new PossessedSenior();
				p.pos = pos;
				destroy();
				if (sprite != null) sprite.killAndErase();
				GameScene.add(p);
				p.beckon(h.pos);
				return true;
			}
			LowerEvents.say(this, CharSprite.POSITIVE, "saved");
			GLog.p(Messages.get(LostSenior.class, "saved_log"));
			if (sprite != null) sprite.emitter().burst(Speck.factory(Speck.LIGHT), 6);
			Encounters.vanish(this);
			if (s.mType == M_SEARCH) complete(h, s);
			return true;
		}

		@Override public void storeInBundle(Bundle b) { super.storeInBundle(b); b.put("sect", sect); b.put("possessed", possessed); }
		@Override public void restoreFromBundle(Bundle b) { super.restoreFromBundle(b); sect = b.getString("sect"); possessed = b.getBoolean("possessed"); }
	}

	/** the senior taken by a heart demon: beating him sets him free */
	public static class PossessedSenior extends LowerMob {
		{
			spriteClass = CultivatorSprite.class;
			properties.add(Char.Property.MINIBOSS);
			properties.add(Char.Property.DEMONIC);
		}
		public PossessedSenior() {
			super();
			state = HUNTING;
		}
		@Override public int tintColor() { return 0x7020A0; }
		@Override public float tintStrength() { return 0.6f; }
		@Override public float tintScale() { return 1f; }
		@Override protected float hpFactor() { return 2.2f; }
		@Override protected float dmgFactor() { return 1.2f; }
		@Override protected float accFactor() { return 1.2f; }
	}
}
