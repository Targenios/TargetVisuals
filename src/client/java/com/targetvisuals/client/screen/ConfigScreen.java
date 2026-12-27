package com.targetvisuals.client.screen;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;

import com.targetvisuals.config.Config;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Экран настроек: 5 категорий (Бой, Мир, Экран, HUD, Прицел),
 * тумблеры, слайдеры и выбор цвета. Все изменения сохраняются сразу.
 */
public class ConfigScreen extends Screen {

	private enum Category { COMBAT, WORLD, SCREEN, HUD, CROSSHAIR }

	private static final int[] COLOR_PRESETS = {
		0xFF3CE0FF, // cyan
		0xFFFF5555, // red
		0xFF55FF55, // green
		0xFFFFDD55, // yellow
		0xFFAA66FF, // purple
		0xFFFF9944, // orange
		0xFFFFFFFF, // white
		0xFFFF77C8, // pink
		0xFFA6FF4D, // lime
	};

	private static final String[] COLOR_KEYS = {
		"targetvisuals.color.cyan", "targetvisuals.color.red", "targetvisuals.color.green",
		"targetvisuals.color.yellow", "targetvisuals.color.purple", "targetvisuals.color.orange",
		"targetvisuals.color.white", "targetvisuals.color.pink", "targetvisuals.color.lime",
	};

	private static final int ROWS = 12;
	private static final int ROW_STEP = 22;
	private static final int WIDGET_W = 150;
	private static final int OPTIONS_Y = 52;

	private final Screen parent;
	private Category category = Category.COMBAT;

	public ConfigScreen(Screen parent) {
		super(Component.literal("TargetVisuals"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		int tabsY = 24;
		int tabW = (this.width - 16) / Category.values().length;
		Category[] categories = Category.values();
		for (int i = 0; i < categories.length; i++) {
			Category cat = categories[i];
			boolean selected = cat == this.category;
			Component label = tabLabel(cat);
			if (selected) {
				label = label.copy().withStyle(ChatFormatting.YELLOW);
			}
			this.addRenderableWidget(Button.builder(label, button -> {
				this.category = cat;
				this.rebuildWidgets();
			}).bounds(8 + i * tabW, tabsY, tabW - 2, 20).build());
		}

		buildOptions();

		int doneW = 120;
		int doneX = (this.width - doneW * 2 - 8) / 2;
		this.addRenderableWidget(Button.builder(Component.translatable("targetvisuals.screen.done"), button -> this.onClose())
			.bounds(doneX, this.height - 26, doneW, 20).build());
		this.addRenderableWidget(Button.builder(Component.translatable("targetvisuals.screen.reset"), button -> {
			Config.reset();
			this.rebuildWidgets();
		}).bounds(doneX + doneW + 8, this.height - 26, doneW, 20).build());
	}

	private Component tabLabel(Category cat) {
		return Component.translatable("targetvisuals.category." + cat.name().toLowerCase());
	}

	private void buildOptions() {
		Config cfg = Config.get();
		int col1 = (this.width - (WIDGET_W * 2 + 8)) / 2;
		int col2 = col1 + WIDGET_W + 8;

		switch (this.category) {
				case COMBAT -> {
					toggle("targetvisuals.option.hitMarker", () -> cfg.hitMarker, v -> cfg.hitMarker = v, col1, 0);
					toggle("targetvisuals.option.hitMarkerSound", () -> cfg.hitMarkerSound, v -> cfg.hitMarkerSound = v, col2, 0);
					colorButton("targetvisuals.option.hitMarkerColor", () -> cfg.hitMarkerColor, c -> cfg.hitMarkerColor = c, false, col1, 1);
					toggle("targetvisuals.option.attackSparks", () -> cfg.attackSparks, v -> cfg.attackSparks = v, col2, 1);
					colorButton("targetvisuals.option.sparkColor", () -> cfg.sparkColor, c -> cfg.sparkColor = c, false, col1, 2);
					cycle("targetvisuals.option.hitEffectStyle", () -> cfg.hitEffectStyle,
						Config.HitEffectStyle.values(), s -> cfg.hitEffectStyle = s, col2, 2);
					toggle("targetvisuals.option.killEffect", () -> cfg.killEffect, v -> cfg.killEffect = v, col2, 3);
					colorButton("targetvisuals.option.killColor", () -> cfg.killColor, c -> cfg.killColor = c, false, col1, 3);
					toggle("targetvisuals.option.critRing", () -> cfg.critRing, v -> cfg.critRing = v, col2, 4);
					colorButton("targetvisuals.option.critRingColor", () -> cfg.critRingColor, c -> cfg.critRingColor = c, false, col1, 4);
					toggle("targetvisuals.option.damageNumbers", () -> cfg.damageNumbers, v -> cfg.damageNumbers = v, col2, 5);
					colorButton("targetvisuals.option.damageNumberColor", () -> cfg.damageNumberColor, c -> cfg.damageNumberColor = c, false, col1, 5);
					toggle("targetvisuals.option.targetHud", () -> cfg.targetHud, v -> cfg.targetHud = v, col2, 6);
					toggle("targetvisuals.option.blockBreakParticles", () -> cfg.blockBreakParticles, v -> cfg.blockBreakParticles = v, col1, 7);
					colorButton("targetvisuals.option.blockBreakColor", () -> cfg.blockBreakColor, c -> cfg.blockBreakColor = c, false, col2, 7);
				}
			case WORLD -> {
				toggle("targetvisuals.option.jumpCircle", () -> cfg.jumpCircle, v -> cfg.jumpCircle = v, col1, 0);
				cycle("targetvisuals.option.jumpCircleStyle", () -> cfg.jumpCircleStyle,
					Config.JumpCircleStyle.values(), s -> cfg.jumpCircleStyle = s, col2, 0);
				colorButton("targetvisuals.option.jumpCircleColor", () -> cfg.jumpCircleColor, c -> cfg.jumpCircleColor = c, false, col1, 1);
				slider("targetvisuals.option.jumpCircleSpeed", cfg.jumpCircleSpeed, 0.4F, 2.5F,
					v -> cfg.jumpCircleSpeed = v, col2, 1, v -> String.format("%.1fx", v));
				toggle("targetvisuals.option.landingRing", () -> cfg.landingRing, v -> cfg.landingRing = v, col1, 2);
				colorButton("targetvisuals.option.landingRingColor", () -> cfg.landingRingColor, c -> cfg.landingRingColor = c, false, col2, 2);
				toggle("targetvisuals.option.sprintParticles", () -> cfg.sprintParticles, v -> cfg.sprintParticles = v, col1, 3);
				colorButton("targetvisuals.option.sprintParticleColor", () -> cfg.sprintParticleColor, c -> cfg.sprintParticleColor = c, false, col2, 3);
				toggle("targetvisuals.option.footstepDust", () -> cfg.footstepDust, v -> cfg.footstepDust = v, col1, 4);
				toggle("targetvisuals.option.projectileTrails", () -> cfg.projectileTrails, v -> cfg.projectileTrails = v, col2, 4);
				colorButton("targetvisuals.option.trailColor", () -> cfg.trailColor, c -> cfg.trailColor = c, false, col1, 5);
				toggle("targetvisuals.option.blockOverlay", () -> cfg.blockOverlay, v -> cfg.blockOverlay = v, col2, 5);
				toggle("targetvisuals.option.blockFill", () -> cfg.blockFill, v -> cfg.blockFill = v, col1, 6);
				colorButton("targetvisuals.option.blockOutlineColor", () -> cfg.blockOutlineColor, c -> cfg.blockOutlineColor = c, false, col2, 6);
					colorButton("targetvisuals.option.blockFillColor", () -> cfg.blockFillColor, c -> cfg.blockFillColor = c, true, col1, 7);
					slider("targetvisuals.option.blockOutlineWidth", cfg.blockOutlineWidth, 1.0F, 4.0F,
						v -> cfg.blockOutlineWidth = v, col2, 7, v -> String.format("%.1f", v));
					cycle("targetvisuals.option.trailStyle", () -> cfg.trailStyle,
						Config.TrailStyle.values(), s -> cfg.trailStyle = s, col1, 8);
					toggle("targetvisuals.option.selfHalo", () -> cfg.selfHalo, v -> cfg.selfHalo = v, col2, 8);
					colorButton("targetvisuals.option.haloColor", () -> cfg.haloColor, c -> cfg.haloColor = c, false, col1, 9);
					slider("targetvisuals.option.haloSize", cfg.haloSize, 0.5F, 2.5F,
						v -> cfg.haloSize = v, col2, 9, v -> String.format("%.1fx", v));
					slider("targetvisuals.option.selfHaloOpacity", cfg.selfHaloOpacity, 0.2F, 1.0F,
						v -> cfg.selfHaloOpacity = v, col1, 10, ConfigScreen::percent);
				}
			case SCREEN -> {
				toggle("targetvisuals.option.noHurtCam", () -> cfg.noHurtCam, v -> cfg.noHurtCam = v, col1, 0);
				toggle("targetvisuals.option.hidePumpkin", () -> cfg.hidePumpkin, v -> cfg.hidePumpkin = v, col2, 0);
				slider("targetvisuals.option.fireOpacity", cfg.fireOpacity, 0.0F, 1.0F,
					v -> cfg.fireOpacity = v, col1, 1, ConfigScreen::percent);
				slider("targetvisuals.option.waterOpacity", cfg.waterOpacity, 0.0F, 1.0F,
					v -> cfg.waterOpacity = v, col2, 1, ConfigScreen::percent);
				slider("targetvisuals.option.portalOpacity", cfg.portalOpacity, 0.0F, 1.0F,
					v -> cfg.portalOpacity = v, col1, 2, ConfigScreen::percent);
				slider("targetvisuals.option.nauseaOpacity", cfg.nauseaOpacity, 0.0F, 1.0F,
					v -> cfg.nauseaOpacity = v, col2, 2, ConfigScreen::percent);
				toggle("targetvisuals.option.zoomEnabled", () -> cfg.zoomEnabled, v -> cfg.zoomEnabled = v, col1, 3);
				slider("targetvisuals.option.zoomFactor", cfg.zoomFactor, 1.5F, 6.0F,
					v -> cfg.zoomFactor = v, col2, 3, v -> String.format("%.1fx", v));
				toggle("targetvisuals.option.zoomSmooth", () -> cfg.zoomSmooth, v -> cfg.zoomSmooth = v, col1, 4);
			}
				case HUD -> {
					toggle("targetvisuals.option.speedLines", () -> cfg.speedLines, v -> cfg.speedLines = v, col1, 0);
					slider("targetvisuals.option.speedLinesOpacity", cfg.speedLinesOpacity, 0.1F, 1.0F,
						v -> cfg.speedLinesOpacity = v, col2, 0, ConfigScreen::percent);
					toggle("targetvisuals.option.watermark", () -> cfg.watermark, v -> cfg.watermark = v, col1, 1);
					cycle("targetvisuals.option.watermarkPosition", () -> cfg.watermarkPosition,
						Config.WatermarkPosition.values(), s -> cfg.watermarkPosition = s, col2, 1);
					toggle("targetvisuals.option.watermarkFps", () -> cfg.watermarkFps, v -> cfg.watermarkFps = v, col1, 2);
					toggle("targetvisuals.option.watermarkPing", () -> cfg.watermarkPing, v -> cfg.watermarkPing = v, col2, 2);
					slider("targetvisuals.option.watermarkOpacity", cfg.watermarkOpacity, 0.2F, 1.0F,
						v -> cfg.watermarkOpacity = v, col1, 3, ConfigScreen::percent);
					toggle("targetvisuals.option.watermarkGlow", () -> cfg.watermarkGlow, v -> cfg.watermarkGlow = v, col2, 3);
					toggle("targetvisuals.option.statusBar", () -> cfg.statusBar, v -> cfg.statusBar = v, col1, 4);
					toggle("targetvisuals.option.potionStatus", () -> cfg.potionStatus, v -> cfg.potionStatus = v, col2, 4);
					toggle("targetvisuals.option.infoHud", () -> cfg.infoHud, v -> cfg.infoHud = v, col1, 5);
					toggle("targetvisuals.option.infoFps", () -> cfg.infoFps, v -> cfg.infoFps = v, col2, 5);
					toggle("targetvisuals.option.infoPing", () -> cfg.infoPing, v -> cfg.infoPing = v, col1, 6);
					toggle("targetvisuals.option.infoCoords", () -> cfg.infoCoords, v -> cfg.infoCoords = v, col2, 6);
					toggle("targetvisuals.option.infoTime", () -> cfg.infoTime, v -> cfg.infoTime = v, col1, 7);
					toggle("targetvisuals.option.armorHud", () -> cfg.armorHud, v -> cfg.armorHud = v, col2, 7);
					toggle("targetvisuals.option.damageFlash", () -> cfg.damageFlash, v -> cfg.damageFlash = v, col1, 8);
					slider("targetvisuals.option.damageFlashOpacity", cfg.damageFlashOpacity, 0.05F, 0.8F,
						v -> cfg.damageFlashOpacity = v, col2, 8, ConfigScreen::percent);
					toggle("targetvisuals.option.lowHealthVignette", () -> cfg.lowHealthVignette, v -> cfg.lowHealthVignette = v, col1, 9);
					slider("targetvisuals.option.lowHealthThreshold", cfg.lowHealthThreshold, 1, 10,
						v -> cfg.lowHealthThreshold = (int) Math.round(v), col2, 9, v -> ((int) Math.round(v)) + " \u2665");
					colorButton("targetvisuals.option.lowHealthColor", () -> cfg.lowHealthColor, c -> cfg.lowHealthColor = c, false, col1, 10);
				}
			case CROSSHAIR -> {
				toggle("targetvisuals.option.customCrosshair", () -> cfg.customCrosshair, v -> cfg.customCrosshair = v, col1, 0);
				cycle("targetvisuals.option.crosshairStyle", () -> cfg.crosshairStyle,
					Config.CrosshairStyle.values(), s -> cfg.crosshairStyle = s, col2, 0);
				slider("targetvisuals.option.crosshairSize", cfg.crosshairSize, 1.0F, 12.0F,
					v -> cfg.crosshairSize = v, col1, 1, v -> String.format("%.0f px", v));
				toggle("targetvisuals.option.crosshairDynamicGap", () -> cfg.crosshairDynamicGap, v -> cfg.crosshairDynamicGap = v, col2, 1);
			}
		}
	}

	private void toggle(String key, BooleanSupplier getter, Consumer<Boolean> setter, int x, int row) {
		this.addRenderableWidget(Button.builder(toggleLabel(key, getter.getAsBoolean()), b -> {
			boolean next = !getter.getAsBoolean();
			setter.accept(next);
			b.setMessage(toggleLabel(key, next));
			Config.save();
		}).bounds(x, OPTIONS_Y + row * ROW_STEP, WIDGET_W, 20).build());
	}

	private void slider(String key, float value, float min, float max, Consumer<Float> setter, int x, int row, Function<Float, String> format) {
		double initial = (value - min) / (max - min);
		this.addRenderableWidget(new AbstractSliderButton(x, OPTIONS_Y + row * ROW_STEP, WIDGET_W, 20,
			Component.translatable(key), initial) {
			@Override
			protected void updateMessage() {
				float v = (float) (min + this.value * (max - min));
				this.setMessage(Component.translatable(key).append(": ")
					.append(Component.literal(format.apply(v))));
			}

			@Override
			protected void applyValue() {
				float v = (float) (min + this.value * (max - min));
				setter.accept(v);
				Config.save();
			}
		});
	}

	private void colorButton(String key, IntSupplierCustom getter, Consumer<Integer> setter, boolean withAlpha, int x, int row) {
		int[] idx = {indexOfColor(getter.getAsInt())};
		this.addRenderableWidget(Button.builder(colorLabel(key, idx[0]), b -> {
			idx[0] = (idx[0] + 1) % COLOR_PRESETS.length;
			int color = COLOR_PRESETS[idx[0]];
			color = withAlpha ? (0x40000000 | (color & 0xFFFFFF)) : (0xFF000000 | (color & 0xFFFFFF));
			setter.accept(color);
			b.setMessage(colorLabel(key, idx[0]));
			Config.save();
		}).bounds(x, OPTIONS_Y + row * ROW_STEP, WIDGET_W, 20).build());
	}

	@FunctionalInterface
	private interface IntSupplierCustom {
		int getAsInt();
	}

	private <E extends Enum<E>> void cycle(String key, java.util.function.Supplier<E> getter, E[] values,
										   Consumer<E> setter, int x, int row) {
		int[] idx = {0};
		E current = getter.get();
		for (int i = 0; i < values.length; i++) {
			if (values[i] == current) {
				idx[0] = i;
				break;
			}
		}
		this.addRenderableWidget(Button.builder(cycleLabel(key, values[idx[0]]), b -> {
			idx[0] = (idx[0] + 1) % values.length;
			E next = values[idx[0]];
			setter.accept(next);
			b.setMessage(cycleLabel(key, next));
			Config.save();
		}).bounds(x, OPTIONS_Y + row * ROW_STEP, WIDGET_W, 20).build());
	}

	private static int indexOfColor(int color) {
		int rgb = color & 0xFFFFFF;
		for (int i = 0; i < COLOR_PRESETS.length; i++) {
			if ((COLOR_PRESETS[i] & 0xFFFFFF) == rgb) {
				return i;
			}
		}
		return 0;
	}

	private static String percent(float v) {
		return Math.round(v * 100.0F) + "%";
	}

	private static Component toggleLabel(String key, boolean value) {
		return Component.translatable(key).append(": ")
			.append(Component.translatable(value ? "targetvisuals.on" : "targetvisuals.off")
				.withStyle(value ? ChatFormatting.GREEN : ChatFormatting.GRAY));
	}

	private static Component colorLabel(String key, int index) {
		return Component.translatable(key).append(": ")
			.append(Component.translatable(COLOR_KEYS[index]).withStyle(ChatFormatting.AQUA));
	}

	private static Component cycleLabel(String key, Enum<?> value) {
		return Component.translatable(key).append(": ")
			.append(Component.translatable("targetvisuals.style." + value.name().toLowerCase())
				.withStyle(ChatFormatting.AQUA));
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		graphics.drawCenteredString(this.font, this.title, this.width / 2, 8, 0xFFFFFFFF);
	}

	@Override
	public void onClose() {
		Config.save();
		this.minecraft.setScreen(this.parent);
	}
}
