/*
 * Xianxia Dungeon, a mod of Shattered Pixel Dungeon (GPLv3).
 */

package com.shatteredpixel.shatteredpixeldungeon.xianxia.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.sprites.WandmakerSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.Art;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.ArtsBook;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.DaoBook;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.FactionShops;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.GimmickRooms;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.Injury;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.Lifespan;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.Lineage;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.Qi;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.Realm;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.SpiritRoot;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.items.DaoLoot;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.items.Elixir;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.items.Treasure;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

/**
 * 0.38 (owner): fortuitous encounters (기연), sections 5-8 of docs/owner/quest_design_draft.md.
 * <ul>
 * <li>동부 유적: a stele of a dead cultivator's cave abode; three trials in turn (offer half the qi, touch five element
 *   pillars in the generating order, beat the abode's guardian puppet), then the legacy (a manual one grade up, a treasure,
 *   gold) or, for demonic and ghost heroes, the remnant soul (a level's worth of exp, a third of the time an injury).</li>
 * <li>시험하는 노인: a starving old man asks for food (give, ignore, attack); 5..8 floors later he comes back as what he
 *   is: a master who gives a manual or fills an art, a shrug and a pill, or a duel (win: a treasure, demonic +30
 *   contribution; brought under a quarter of your health: he stops, one year of lifespan taken).</li>
 * <li>천재지보 출세: a thousand-year lingzhi guarded by a sleeping spirit beast; taking it wakes the beast and three rival
 *   cultivators arrive three turns later. Eaten: lifespan +10% or spirit root purity +0.1.</li>
 * <li>좌화한 고수: a seated sage's bones: keep vigil beside them 30 turns while the floor's monsters are drawn in (every art
 *   +15, method +40), pay respects (a pill), or rob them (a treasure; a grudge, damage taken +20% for 100 turns, except
 *   demonic heroes, who drink the dead man's qi, and ghost cultivators, who take two souls).</li>
 * </ul>
 * Each is rolled per run in {@link State} and placed out of sight the first time the hero reaches its floor ({@link #tick}).
 */
public class Encounters {

	public static final int ABODE = 0, BEGGAR = 1, BEGGAR_AGAIN = 2, HERB = 3, SAGE = 4;

	/** dev tools: put this encounter on the current floor at the next tick (-1 = off) */
	public static int forceHere = -1;

	// ===================== state =====================

	public static class State extends Buff {
		{ revivePersists = true; }
		public int abode1 = -1, abode2 = -1, beggar = -1, beggarAgain = -1, herb = -1, sage = -1;
		public boolean abode1Done, abode2Done, beggarDone, beggarAgainDone, herbDone, sageDone;
		/** what the hero did for the old man: 0 nothing yet, 1 fed him, 2 walked past, 3 struck him */
		public int beggarChoice = 0;
		/** 0.40: read by the heart demon's omens (UpperQuests) */
		public boolean sageRobbed, soulAbsorbed;
		@Override public boolean act() { spend(TICK * 1000); return true; }
		@Override public void storeInBundle(Bundle b) {
			super.storeInBundle(b);
			b.put("abode1", abode1); b.put("abode2", abode2); b.put("beggar", beggar); b.put("beggar_again", beggarAgain);
			b.put("herb", herb); b.put("sage", sage);
			b.put("abode1_done", abode1Done); b.put("abode2_done", abode2Done); b.put("beggar_done", beggarDone);
			b.put("beggar_again_done", beggarAgainDone); b.put("herb_done", herbDone); b.put("sage_done", sageDone);
			b.put("beggar_choice", beggarChoice);
			b.put("sage_robbed", sageRobbed); b.put("soul_absorbed", soulAbsorbed);
		}
		@Override public void restoreFromBundle(Bundle b) {
			super.restoreFromBundle(b);
			abode1 = b.getInt("abode1"); abode2 = b.getInt("abode2"); beggar = b.getInt("beggar");
			beggarAgain = b.getInt("beggar_again"); herb = b.getInt("herb"); sage = b.getInt("sage");
			abode1Done = b.getBoolean("abode1_done"); abode2Done = b.getBoolean("abode2_done"); beggarDone = b.getBoolean("beggar_done");
			beggarAgainDone = b.getBoolean("beggar_again_done"); herbDone = b.getBoolean("herb_done"); sageDone = b.getBoolean("sage_done");
			beggarChoice = b.getInt("beggar_choice");
			sageRobbed = b.getBoolean("sage_robbed"); soulAbsorbed = b.getBoolean("soul_absorbed");
		}
	}

	/** a floor in lo..hi that isn't a boss floor */
	private static int roll(int lo, int hi) {
		int d;
		do { d = Random.IntRange(lo, hi); } while (d % 5 == 0);
		return d;
	}

	public static State state(Hero h) {
		State s = h.buff(State.class);
		if (s == null) {
			s = Buff.affect(h, State.class);
			if (Random.Float() < 0.6f) s.abode1 = roll(3, 12);
			if (Random.Float() < 0.4f) s.abode2 = roll(13, 24);
			s.beggar = roll(4, 10);
			if (Random.Float() < 0.7f) s.herb = roll(11, 24);
			if (Random.Float() < 0.6f) s.sage = roll(2, 24);
		}
		return s;
	}

	/** XianxiaHooks.tick: place this floor's encounters the first time the hero is there */
	public static void tick(Hero h) {
		if (!h.heroClass.isXianxia()) return;
		if (Dungeon.branch != 0 || !(Dungeon.level instanceof RegularLevel) || Dungeon.bossLevel()) return;
		State s = state(h);
		int d = Dungeon.depth;
		if (forceHere >= 0) {
			int k = forceHere;
			if (place(k, h)) forceHere = -1;
			return;
		}
		if (d == s.abode1 && !s.abode1Done && place(ABODE, h)) s.abode1Done = true;
		if (d == s.abode2 && !s.abode2Done && place(ABODE, h)) s.abode2Done = true;
		if (d == s.beggar && !s.beggarDone && place(BEGGAR, h)) s.beggarDone = true;
		if (d == s.beggarAgain && !s.beggarAgainDone && s.beggarChoice > 0 && place(BEGGAR_AGAIN, h)) s.beggarAgainDone = true;
		if (d == s.herb && !s.herbDone && place(HERB, h)) s.herbDone = true;
		if (d == s.sage && !s.sageDone && place(SAGE, h)) s.sageDone = true;
	}

	/** places one encounter out of sight; false when the floor has no room for it (tried again next turn) */
	public static boolean place(int kind, Hero h) {
		switch (kind) {
			case ABODE: {
				int c = LowerEvents.spot(h, 2);
				if (c < 0) return false;
				AbodeStele st = new AbodeStele();
				st.pos = c;
				GameScene.add(st);
				GLog.w(Messages.get(Encounters.class, "abode_hint"));
				return true;
			}
			case BEGGAR: case BEGGAR_AGAIN: {
				int c = LowerEvents.spot(h, 1);
				if (c < 0) return false;
				Mob m;
				if (kind == BEGGAR) m = new Beggar();
				else {
					int choice = state(h).beggarChoice;
					if (choice == 0) choice = 1; //dev tools: as if fed
					m = choice == 1 ? new HiddenMaster() : choice == 2 ? new Shrugger() : new Duelist();
				}
				m.pos = c;
				GameScene.add(m);
				if (m instanceof Duelist) {
					GLog.n(Messages.get(Encounters.class, "beggar_debt"));
				} else {
					GLog.i(Messages.get(Encounters.class, "beggar_hint"));
				}
				return true;
			}
			case HERB: {
				int c = LowerEvents.spot(h, 1);
				if (c < 0) return false;
				Dungeon.level.drop(new ThousandLingzhi(), c);
				int g = -1;
				for (int n : PathFinder.NEIGHBOURS8) if (LowerEvents.free(c + n)) { g = c + n; break; }
				if (g >= 0) {
					HerbGuardian beast = new HerbGuardian();
					beast.pos = g;
					beast.state = beast.SLEEPING;
					GameScene.add(beast);
				}
				GLog.w(Messages.get(Encounters.class, "herb_hint"));
				return true;
			}
			case SAGE: {
				int c = LowerEvents.spot(h, 1);
				if (c < 0) return false;
				SeatedSage s = new SeatedSage();
				s.pos = c;
				GameScene.add(s);
				GLog.i(Messages.get(Encounters.class, "sage_hint"));
				return true;
			}
		}
		return true;
	}

	// ===================== helpers =====================

	static Hero hero() {
		return Dungeon.hero;
	}

	static int realm(Hero h) {
		return Realm.of(h.lvl).ordinal();
	}

	static void give(Hero h, Item it, int cell) {
		if (it == null) return;
		if (!it.doPickUp(h, h.pos)) LowerEvents.drop(it, cell);
		else GLog.i(Messages.capitalize(Messages.get(h, "you_now_have", it.name())));
	}

	static void vanish(Mob m) {
		if (m.sprite != null) {
			m.sprite.emitter().burst(Speck.factory(Speck.LIGHT), 8);
			m.sprite.killAndErase();
		}
		m.destroy();
	}

	/** 0.43.1: windows are built on the render thread too (text can't be measured from the actor thread) */
	interface WndMaker { WndOptions make(); }

	static void show(final WndMaker maker) {
		Game.runOnRenderThread(() -> GameScene.show(maker.make()));
	}

	static WndOptions options(Mob m, String text, String... opts) {
		return new WndOptions(m.sprite(), Messages.titleCase(m.name()), text, opts);
	}

	/** a manual one grade above the hero's realm (lower methods stop at grade 3) */
	static Item legacyManual(Hero h) {
		return DaoLoot.method(Math.min(3, realm(h) + 1));
	}

	/** tinted sprites for the encounters' people and things */
	public static class OldManSprite extends WandmakerSprite {
		@Override public void link(Char ch) { super.link(ch); UpperSprites.apply(this, ch, true); }
		@Override public void resetColor() { super.resetColor(); if (ch != null) UpperSprites.apply(this, ch, false); }
	}

	/** the old man has no attack frames of his own: the duelist strikes with his run frames */
	public static class DuelSprite extends OldManSprite {
		public DuelSprite() {
			super();
			attack = run.clone();
			attack.looped = false;
		}
	}

	public static class PillarSprite extends NpcSprites.BaguaPillar {
		@Override public void link(Char ch) { super.link(ch); resetColor(); }
		@Override public void resetColor() { super.resetColor(); if (ch != null) UpperSprites.apply(this, ch, false); }
	}

	public static class PuppetSprite extends NpcSprites.LeyGolem {
		@Override public void link(Char ch) { super.link(ch); resetColor(); }
		@Override public void resetColor() { super.resetColor(); if (ch != null) UpperSprites.apply(this, ch, false); }
	}

	public static class GuardianSprite extends NpcSprites.IronBear {
		@Override public void link(Char ch) { super.link(ch); resetColor(); }
		@Override public void resetColor() { super.resetColor(); if (ch != null) UpperSprites.apply(this, ch, false); }
	}

	// ===================== 5. the cave abode (동부 유적) =====================

	static final SpiritRoot.Element[] GENERATING = {SpiritRoot.Element.WOOD, SpiritRoot.Element.FIRE,
			SpiritRoot.Element.EARTH, SpiritRoot.Element.METAL, SpiritRoot.Element.WATER};
	static final int[][] PILLAR_AT = {{-2, -1}, {2, -1}, {0, -2}, {-1, 2}, {1, 2}};

	static AbodeStele stele() {
		if (Dungeon.level == null) return null;
		for (Mob m : Dungeon.level.mobs) if (m instanceof AbodeStele) return (AbodeStele) m;
		return null;
	}

	public static class AbodeStele extends GimmickRooms.Fixture {
		{ spriteClass = UpperSprites.Statue.class; }
		/** 0 offer qi, 1 pillars, 2 the puppet, 3 the legacy waits, 4 done */
		public int stage = 0;
		public int next = 0;
		@Override public int tintColor() { return 0x8090A0; }
		@Override public float tintScale() { return 1f; }

		@Override
		public boolean interact(Char c) {
			if (c != hero()) return true;
			final Hero h = (Hero) c;
			switch (stage) {
				case 0:
					show(() -> new WndOptions(sprite(), Messages.titleCase(name()), Messages.get(AbodeStele.class, "intro"),
							Messages.get(AbodeStele.class, "offer"), Messages.get(AbodeStele.class, "leave")) {
						@Override protected void onSelect(int index) {
							if (index == 0) offerQi(h);
						}
					});
					break;
				case 1: GLog.i(Messages.get(AbodeStele.class, "pillars_hint")); break;
				case 2: GLog.i(Messages.get(AbodeStele.class, "puppet_hint")); break;
				case 3: legacy(h); break;
				default: GLog.i(Messages.get(AbodeStele.class, "empty")); break;
			}
			return true;
		}

		void offerQi(Hero h) {
			Qi q = Qi.get(h);
			int need = q == null ? 0 : Math.max(1, q.max() / 2);
			if (q == null || q.current() < need) {
				GLog.w(Messages.get(AbodeStele.class, "no_qi", need));
				return;
			}
			q.pay(need);
			stage = 1;
			next = 0;
			GLog.p(Messages.get(AbodeStele.class, "pass_1"));
			Sample.INSTANCE.play(Assets.Sounds.CHARGEUP);
			int w = Dungeon.level.width();
			ArrayList<SpiritRoot.Element> order = new ArrayList<>();
			for (SpiritRoot.Element e : GENERATING) order.add(e);
			Random.shuffle(order);
			for (int i = 0; i < PILLAR_AT.length; i++) {
				int cell = pos + PILLAR_AT[i][0] + PILLAR_AT[i][1] * w;
				if (Actor.findChar(cell) != null || Dungeon.level.solid[cell]) {
					for (int n : PathFinder.NEIGHBOURS8) {
						if (LowerEvents.free(pos + n)) { cell = pos + n; break; }
					}
				}
				ElementPillar p = new ElementPillar();
				p.element = order.get(i);
				p.pos = cell;
				GameScene.add(p);
			}
			GLog.i(Messages.get(AbodeStele.class, "pillars_hint"));
		}

		void touched(ElementPillar p, Hero h) {
			if (stage != 1 || p.lit) return;
			if (p.element == GENERATING[next]) {
				p.lit = true;
				if (p.sprite != null) { p.sprite.resetColor(); p.sprite.emitter().burst(Speck.factory(Speck.LIGHT), 6); }
				next++;
				Sample.INSTANCE.play(Assets.Sounds.SHATTER);
				if (next >= GENERATING.length) {
					stage = 2;
					GLog.p(Messages.get(AbodeStele.class, "pass_2"));
					for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) if (m instanceof ElementPillar) vanish(m);
					int cell = -1;
					for (int n : PathFinder.NEIGHBOURS8) if (LowerEvents.free(pos + n)) { cell = pos + n; break; }
					if (cell < 0) cell = Dungeon.level.randomRespawnCell(this);
					AbodePuppet pup = new AbodePuppet();
					pup.pos = cell;
					pup.state = pup.HUNTING;
					GameScene.add(pup);
					GLog.n(Messages.get(AbodeStele.class, "puppet_wakes"));
				}
			} else {
				next = 0;
				for (Mob m : Dungeon.level.mobs) {
					if (m instanceof ElementPillar && ((ElementPillar) m).lit) {
						((ElementPillar) m).lit = false;
						if (m.sprite != null) m.sprite.resetColor();
					}
				}
				GameScene.add(Blob.seed(h.pos, 100, ToxicGas.class));
				GLog.n(Messages.get(AbodeStele.class, "wrong"));
			}
		}

		void legacy(final Hero h) {
			boolean dark = h.heroClass == HeroClass.DEMONIC || h.heroClass == HeroClass.GHOST;
			if (!dark) {
				takeLegacy(h);
				return;
			}
			show(() -> new WndOptions(sprite(), Messages.titleCase(name()), Messages.get(AbodeStele.class, "dark_choice"),
					Messages.get(AbodeStele.class, "take_legacy"), Messages.get(AbodeStele.class, "absorb")) {
				@Override protected void onSelect(int index) {
					if (index == 0) takeLegacy(h);
					else if (index == 1) absorb(h);
				}
			});
		}

		void takeLegacy(Hero h) {
			stage = 4;
			GLog.p(Messages.get(AbodeStele.class, "pass_3"));
			give(h, legacyManual(h), pos);
			give(h, Treasure.random(Dungeon.depth, 1), pos);
			new Gold(30 + 15 * Dungeon.depth).doPickUp(h, h.pos);
			if (sprite != null) sprite.emitter().burst(Speck.factory(Speck.LIGHT), 10);
		}

		void absorb(Hero h) {
			stage = 4;
			state(h).soulAbsorbed = true;
			GLog.p(Messages.get(AbodeStele.class, "absorbed"));
			h.earnExp(h.maxExp(), AbodeStele.class);
			if (Random.Int(3) == 0) {
				Buff.affect(h, Injury.class, Injury.DURATION);
				GLog.n(Messages.get(AbodeStele.class, "heart_demon"));
			}
			if (sprite != null) sprite.emitter().burst(Speck.factory(Speck.SMOKE), 10);
		}

		@Override public void storeInBundle(Bundle b) { super.storeInBundle(b); b.put("stage", stage); b.put("next", next); }
		@Override public void restoreFromBundle(Bundle b) { super.restoreFromBundle(b); stage = b.getInt("stage"); next = b.getInt("next"); }
	}

	public static class ElementPillar extends GimmickRooms.Fixture {
		{ spriteClass = PillarSprite.class; }
		public SpiritRoot.Element element = SpiritRoot.Element.WOOD;
		public boolean lit = false;
		@Override public int tintColor() { return lit ? 0xFFFFC0 : colour(element); }
		@Override public float tintStrength() { return lit ? 0.3f : 0.6f; }
		@Override public String name() { return Messages.get(ElementPillar.class, "name", element.title()); }

		static int colour(SpiritRoot.Element e) {
			switch (e) {
				case WOOD: return 0x40C060;
				case FIRE: return 0xFF5020;
				case EARTH: return 0xC09040;
				case METAL: return 0xE8E8F0;
				default: return 0x3060C0;
			}
		}

		@Override
		public boolean interact(Char c) {
			if (c != hero()) return true;
			AbodeStele st = stele();
			if (st != null) st.touched(this, (Hero) c);
			return true;
		}

		@Override public void storeInBundle(Bundle b) { super.storeInBundle(b); b.put("element", element.name()); b.put("lit", lit); }
		@Override public void restoreFromBundle(Bundle b) {
			super.restoreFromBundle(b);
			element = SpiritRoot.Element.valueOf(b.getString("element"));
			lit = b.getBoolean("lit");
		}
	}

	public static class AbodePuppet extends LowerMob {
		{
			spriteClass = PuppetSprite.class;
			properties.add(Char.Property.MINIBOSS);
			properties.add(Char.Property.INORGANIC);
		}
		@Override public int tintColor() { return 0xB08040; }
		@Override public float tintScale() { return 1.1f; }
		@Override protected float hpFactor() { return 3f; }
		@Override protected float dmgFactor() { return 1.25f; }
		@Override protected float armorFactor() { return 1.6f; }
		@Override protected float accFactor() { return 1.1f; }

		@Override
		public void die(Object cause) {
			super.die(cause);
			AbodeStele st = stele();
			if (st != null && st.stage == 2) {
				st.stage = 3;
				GLog.p(Messages.get(AbodeStele.class, "puppet_down"));
			}
		}
	}

	// ===================== 6. the testing old man (시험하는 노인) =====================

	public static class Beggar extends GimmickRooms.Fixture {
		{ spriteClass = OldManSprite.class; }
		@Override public int tintColor() { return 0x806848; }
		@Override public float tintStrength() { return 0.35f; }

		@Override
		public boolean interact(Char c) {
			if (c != hero()) return true;
			final Hero h = (Hero) c;
			final Item food = gift(h);
			show(() -> new WndOptions(sprite(), Messages.titleCase(name()), Messages.get(Beggar.class, "plea"),
					Messages.get(Beggar.class, "give"), Messages.get(Beggar.class, "ignore"), Messages.get(Beggar.class, "attack")) {
				@Override protected boolean enabled(int index) { return index != 0 || food != null; }
				@Override protected void onSelect(int index) {
					if (index < 0 || index > 2) return;
					State s = state(h);
					s.beggarChoice = index + 1;
					s.beggarAgain = Math.min(24, Dungeon.depth + Random.IntRange(5, 8));
					if (s.beggarAgain % 5 == 0) s.beggarAgain++;
					if (index == 0) {
						Item one = food.detach(h.belongings.backpack);
						if (one == null) one = food;
						if (h.heroClass == HeroClass.BUDDHIST) {
							Lineage.Karma k = h.buff(Lineage.Karma.class);
							if (k != null) k.karma = Math.max(0, k.karma - 5);
						}
						LowerEvents.say(Beggar.this, CharSprite.POSITIVE, "thanks");
						GLog.i(Messages.get(Beggar.class, "thanks_log", one.name()));
					} else if (index == 1) {
						LowerEvents.say(Beggar.this, CharSprite.NEUTRAL, "sigh");
						GLog.i(Messages.get(Beggar.class, "sigh"));
					} else {
						LowerEvents.say(Beggar.this, CharSprite.WARNING, "parried");
						GLog.n(Messages.get(Beggar.class, "parried_log"));
						Sample.INSTANCE.play(Assets.Sounds.HIT_PARRY);
					}
					vanish(Beggar.this);
				}
			});
			return true;
		}

		/** food first, else any pill */
		static Item gift(Hero h) {
			Item f = h.belongings.getItem(Food.class);
			if (f != null) return f;
			return h.belongings.getItem(Elixir.class);
		}
	}

	/** came back as what he is, for a hero who fed him */
	public static class HiddenMaster extends GimmickRooms.Fixture {
		{ spriteClass = OldManSprite.class; }
		@Override public int tintColor() { return 0xFFD870; }
		@Override public float tintStrength() { return 0.45f; }

		@Override
		public boolean interact(Char c) {
			if (c != hero()) return true;
			final Hero h = (Hero) c;
			show(() -> new WndOptions(sprite(), Messages.titleCase(name()), Messages.get(HiddenMaster.class, "reveal"),
					Messages.get(HiddenMaster.class, "manual"), Messages.get(HiddenMaster.class, "insight")) {
				@Override protected void onSelect(int index) {
					if (index == 0) {
						give(h, legacyManual(h), pos);
						farewell();
					} else if (index == 1) {
						pickArt(h);
					}
				}
			});
			return true;
		}

		void pickArt(final Hero h) {
			final ArtsBook book = ArtsBook.get(h);
			final Art[] arts = Art.values();
			String[] opts = new String[arts.length];
			for (int i = 0; i < arts.length; i++) {
				opts[i] = Messages.get(com.shatteredpixel.shatteredpixeldungeon.xianxia.items.Epiphany.class, "art_opt", arts[i].title(), Math.round(book.exp(arts[i])));
			}
			show(() -> new WndOptions(sprite(), Messages.titleCase(name()), Messages.get(HiddenMaster.class, "insight_prompt"), opts) {
				@Override protected boolean enabled(int index) { return book.exp(arts[index]) < Art.MAX_EXP; }
				@Override protected void onSelect(int index) {
					if (index < 0 || index >= arts.length) return;
					book.addExp(arts[index], Art.MAX_EXP);
					GLog.p(Messages.get(com.shatteredpixel.shatteredpixeldungeon.xianxia.items.Epiphany.class, "art_done", arts[index].title()));
					farewell();
				}
			});
		}

		void farewell() {
			LowerEvents.say(this, CharSprite.POSITIVE, "farewell");
			GLog.p(Messages.get(HiddenMaster.class, "farewell_log"));
			vanish(this);
		}
	}

	/** came back to a hero who walked past */
	public static class Shrugger extends GimmickRooms.Fixture {
		{ spriteClass = OldManSprite.class; }
		@Override public int tintColor() { return 0x806848; }
		@Override public float tintStrength() { return 0.35f; }

		@Override
		public boolean interact(Char c) {
			if (c != hero()) return true;
			Hero h = (Hero) c;
			GLog.i(Messages.get(Shrugger.class, "line"));
			give(h, Elixir.randomPill(), pos);
			vanish(this);
			return true;
		}
	}

	/** came back to collect from a hero who struck him: a duel he ends himself */
	public static class Duelist extends LowerMob {
		{
			spriteClass = DuelSprite.class;
			properties.add(Char.Property.MINIBOSS);
		}
		private boolean spared = false;
		@Override public int tintColor() { return 0xC04030; }
		@Override public float tintScale() { return 1f; }
		@Override protected float hpFactor() { return 2.5f; }
		@Override protected float dmgFactor() { return 1.2f; }
		@Override protected float accFactor() { return 1.3f; }
		@Override protected float defFactor() { return 1.3f; }

		public Duelist() {
			super();
			state = HUNTING;
		}

		@Override
		protected boolean act() {
			if (spared) {
				vanish(this);
				return true;
			}
			return super.act();
		}

		@Override
		public int attackProc(Char enemy, int damage) {
			damage = super.attackProc(enemy, damage);
			if (enemy == hero() && !spared && enemy.HP - damage < enemy.HT / 4) {
				damage = Math.max(0, enemy.HP - enemy.HT / 4);
				spared = true;
				LowerEvents.say(this, CharSprite.WARNING, "enough");
				GLog.n(Messages.get(Duelist.class, "spared"));
				Lifespan.burn((Hero) enemy, 1);
			}
			return damage;
		}

		@Override
		public void die(Object cause) {
			super.die(cause);
			Hero h = hero();
			if (h == null || spared) return;
			GLog.p(Messages.get(Duelist.class, "won"));
			LowerEvents.drop(Treasure.random(Dungeon.depth, 1), pos);
			if (FactionShops.of(h) == com.shatteredpixel.shatteredpixeldungeon.xianxia.mobs.UpperMob.Faction.DEMONIC) {
				FactionShops.gain(h, com.shatteredpixel.shatteredpixeldungeon.xianxia.mobs.UpperMob.Faction.DEMONIC, 30);
			}
		}

		@Override public void storeInBundle(Bundle b) { super.storeInBundle(b); b.put("spared", spared); }
		@Override public void restoreFromBundle(Bundle b) { super.restoreFromBundle(b); spared = b.getBoolean("spared"); }
	}

	// ===================== 7. the heavenly treasure (천재지보 출세) =====================

	public static class ThousandLingzhi extends Item {
		public static final String AC_EAT = "EAT";
		{
			image = ItemSpriteSheet.XIANXIA_HERBS + 1;
			defaultAction = AC_EAT;
			unique = true;
		}
		private boolean disturbed = false;

		@Override public int image() { return ItemSpriteSheet.XIANXIA_HERBS + 1; }
		@Override public boolean isUpgradable() { return false; }
		@Override public boolean isIdentified() { return true; }
		@Override public ItemSprite.Glowing glowing() { return new ItemSprite.Glowing(0xFFE080, 1f); }
		@Override public int value() { return 400; }

		@Override
		public ArrayList<String> actions(Hero hero) {
			ArrayList<String> a = super.actions(hero);
			a.add(AC_EAT);
			return a;
		}

		@Override
		public String actionName(String action, Hero hero) {
			if (AC_EAT.equals(action)) return Messages.get(this, "ac_eat");
			return super.actionName(action, hero);
		}

		@Override
		public boolean doPickUp(Hero hero, int pos) {
			boolean ok = super.doPickUp(hero, pos);
			if (ok && !disturbed) {
				disturbed = true;
				for (Mob m : Dungeon.level.mobs) {
					if (m instanceof HerbGuardian) {
						m.state = m.HUNTING;
						m.beckon(hero.pos);
						LowerEvents.say(m, CharSprite.WARNING, "roar");
					}
				}
				Buff.affect(hero, Rivals.class).left = 3;
				GLog.n(Messages.get(ThousandLingzhi.class, "taken"));
			}
			return ok;
		}

		@Override
		public void execute(final Hero hero, String action) {
			super.execute(hero, action);
			if (!AC_EAT.equals(action)) return;
			final Item self = this;
			GameScene.show(new WndOptions(new ItemSprite(this), Messages.titleCase(name()), Messages.get(this, "eat_prompt"),
					Messages.get(this, "eat_life"), Messages.get(this, "eat_root")) {
				@Override protected void onSelect(int index) {
					if (index < 0 || index > 1) return;
					self.detach(hero.belongings.backpack);
					if (index == 0) {
						Lifespan.addShare(hero, 0.10f);
					} else {
						SpiritRoot r = hero.buff(SpiritRoot.class);
						if (r != null) r.refine(0.1f);
						GLog.p(Messages.get(ThousandLingzhi.class, "root_done"));
					}
					hero.sprite.operate(hero.pos);
					Sample.INSTANCE.play(Assets.Sounds.EAT);
					hero.spendAndNext(1f);
				}
			});
		}

		@Override public void storeInBundle(Bundle b) { super.storeInBundle(b); b.put("disturbed", disturbed); }
		@Override public void restoreFromBundle(Bundle b) { super.restoreFromBundle(b); disturbed = b.getBoolean("disturbed"); }
	}

	public static class HerbGuardian extends LowerMob {
		{
			spriteClass = GuardianSprite.class;
			properties.add(Char.Property.MINIBOSS);
		}
		@Override public int tintColor() { return 0x50A050; }
		@Override public float tintScale() { return 1.15f; }
		@Override protected float hpFactor() { return 2.6f; }
		@Override protected float dmgFactor() { return 1.2f; }
		@Override protected float armorFactor() { return 1.4f; }
	}

	/** three turns after the lingzhi is taken, three rival cultivators come for it */
	public static class Rivals extends Buff {
		public int left = 3;
		@Override
		public boolean act() {
			if (--left > 0) {
				spend(TICK);
				return true;
			}
			Hero h = (Hero) target;
			ArrayList<Integer> cells = LowerEvents.candidates(h);
			Mob[] rivals = {new LowerMobs.SwordStraggler(), new LowerMobs.Hexer(), new LowerMobs.QiFox()};
			String[] lines = {"rival_orthodox", "rival_demonic", "rival_yao"};
			int n = 0;
			for (int i = 0; i < rivals.length && n < cells.size(); i++) {
				Mob m = rivals[i];
				m.pos = cells.get(n++);
				m.state = m.HUNTING;
				GameScene.add(m);
				m.beckon(h.pos);
				GLog.w(Messages.get(Encounters.class, lines[i]));
			}
			detach();
			return true;
		}
		@Override public void storeInBundle(Bundle b) { super.storeInBundle(b); b.put("left", left); }
		@Override public void restoreFromBundle(Bundle b) { super.restoreFromBundle(b); left = b.getInt("left"); }
	}

	// ===================== 8. the seated sage (좌화한 고수) =====================

	public static class SeatedSage extends GimmickRooms.Fixture {
		{ spriteClass = OldManSprite.class; }
		public boolean resolved = false;
		@Override public int tintColor() { return 0xD8D0B8; }
		@Override public float tintStrength() { return 0.7f; }

		@Override
		public boolean interact(Char c) {
			if (c != hero()) return true;
			final Hero h = (Hero) c;
			if (resolved || h.buff(Vigil.class) != null) {
				GLog.i(Messages.get(SeatedSage.class, "still"));
				return true;
			}
			show(() -> new WndOptions(sprite(), Messages.titleCase(name()), Messages.get(SeatedSage.class, "words"),
					Messages.get(SeatedSage.class, "vigil", Vigil.TURNS), Messages.get(SeatedSage.class, "bow"),
					Messages.get(SeatedSage.class, "rob")) {
				@Override protected void onSelect(int index) {
					if (index == 0) {
						Vigil v = Buff.affect(h, Vigil.class);
						v.sage = id();
						v.left = Vigil.TURNS;
						GLog.w(Messages.get(SeatedSage.class, "vigil_start"));
					} else if (index == 1) {
						resolved = true;
						give(h, Elixir.randomPill(), pos);
						GLog.i(Messages.get(SeatedSage.class, "bowed"));
					} else if (index == 2) {
						resolved = true;
						rob(h);
					}
				}
			});
			return true;
		}

		void rob(Hero h) {
			state(h).sageRobbed = true;
			give(h, Treasure.random(Dungeon.depth, 1), pos);
			if (h.heroClass == HeroClass.DEMONIC) {
				Qi q = Qi.get(h);
				if (q != null) q.refill();
				GLog.p(Messages.get(SeatedSage.class, "rob_demonic"));
			} else if (h.heroClass == HeroClass.GHOST) {
				Lineage.Souls s = h.buff(Lineage.Souls.class);
				if (s == null) s = Buff.affect(h, Lineage.Souls.class);
				s.souls = Math.min(Lineage.Souls.max(h), s.souls + 2);
				GLog.p(Messages.get(SeatedSage.class, "rob_ghost"));
			} else {
				Buff.affect(h, Grudge.class, Grudge.DURATION);
				GLog.n(Messages.get(SeatedSage.class, "rob_grudge"));
			}
		}

		void crumble() {
			resolved = true;
			LowerEvents.say(this, CharSprite.POSITIVE, "thanks");
			vanish(this);
		}

		@Override public void storeInBundle(Bundle b) { super.storeInBundle(b); b.put("resolved", resolved); }
		@Override public void restoreFromBundle(Bundle b) { super.restoreFromBundle(b); resolved = b.getBoolean("resolved"); }
	}

	/** the vigil beside the seated sage: stay next to the bones while the floor's monsters are drawn in */
	public static class Vigil extends Buff {
		public static final int TURNS = 30;
		{ type = buffType.POSITIVE; }
		public int sage = -1;
		public int left = TURNS;

		@Override
		public boolean act() {
			Hero h = (Hero) target;
			Actor a = Actor.findById(sage);
			if (!(a instanceof SeatedSage) || Dungeon.level.distance(h.pos, ((Char) a).pos) > 1) {
				GLog.w(Messages.get(Vigil.class, "broken"));
				detach();
				return true;
			}
			if (left % 6 == 0) {
				for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
					if (m.alignment == Char.Alignment.ENEMY && Dungeon.level.distance(m.pos, h.pos) <= 18) m.beckon(h.pos);
				}
			}
			if (--left <= 0) {
				ArtsBook book = ArtsBook.get(h);
				for (Art art : Art.values()) book.addExp(art, 15);
				DaoBook.get(h).addExp(40);
				GLog.p(Messages.get(Vigil.class, "done"));
				((SeatedSage) a).crumble();
				detach();
				return true;
			}
			spend(TICK);
			return true;
		}

		@Override public int icon() { return BuffIndicator.MIND_VISION; }
		@Override public void tintIcon(Image icon) { icon.hardlight(0xFFE0A0); }
		@Override public String iconTextDisplay() { return Integer.toString(left); }
		@Override public String desc() { return Messages.get(this, "desc", left); }
		@Override public void storeInBundle(Bundle b) { super.storeInBundle(b); b.put("sage", sage); b.put("left", left); }
		@Override public void restoreFromBundle(Bundle b) { super.restoreFromBundle(b); sage = b.getInt("sage"); left = b.getInt("left"); }
	}

	/** the robbed sage's grudge: damage taken +20% */
	public static class Grudge extends FlavourBuff {
		public static final float DURATION = 100f;
		public static final float TAKEN = 1.2f;
		{
			type = buffType.NEGATIVE;
			announced = true;
		}
		public static float mult(Hero h) {
			return h.buff(Grudge.class) != null ? TAKEN : 1f;
		}
		@Override public int icon() { return BuffIndicator.CORRUPT; }
		@Override public void tintIcon(Image icon) { icon.hardlight(0x8040A0); }
		@Override public float iconFadePercent() { return Math.max(0, (DURATION - visualcooldown()) / DURATION); }
		@Override public String desc() { return Messages.get(this, "desc") + "\n\n" + Messages.get(this, "turns", dispTurns()); }
	}
}
