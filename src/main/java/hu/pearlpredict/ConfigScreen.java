package hu.pearlpredict;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

public class ConfigScreen extends Screen {
	private final Screen parent;

	public ConfigScreen(Screen parent) {
		super(Component.literal("Pearl Predictor beállítások"));
		this.parent = parent;
	}

	private static Component onOff(String name, boolean value) {
		return Component.literal(name + ": " + (value ? "§aBE" : "§cKI"));
	}

	@Override
	protected void init() {
		ModConfig c = ModConfig.get();
		int w = 240;
		int x = this.width / 2 - w / 2;
		int y = this.height / 4;

		addRenderableWidget(Button.builder(onOff("Mod", c.enabled), b -> {
			c.enabled = !c.enabled;
			b.setMessage(onOff("Mod", c.enabled));
		}).bounds(x, y, w, 20).build());

		addRenderableWidget(new DelaySlider(x, y + 26, w, 20, c));

		addRenderableWidget(Button.builder(onOff("Csak boss bar célpont", c.onlyBossBarTarget), b -> {
			c.onlyBossBarTarget = !c.onlyBossBarTarget;
			b.setMessage(onOff("Csak boss bar célpont", c.onlyBossBarTarget));
		}).bounds(x, y + 52, w, 20).build());

		addRenderableWidget(Button.builder(onOff("Üzenetek (actionbar)", c.messages), b -> {
			c.messages = !c.messages;
			b.setMessage(onOff("Üzenetek (actionbar)", c.messages));
		}).bounds(x, y + 78, w, 20).build());

		addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose())
			.bounds(x, y + 120, w, 20).build());
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		super.render(graphics, mouseX, mouseY, delta);
		graphics.drawCenteredString(this.font, this.title, this.width / 2, 20, 0xFFFFFFFF);
	}

	@Override
	public void onClose() {
		ModConfig.save();
		this.minecraft.setScreen(parent);
	}

	/** 0 - 2 másodperc, 0.05 mp-es lépésekkel. */
	private static class DelaySlider extends AbstractSliderButton {
		private final ModConfig cfg;

		DelaySlider(int x, int y, int w, int h, ModConfig cfg) {
			super(x, y, w, h, Component.empty(), cfg.delayTicks / 40.0);
			this.cfg = cfg;
			updateMessage();
		}

		@Override
		protected void updateMessage() {
			setMessage(Component.literal(String.format("Késleltetés: %.2f mp", cfg.delayTicks * 0.05)));
		}

		@Override
		protected void applyValue() {
			cfg.delayTicks = (int) Math.round(this.value * 40);
		}
	}
}
