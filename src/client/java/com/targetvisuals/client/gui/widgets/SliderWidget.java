package com.targetvisuals.client.gui.widgets;

import com.targetvisuals.client.gui.GuiStyle;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.narration.NarrationElementType;
import net.minecraft.client.gui.narration.NarrationMessage;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * Современный ползунок: скруглённый трек, фиолетовый заполнитель,
 * светящаяся ручка.
 */
public class SliderWidget extends AbstractSliderButton {

	private final String labelKey;
	private final java.util.function.Function<Float, String> format;
	private final float min;
	private final float max;
	private final java.util.function.Consumer<Float> onChange;

	public SliderWidget(int x, int y, int w, int h, String labelKey, double initial,
					   float min, float max, java.util.function.Function<Float, String> format,
					   java.util.function.Consumer<Float> onChange) {
		super(x, y, w, h, Component.translatable(labelKey), initial);
		this.labelKey = labelKey;
		this.min = min;
		this.max = max;
		this.format = format;
		this.onChange = onChange;
		this.updateMessage();
	}

	public float value() {
		return (float) (min + this.value * (max - min));
	}

	@Override
	protected void updateMessage() {
		this.setMessage(Component.translatable(labelKey).append(": ")
			.append(Component.literal(format.apply(value()))));
	}

	@Override
	protected void applyValue() {
		onChange.accept(value());
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		int trackX = this.getX();
		int trackY = this.getY() + this.height / 2 - 3;
		int trackW = this.width;
		GuiStyle.sliderTrack(graphics, trackX, trackY, trackW, 6, (float) this.value, GuiStyle.ACCENT);

		int knobX = (int) (trackX + this.value * (trackW - 8)) + 4;
		int knobY = this.getY() + this.height / 2;
		if (this.isHovered() || this.isFocused()) {
			graphics.fill(knobX - 5, knobY - 5, knobX + 5, knobY + 5, GuiStyle.ACCENT_GLOW);
		}
		graphics.fill(knobX - 4, knobY - 4, knobX + 4, knobY + 4, 0xFFE8E8F0);
		graphics.fill(knobX - 3, knobY - 3, knobX + 3, knobY + 3, GuiStyle.ACCENT);

		int textY = this.getY() - 12;
		graphics.drawString(this.minecraft.font, this.getMessage(), this.getX(), textY,
			this.isHovered() ? GuiStyle.TEXT : GuiStyle.TEXT_DIM, true);
	}

	@Override
	protected NarrationMessage narrationText() {
		return NarrationMessage.of(NarrationElementType.TOOLTIP, this.getMessage());
	}

	@Override
	public void setValue(double value) {
		super.setValue(Mth.clamp(value, 0.0, 1.0));
		this.updateMessage();
	}
}
