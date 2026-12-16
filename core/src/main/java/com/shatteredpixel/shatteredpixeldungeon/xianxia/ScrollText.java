/*
 * Xianxia Dungeon, a mod of Shattered Pixel Dungeon (GPLv3).
 */

package com.shatteredpixel.shatteredpixeldungeon.xianxia;

import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.watabou.noosa.Group;
import com.watabou.noosa.ui.Component;

/**
 * 0.47: a window text that scrolls once it would make the window taller than the screen. The text is put into a
 * ScrollPane only when it is taller than {@code maxH}; lay the pane out with {@link #layout} after the window's
 * {@code resize}, because its camera is placed from the window's (see the 0.40.1 fix).
 */
public class ScrollText {

	public final RenderedTextBlock text;
	public final ScrollPane pane;
	public final float top, width, height;

	private ScrollText(RenderedTextBlock text, ScrollPane pane, float top, float width, float height) {
		this.text = text;
		this.pane = pane;
		this.top = top;
		this.width = width;
		this.height = height;
	}

	/** the most a text may take: 85% of the screen minus what else the window needs (at least 40) */
	public static float room(float reserved) {
		return Math.max(40, PixelScene.uiCamera.height * 0.85f - reserved);
	}

	/** adds the (already filled) text to the parent at (0, top), scrolling when taller than maxH */
	public static ScrollText place(Group parent, RenderedTextBlock text, float top, float width, float maxH) {
		if (text.height() <= maxH) {
			text.setPos(0, top);
			parent.add(text);
			return new ScrollText(text, null, top, width, text.height());
		}
		Component content = new Component();
		content.add(text);
		text.setPos(0, 0);
		content.setSize(width, text.height() + 2);
		ScrollPane pane = new ScrollPane(content);
		parent.add(pane);
		return new ScrollText(text, pane, top, width, maxH);
	}

	public float bottom() {
		return top + height;
	}

	/** call after the window's resize */
	public void layout() {
		if (pane != null) pane.setRect(0, top, width, height);
	}
}
