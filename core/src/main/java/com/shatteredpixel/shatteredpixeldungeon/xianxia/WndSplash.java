/*
 * Xianxia Dungeon, a mod of Shattered Pixel Dungeon (GPLv3).
 */

package com.shatteredpixel.shatteredpixeldungeon.xianxia;

import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;

/**
 * 0.36.1 (owner): one of the owner's illustrations (an 800x450 splash) shown in a window with a title and a line,
 * used when the carp clan grows into its next form.
 */
public class WndSplash extends Window {

	private static final int WIDTH_P = 130, WIDTH_L = 220;

	public WndSplash(String asset, String title, String text) {
		super();
		int width = PixelScene.landscape() ? WIDTH_L : WIDTH_P;
		float y = 0;
		try {
			Image pic = new Image(asset);
			pic.scale.set(width / pic.width);
			pic.x = 0;
			pic.y = 0;
			add(pic);
			y = pic.height() + 4;
		} catch (Exception e) {
			Game.reportException(e);
		}
		RenderedTextBlock t = PixelScene.renderTextBlock(title, 9);
		t.hardlight(TITLE_COLOR);
		t.setPos((width - t.width()) / 2f, y);
		PixelScene.align(t);
		add(t);
		RenderedTextBlock body = PixelScene.renderTextBlock(6);
		body.text(text, width);
		body.setPos(0, t.bottom() + 3);
		add(body);
		resize(width, (int) Math.ceil(body.bottom()));
	}
}
