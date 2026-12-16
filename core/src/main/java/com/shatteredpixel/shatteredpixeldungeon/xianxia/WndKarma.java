/*
 * Xianxia Dungeon, a mod of Shattered Pixel Dungeon (GPLv3).
 */

package com.shatteredpixel.shatteredpixeldungeon.xianxia;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.ui.Component;

/** 0.45: the karmic burden picker on the hero select screen (< level >, confirm); 0.47: the text scrolls */
public class WndKarma extends Window {

	private static final int WIDTH = 132, BTN_H = 18, GAP = 2;

	private final Runnable next;
	private int level;

	private final RenderedTextBlock title, body;
	private final Component content;
	private final ScrollPane pane;
	private final RedButton prev, nextBtn, confirm;

	public WndKarma(Runnable next) {
		super();
		this.next = next;
		level = Math.min(Karma.last(), Karma.maxUnlocked());

		title = PixelScene.renderTextBlock(9);
		title.hardlight(TITLE_COLOR);
		add(title);

		body = PixelScene.renderTextBlock(6);
		body.maxWidth(WIDTH);
		content = new Component();
		content.add(body);
		pane = new ScrollPane(content);
		add(pane);

		prev = new RedButton("<") {
			@Override protected void onClick() { if (level > 0) { level--; refresh(); } }
		};
		add(prev);
		nextBtn = new RedButton(">") {
			@Override protected void onClick() { if (level < Karma.maxUnlocked()) { level++; refresh(); } }
		};
		add(nextBtn);
		confirm = new RedButton(Messages.get(this, "confirm")) {
			@Override protected void onClick() {
				Karma.pending = level;
				Karma.remember(level);
				hide();
				if (WndKarma.this.next != null) WndKarma.this.next.run();
			}
		};
		add(confirm);

		refresh();
	}

	private void refresh() {
		title.text(level == 0 ? Messages.get(this, "title_none") : Karma.title(level));
		title.setPos((WIDTH - title.width()) / 2f, 0);

		body.text(Messages.get(this, "intro", Karma.maxUnlocked()) + "\n\n" + Karma.describe(level) + Karma.contentOf(level));
		body.setPos(0, 0);
		content.setSize(WIDTH, body.height() + 2);
		float top = title.bottom() + 4;
		float paneH = Math.min(body.height() + 2, ScrollText.room(top + 6 + BTN_H));

		float y = top + paneH + 6;
		prev.enable(level > 0);
		nextBtn.enable(level < Karma.maxUnlocked());
		prev.setRect(0, y, 24, BTN_H);
		nextBtn.setRect(WIDTH - 24, y, 24, BTN_H);
		confirm.setRect(24 + GAP, y, WIDTH - 2 * (24 + GAP), BTN_H);

		resize(WIDTH, (int) (y + BTN_H));
		//the pane's camera follows the window's, so only after resize
		pane.setRect(0, top, WIDTH, paneH);
		pane.scrollTo(0, 0);
	}
}
