package com.targetvisuals.client.gui.widgets;

import com.targetvisuals.client.gui.GuiStyle;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementType;
import net.minecraft.client.gui.narration.NarrationMessage;
import net.minecraft.network.chat.Component;

/**
 * Современный переключатель в стиле PvP-клиентов:
 * треугольная троечка + ручка с плавным леммом.
 */
public class ToggleSwitch extends AbstractButton {

	private final boolean[] on = {false};
	private float knob;

	public ToggleSwitch(int x, int y, int w, int h, Component message, boolean initial) {
		super(x, y, w, h, message);
		this.on[0] = initial;
		this.knob = initial ? 1.0F : 0.0F;
	}

	public boolean isOn() {
		return on[0];
	}

	public void setOn(boolean value) {
		on[0] = value;
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		this.knob = this.knob + ((on[0] ? 1.0F : 0.0F) - this.knob) * Math.min(1.0F, delta * 12.0F);
		GuiStyle.toggleSwitch(graphics, this.getX(), this.getY(), this.width, this.height,
			on[0], this.knob, GuiStyle.ACCENT);
		graphics.drawString(this.minecraft.font, this.getMessage(), this.getX() + this.height + 8,
			this.getY() + (this.height - 8) / 2, this.isHovered() ? GuiStyle.TEXT : GuiStyle.TEXT_DIM, true);
	}

	@Override
	public void onPress() {
		on[0] = !on[0];
	}

	@Override
	protected NarrationMessage narrationText() {
		return NarrationMessage.of(NarrationElementType.TOOLTIP, this.getMessage());
	}
}
