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
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.ui.Component;

import java.util.ArrayList;

/**
 * 0.35 (owner): the yao cultivator's race, picked on the hero select screen before the fates (rows like WndOrigin's;
 * locked races are dimmed with the rebirths they need). Back closes it and nothing starts.
 */
public class WndYaoRace extends Window {

	public interface Choice {
		void chosen(Lineage.Race kind);
	}

	private static final int WIDTH_P = 132, WIDTH_L = 220, BTN_H = 18, GAP = 2;

	private final Choice choice;
	private final Choice preview; //0.36.1: shows the looked-at race's illustration behind the window (null = cancelled)
	private final ArrayList<Row> rows = new ArrayList<>();
	private Lineage.Race picked = Lineage.Race.FOX;
	private final RedButton btnConfirm;

	public WndYaoRace(Choice choice) {
		this(choice, null);
	}

	public WndYaoRace(Choice choice, Choice preview) {
		super();
		this.choice = choice;
		this.preview = preview;
		int width = PixelScene.landscape() ? WIDTH_L : WIDTH_P;

		RenderedTextBlock title = PixelScene.renderTextBlock(Messages.get(WndYaoRace.class, "title"), 9);
		title.hardlight(TITLE_COLOR);
		title.setPos((width - title.width()) / 2f, 0);
		PixelScene.align(title);
		add(title);

		RenderedTextBlock intro = PixelScene.renderTextBlock(6);
		intro.text(Messages.get(WndYaoRace.class, "intro"), width);
		intro.hardlight(0xBBBBBB);
		intro.setPos(0, title.bottom() + 2 * GAP);
		add(intro);
		float top = intro.bottom() + 2 * GAP;

		Component content = new Component();
		float y = 0;
		for (Lineage.Race k : Lineage.Race.values()) {
			Row r = new Row(k, width);
			content.add(r);
			rows.add(r);
			r.setPos(0, y);
			y = r.bottom() + 1;
		}
		content.setSize(width, y);

		ScrollPane pane = new ScrollPane(content) {
			@Override
			public void onClick(float x, float y) {
				for (Row r : rows) {
					if (y >= r.top() && y < r.bottom()) {
						if (r.kind.unlocked()) {
							picked = r.kind;
							refresh();
							if (preview != null) preview.chosen(picked);
						}
						return;
					}
				}
			}
		};
		add(pane);
		float maxPane = PixelScene.uiCamera.height * 0.85f - top - BTN_H - 2 * GAP;
		float paneH = Math.min(y, Math.max(60, maxPane));

		btnConfirm = new RedButton(Messages.get(WndYaoRace.class, "confirm")) {
			@Override
			protected void onClick() {
				if (picked == null) return;
				hide();
				Lineage.remember(picked);
				if (preview != null) preview.chosen(null);
				WndYaoRace.this.choice.chosen(picked);
			}
		};
		float btnY = top + paneH + 2 * GAP;
		btnConfirm.setRect(0, btnY, width, BTN_H);
		add(btnConfirm);

		resize(width, (int) (btnY + BTN_H));
		//the pane's camera is placed from the window's, so lay it out only once the window has its size and place
		pane.setRect(0, top, width, paneH);
		refresh();
	}

	private void refresh() {
		btnConfirm.enable(picked != null);
		btnConfirm.text(picked == null ? Messages.get(WndYaoRace.class, "confirm")
				: Messages.get(WndYaoRace.class, "confirm_kind", picked.title()));
		for (Row r : rows) r.refresh();
	}

	@Override
	public void onBackPressed() {
		hide();
		if (preview != null) preview.chosen(null);
	}

	private class Row extends Component {

		final Lineage.Race kind;
		private final int rowW;
		private ColorBlock bg, stripe;
		private RenderedTextBlock name, line, plus, minus;

		Row(Lineage.Race kind, int width) {
			super();
			this.kind = kind;
			this.rowW = width;
			name.text(kind.unlocked() ? kind.title() : Messages.get(Origin.class, "locked", kind.title(), kind.rebirths));
			//the description: the intro, then "- " lines; the last one is the weakness when there are two or more
			String intro = "";
			ArrayList<String> bullets = new ArrayList<>();
			for (String l : kind.desc().split("\n")) {
				if (l.startsWith("- ")) bullets.add(l);
				else intro = intro.isEmpty() ? l : intro + "\n" + l;
			}
			String weak = bullets.size() >= 2 ? bullets.remove(bullets.size() - 1) : "";
			line.text(intro, width - 8);
			plus.text(String.join("\n", bullets), width - 8);
			minus.text(weak, width - 8);
			layout();
		}

		@Override
		protected void createChildren() {
			bg = new ColorBlock(1, 1, WndDestiny.ROW_BG);
			add(bg);
			stripe = new ColorBlock(1, 1, WndDestiny.STRIPE);
			add(stripe);
			name = PixelScene.renderTextBlock(7);
			add(name);
			line = PixelScene.renderTextBlock(6);
			add(line);
			plus = PixelScene.renderTextBlock(6);
			add(plus);
			minus = PixelScene.renderTextBlock(6);
			add(minus);
		}

		@Override
		protected void layout() {
			if (minus == null || rowW == 0) return;
			name.setPos(x + 5, y + 3);
			PixelScene.align(name);
			float pos = name.bottom() + 1;
			for (RenderedTextBlock t : new RenderedTextBlock[]{line, plus, minus}) {
				t.visible = t.text() != null && !t.text().isEmpty();
				if (!t.visible) continue;
				t.setPos(x + 5, pos);
				PixelScene.align(t);
				pos = t.bottom() + 1;
			}
			height = pos + 2 - y;
			width = rowW;
			bg.x = x;
			bg.y = y;
			bg.size(rowW, height);
			stripe.x = x;
			stripe.y = y;
			stripe.size(2, height);
		}

		void refresh() {
			boolean open = kind.unlocked();
			boolean on = kind == picked;
			bg.color(on ? WndDestiny.ROW_ON : open ? WndDestiny.ROW_BG : WndDestiny.ROW_OFF);
			stripe.visible = on;
			name.hardlight(open ? 0xFFFFFF : 0x707070);
			line.hardlight(open ? WndDestiny.LINE : WndDestiny.DIM);
			plus.hardlight(open ? WndDestiny.BENEFIT : WndDestiny.DIM);
			minus.hardlight(open ? WndDestiny.PENALTY : WndDestiny.DIM);
		}
	}
}
