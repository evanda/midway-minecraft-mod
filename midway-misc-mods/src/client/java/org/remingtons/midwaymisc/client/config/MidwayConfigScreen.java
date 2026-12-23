package org.remingtons.midwaymisc.client.config;

import java.util.function.Consumer;
import java.util.function.DoubleSupplier;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LayoutSettings;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.remingtons.midwaymisc.config.Configs;
import org.remingtons.midwaymisc.config.RoadsterConfig;

/**
 * Settings screen, opened from Mod Menu or with the /midwaymisc command. Edits this computer's config file: in
 * single player that is the game you play; on a multiplayer server, the server's own file decides.
 */
public final class MidwayConfigScreen extends Screen {
	private static final int W = 150;
	private final Screen parent;
	private final RoadsterConfig edit;
	private final boolean modelWas;
	private final HeaderAndFooterLayout layout = new HeaderAndFooterLayout(this, 52, 33);

	public MidwayConfigScreen(Screen parent) {
		super(Component.translatable("midway_misc.config.title"));
		this.parent = parent;
		this.edit = Configs.get().copy();
		this.modelWas = edit.roadsterModel;
	}

	@Override
	protected void init() {
		LinearLayout header = layout.addToHeader(LinearLayout.vertical().spacing(4));
		header.addChild(new StringWidget(title, font), LayoutSettings::alignHorizontallyCenter);
		header.addChild(new StringWidget(Component.translatable("midway_misc.config.note"), font), LayoutSettings::alignHorizontallyCenter);

		GridLayout grid = new GridLayout();
		grid.defaultCellSetting().paddingHorizontal(4).paddingBottom(4).alignHorizontallyCenter();
		GridLayout.RowHelper rows = grid.createRowHelper(2);
		rows.addChild(slider("speed", 1.0, 5.0, 0.5, () -> edit.speedMultiplier, v -> edit.speedMultiplier = v, "x"));
		rows.addChild(slider("curve", 1.0, 5.0, 0.5, () -> edit.curveSpeedMultiplier, v -> edit.curveSpeedMultiplier = v, "x"));
		rows.addChild(slider("boost", 1.0, 4.0, 0.5, () -> edit.poweredRailBoost, v -> edit.poweredRailBoost = v, "x"));
		rows.addChild(toggle("new_physics", edit.forceNewPhysics, v -> edit.forceNewPhysics = v));
		rows.addChild(toggle("gap_bridging", edit.gapBridging, v -> edit.gapBridging = v));
		rows.addChild(toggle("two_seats", edit.twoSeats, v -> edit.twoSeats = v));
		rows.addChild(toggle("greeting", edit.headlightGreeting, v -> edit.headlightGreeting = v));
		rows.addChild(toggle("greet_rider", edit.greetRequiresRider, v -> edit.greetRequiresRider = v));
		rows.addChild(toggle("roadster_model", edit.roadsterModel, v -> edit.roadsterModel = v));
		rows.addChild(Button.builder(Component.translatable("midway_misc.config.defaults"), b -> {
			RoadsterConfig d = new RoadsterConfig();
			d.roadsterModel = edit.roadsterModel;
			copyInto(d, edit);
			rebuildWidgets();
		}).width(W).build());
		layout.addToContents(grid);

		LinearLayout footer = layout.addToFooter(LinearLayout.horizontal().spacing(8));
		footer.addChild(Button.builder(CommonComponents.GUI_CANCEL, b -> onClose()).width(W).build());
		footer.addChild(Button.builder(CommonComponents.GUI_DONE, b -> save()).width(W).build());
		layout.visitWidgets(this::addRenderableWidget);
		repositionElements();
	}

	private static void copyInto(RoadsterConfig from, RoadsterConfig to) {
		RoadsterConfig c = RoadsterConfig.fromJson(from.toJson());
		to.speedMultiplier = c.speedMultiplier;
		to.curveSpeedMultiplier = c.curveSpeedMultiplier;
		to.poweredRailBoost = c.poweredRailBoost;
		to.forceNewPhysics = c.forceNewPhysics;
		to.gapBridging = c.gapBridging;
		to.twoSeats = c.twoSeats;
		to.headlightGreeting = c.headlightGreeting;
		to.greetRequiresRider = c.greetRequiresRider;
	}

	private void save() {
		Configs.set(edit, true);
		if (edit.roadsterModel != modelWas && minecraft != null) {
			// entity renderers are rebuilt on a resource reload, which swaps the car look in or out
			minecraft.reloadResourcePacks();
		}
		onClose();
	}

	@Override
	protected void repositionElements() {
		layout.arrangeElements();
	}

	@Override
	public void onClose() {
		minecraft.gui.setScreen(parent);
	}

	private CycleButton<Boolean> toggle(String key, boolean value, Consumer<Boolean> set) {
		CycleButton<Boolean> b = CycleButton.onOffBuilder(value).create(Component.translatable("midway_misc.config." + key),
				(button, v) -> set.accept(v));
		b.setWidth(W);
		b.setTooltip(Tooltip.create(Component.translatable("midway_misc.config." + key + ".tip")));
		return b;
	}

	private AbstractSliderButton slider(String key, double min, double max, double step, DoubleSupplier get,
			Consumer<Double> set, String unit) {
		Component name = Component.translatable("midway_misc.config." + key);
		AbstractSliderButton s = new AbstractSliderButton(0, 0, W, 20, Component.empty(), (get.getAsDouble() - min) / (max - min)) {
			{
				updateMessage();
			}

			private double current() {
				double raw = min + value * (max - min);
				return Math.round(raw / step) * step;
			}

			@Override
			protected void updateMessage() {
				setMessage(Component.translatable("midway_misc.config.slider", name, String.format("%.1f%s", current(), unit)));
			}

			@Override
			protected void applyValue() {
				set.accept(current());
			}
		};
		s.setTooltip(Tooltip.create(Component.translatable("midway_misc.config." + key + ".tip")));
		return s;
	}
}
