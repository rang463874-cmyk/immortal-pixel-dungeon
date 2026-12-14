/*
 * Xianxia Dungeon, a mod of Shattered Pixel Dungeon (GPLv3).
 */

package com.shatteredpixel.shatteredpixeldungeon.xianxia;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChampionEnemy;
import com.shatteredpixel.shatteredpixeldungeon.xianxia.mobs.UpperMobs;
import com.watabou.utils.Reflection;
import java.util.ArrayList;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.levels.CityLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;

//Xianxia: the upper realm (상계), floors 27..42 (27..46 before 0.27), reached only by the ascension (상계 비승) on floor 26.
//The city's look and rooms (own art later) with the upper realm's own monsters and bosses (xianxia.mobs.UpperMobs);
//generation tables that are indexed by depth read XianxiaHooks.genDepth (21..24) here. CelestialMight is kept
//for mobs from 0.2 saves.
public class UpperRealmLevel extends CityLevel {

	{
		color1 = 0xd9c58a;
		color2 = 0xfff6d6;
	}

	private ArrayList<Class<? extends Mob>> upperToSpawn = new ArrayList<>();

	//the upper realm's own monsters (xianxia.mobs): orthodox cultivators, demonic cultivators, yao beasts
	@Override
	public Mob createMob() {
		if (upperToSpawn.isEmpty()) upperToSpawn = UpperMobs.rotation(Dungeon.depth);
		Mob m = Reflection.newInstance(upperToSpawn.remove(0));
		ChampionEnemy.rollForChampion(m);
		return m;
	}

	@Override
	protected void createMobs() {
		super.createMobs();
		UpperMobs.decorate(this, Dungeon.depth);
	}

	/** 0.25.0: the owner's white jade floors (tools/xianxiaart/make_upper_tiles.py); the rest is still the city's */
	@Override
	public String tilesTex() {
		return com.shatteredpixel.shatteredpixeldungeon.Assets.Environment.TILES_UPPER;
	}

	/** 0.25.3: the owner's spirit spring water */
	@Override
	public String waterTex() {
		return com.shatteredpixel.shatteredpixeldungeon.Assets.Environment.WATER_UPPER;
	}

	/** 0.25.3: the region decoration is the owner's tortoise stele here: no green flame on it */
	@Override
	public com.watabou.noosa.Group addWallVisuals() {
		//Level.addWallVisuals without CityLevel's flames on REGION_DECO
		if (wallVisuals == null || wallVisuals.parent == null) {
			wallVisuals = new com.watabou.noosa.Group();
		} else {
			wallVisuals.clear();
			wallVisuals.camera = null;
		}
		return wallVisuals;
	}

	/** 0.25.3: names/descriptions for the palace's water, stairs, statues and steles (the rest falls back to the city's) */
	@Override
	public String tileName(int tile) {
		String s = upperTileName(tile);
		return s != null ? s : super.tileName(tile);
	}

	@Override
	public String tileDesc(int tile) {
		String s = upperTileDesc(tile);
		return s != null ? s : super.tileDesc(tile);
	}

	/** shared with UpperBossLevel (0.26); null = the default line */
	public static String upperTileName(int tile) {
		switch (tile) {
			case Terrain.WATER: return Messages.get(UpperRealmLevel.class, "water_name");
			case Terrain.CHASM: return Messages.get(UpperRealmLevel.class, "chasm_name");
			case Terrain.REGION_DECO: case Terrain.REGION_DECO_ALT: return Messages.get(UpperRealmLevel.class, "region_deco_name");
			default: return null;
		}
	}

	public static String upperTileDesc(int tile) {
		switch (tile) {
			case Terrain.WATER: return Messages.get(UpperRealmLevel.class, "water_desc");
			case Terrain.CHASM: return Messages.get(UpperRealmLevel.class, "chasm_desc");
			case Terrain.ENTRANCE: case Terrain.ENTRANCE_SP: return Messages.get(UpperRealmLevel.class, "entrance_desc");
			case Terrain.EXIT: return Messages.get(UpperRealmLevel.class, sealedExit() ? "exit_sealed_desc" : "exit_desc");
			case Terrain.STATUE: return Messages.get(UpperRealmLevel.class, "statue_desc");
			case Terrain.STATUE_SP: return Messages.get(UpperRealmLevel.class, "statue_sp_desc");
			case Terrain.REGION_DECO: case Terrain.REGION_DECO_ALT: return Messages.get(UpperRealmLevel.class, "region_deco_desc");
			default: return null;
		}
	}

	/** 0.25.2: tiles_upper.png ground slot 23 (unused by vanilla): the exit stairs under a gold seal formation */
	public static final int SEALED_EXIT = 23;

	public static boolean sealedExit() {
		return (Dungeon.level instanceof UpperRealmLevel || Dungeon.level instanceof UpperBossLevel) && UpperMobs.bossAlive(Dungeon.level);
	}

	@Override
	protected int standardRooms(boolean forceMax) {
		return super.standardRooms(forceMax) + 1;
	}
}
