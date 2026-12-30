package com.targetvisuals.client.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

import com.targetvisuals.config.Config;
import com.targetvisuals.config.ConfigManager;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Главный экран настроек TargetVisuals 2.0.
 * 8 разделов: HUD, Combat Visuals, Player, World, Effects, Optimization,
 * Interface, Settings. Тёмная графитовая тема, фиолетовые акценты,
 * скруглённые полупрозрачные панели, поиск и скролл.
 */
public class TargetVisualsScreen extends Screen {

	private enum Tab {
		HUD, COMBAT, PLAYER, WORLD, EFFECTS, OPTIMIZATION, INTERFACE, SETTINGS
	}

	private enum RowType { TOGGLE, SLIDER, CYCLE, COLOR, HEADER, INFO, BUTTON }

	private static final class Row {
		RowType type;
		String key;
		// toggle
		BooleanSupplier boolGet;
		Consumer<Boolean> boolSet;
		// slider
		float sliderMin, sliderMax, sliderValue;
		Function<Float, String> sliderFormat;
		Consumer<Float> sliderSet;
		// cycle
		Supplier<? extends Enum<?>> cycleGet;
		Consumer<Enum<?>> cycleSet;
		Enum<?>[] cycleValues;
		// color
		IntSupplier colorGet;
		Consumer<Integer> colorSet;
		boolean colorAlpha;
		// button
		Runnable onClick;
		// info
		String infoText;
	}

	private static final int TAB_X = 8;
	private static final int TAB_W = 110;
	private static final int CONTENT_X = 128;
	private static final int ROW_H = 26;
	private static final int ROW_STEP = 30;
	private static final int COLOR_PRESETS[] = {
		0xFF9B6CFF, 0xFFC8A8FF, 0xFF3CE0FF, 0xFFFF5555, 0xFF55FF55,
		0xFFFFDD55, 0xFFFFFFFF, 0xFFFF9944, 0xFFA6FF4D,
	};
	private static final String[] COLOR_NAMES = {
		"targetvisuals.color.purple", "targetvisuals.color.lilac", "targetvisuals.color.cyan",
		"targetvisuals.color.red", "targetvisuals.color.green", "targetvisuals.color.yellow",
		"targetvisuals.color.white", "targetvisuals.color.orange", "targetvisuals.color.lime",
	};

	private final Screen parent;
	private Tab tab = Tab.HUD;
	private final List<Row> rows = new ArrayList<>();
	private final EditBox search;
	private int scrollY;
	private int maxScroll;
	private int hoveredRow = -1;
	private int dragSliderRow = -1;
	private float openAnim;
	private final List<AbstractWidget> tabButtons = new ArrayList<>();
	private final List<Tab> tabTabs = new ArrayList<>();

	public TargetVisualsScreen(Screen parent) {
		super(Component.literal("TargetVisuals 2.0"));
		this.parent = parent;
		this.search = new EditBox(this.font, CONTENT_X + 4, 12, 200, 20, Component.literal(""));
		this.search.setSuggestion(Component.translatable("targetvisuals.gui.search").getString());
	}

	@Override
	protected void init() {
		this.tabButtons.clear();
		this.tabTabs.clear();
		int y = 14;
		for (Tab t : Tab.values()) {
			Component label = Component.translatable("targetvisuals.tab." + t.name().toLowerCase());
			if (t == this.tab) {
				label = label.copy().withStyle(ChatFormatting.AQUA);
			}
			Button btn = Button.builder(label, b -> {
				this.tab = t;
				this.scrollY = 0;
				this.search.setValue("");
				this.rebuildRows();
			}).bounds(TAB_X, y, TAB_W, 22).build();
			this.addRenderableWidget(btn);
			this.tabButtons.add(btn);
			this.tabTabs.add(t);
			y += 26;
		}
		this.addRenderableWidget(this.search);

		int doneW = 130;
		int doneX = (this.width - doneW * 2 - 8) / 2;
		this.addRenderableWidget(Button.builder(Component.translatable("targetvisuals.screen.done"),
			b -> this.onClose()).bounds(doneX, this.height - 26, doneW, 20).build());
		this.addRenderableWidget(Button.builder(Component.translatable("targetvisuals.screen.reset"),
			b -> {
				Config.reset();
				this.rebuildRows();
			}).bounds(doneX + doneW + 8, this.height - 26, doneW, 20).build());

		this.rebuildRows();
	}

	private void rebuildRows() {
		this.rows.clear();
		switch (this.tab) {
			case HUD -> buildHudRows();
			case COMBAT -> buildCombatRows();
			case PLAYER -> buildPlayerRows();
			case WORLD -> buildWorldRows();
			case EFFECTS -> buildEffectsRows();
			case OPTIMIZATION -> buildOptimizationRows();
			case INTERFACE -> buildInterfaceRows();
			case SETTINGS -> buildSettingsRows();
		}
		this.scrollY = 0;
		this.updateMaxScroll();
	}

	// ---------- Rows builders ----------

	private void buildHudRows() {
		Config c = Config.get();
		header("targetvisuals.hud.section.elements");
		hudElementRows(c.fps, "targetvisuals.hud.fps");
		hudElementRows(c.cps, "targetvisuals.hud.cps");
		hudElementRows(c.ping, "targetvisuals.hud.ping");
		hudElementRows(c.coords, "targetvisuals.hud.coords");
		hudElementRows(c.direction, "targetvisuals.hud.direction");
		hudElementRows(c.keystrokes, "targetvisuals.hud.keystrokes");
		hudElementRows(c.clock, "targetvisuals.hud.clock");
		hudElementRows(c.ram, "targetvisuals.hud.ram");
		hudElementRows(c.armor, "targetvisuals.hud.armor");
		hudElementRows(c.target, "targetvisuals.hud.target");
		cycle("targetvisuals.hud.targetStyle", () -> c.targetStyle,
			Config.TargetStyle.values(), s -> c.targetStyle = s);

		header("targetvisuals.hud.section.watermark");
		toggle("targetvisuals.option.watermark", () -> c.watermark, v -> c.watermark = v);
		cycle("targetvisuals.option.watermarkStyle", () -> c.watermarkStyle,
			Config.WatermarkStyle.values(), s -> c.watermarkStyle = s);
		slider("targetvisuals.option.watermarkScale", c.watermarkScale, 0.5F, 2.0F,
			v -> c.watermarkScale = v, v -> String.format("%.2fx", v));
		slider("targetvisuals.option.watermarkOpacity", c.watermarkOpacity, 0.2F, 1.0F,
			v -> c.watermarkOpacity = v, v -> percent(v));
		color("targetvisuals.option.watermarkColor", () -> c.watermarkColor, v -> c.watermarkColor = v, false);
		toggle("targetvisuals.option.watermarkFps", () -> c.watermarkFps, v -> c.watermarkFps = v);
		toggle("targetvisuals.option.watermarkPing", () -> c.watermarkPing, v -> c.watermarkPing = v);
		toggle("targetvisuals.option.watermarkVersion", () -> c.watermarkVersion, v -> c.watermarkVersion = v);
		info("targetvisuals.hud.watermarkDragHint");
	}

	private void hudElementRows(Config.HudCfg cfg, String key) {
		header(key);
		toggle(key + ".enabled", () -> cfg.enabled, v -> {
			cfg.enabled = v;
			Config.save();
		});
		slider(key + ".scale", cfg.scale, 0.5F, 2.0F, v -> {
			cfg.scale = v;
			Config.save();
		}, v -> String.format("%.2fx", v));
		slider(key + ".opacity", cfg.opacity, 0.1F, 1.0F, v -> {
			cfg.opacity = v;
			Config.save();
		}, v -> percent(v));
		color(key + ".color", () -> cfg.color, v -> {
			cfg.color = v;
			Config.save();
		}, false);
		info(key + ".dragHint");
	}

	private void buildCombatRows() {
		Config c = Config.get();
		toggle("targetvisuals.option.hitMarker", () -> c.hitMarker, v -> c.hitMarker = v);
		toggle("targetvisuals.option.hitMarkerSound", () -> c.hitMarkerSound, v -> c.hitMarkerSound = v);
		color("targetvisuals.option.hitMarkerColor", () -> c.hitMarkerColor, v -> c.hitMarkerColor = v, false);
		toggle("targetvisuals.option.attackSparks", () -> c.attackSparks, v -> c.attackSparks = v);
		color("targetvisuals.option.sparkColor", () -> c.sparkColor, v -> c.sparkColor = v, false);
		cycle("targetvisuals.option.hitEffectStyle", () -> c.hitEffectStyle,
			Config.HitEffectStyle.values(), s -> c.hitEffectStyle = s);
		toggle("targetvisuals.option.critRing", () -> c.critRing, v -> c.critRing = v);
		color("targetvisuals.option.critRingColor", () -> c.critRingColor, v -> c.critRingColor = v, false);
		toggle("targetvisuals.option.damageNumbers", () -> c.damageNumbers, v -> c.damageNumbers = v);
		color("targetvisuals.option.damageNumberColor", () -> c.damageNumberColor, v -> c.damageNumberColor = v, false);
		toggle("targetvisuals.option.killEffect", () -> c.killEffect, v -> c.killEffect = v);
		color("targetvisuals.option.killColor", () -> c.killColor, v -> c.killColor = v, false);
		toggle("targetvisuals.option.totemGlow", () -> c.totemGlow, v -> c.totemGlow = v);
		toggle("targetvisuals.option.blockBreakParticles", () -> c.blockBreakParticles, v -> c.blockBreakParticles = v);
		color("targetvisuals.option.blockBreakColor", () -> c.blockBreakColor, v -> c.blockBreakColor = v, false);
	}

	private void buildPlayerRows() {
		Config c = Config.get();
		toggle("targetvisuals.option.customCrosshair", () -> c.customCrosshair, v -> c.customCrosshair = v);
		cycle("targetvisuals.option.crosshairStyle", () -> c.crosshairStyle,
			Config.CrosshairStyle.values(), s -> c.crosshairStyle = s);
		slider("targetvisuals.option.crosshairSize", c.crosshairSize, 1.0F, 14.0F,
			v -> c.crosshairSize = v, v -> String.format("%.0f", v));
		color("targetvisuals.option.crosshairColor", () -> c.crosshairColor, v -> c.crosshairColor = v, false);
		slider("targetvisuals.option.crosshairOpacity", c.crosshairOpacity, 0.2F, 1.0F,
			v -> c.crosshairOpacity = v, v -> percent(v));
		toggle("targetvisuals.option.crosshairDynamicGap", () -> c.crosshairDynamicGap, v -> c.crosshairDynamicGap = v);
		toggle("targetvisuals.option.armorHud", () -> c.armorHud, v -> c.armorHud = v);
		toggle("targetvisuals.option.playerTrail", () -> c.playerTrail, v -> c.playerTrail = v);
		color("targetvisuals.option.playerTrailColor", () -> c.playerTrailColor, v -> c.playerTrailColor = v, false);
	}

	private void buildWorldRows() {
		Config c = Config.get();
		header("targetvisuals.world.fullbright");
		info("targetvisuals.world.fullbrightHint");
		header("targetvisuals.world.particles");
		slider("targetvisuals.world.particleDensity", c.particleDensity, 0.2F, 1.0F,
			v -> c.particleDensity = v, v -> percent(v));
		header("targetvisuals.world.fog");
		slider("targetvisuals.world.fogDistance", c.fogDistance, 0.3F, 2.0F,
			v -> c.fogDistance = v, v -> String.format("%.2fx", v));
		header("targetvisuals.world.jump");
		toggle("targetvisuals.option.jumpCircle", () -> c.jumpCircle, v -> c.jumpCircle = v);
		cycle("targetvisuals.option.jumpCircleStyle", () -> c.jumpCircleStyle,
			Config.JumpCircleStyle.values(), s -> c.jumpCircleStyle = s);
		color("targetvisuals.option.jumpCircleColor", () -> c.jumpCircleColor, v -> c.jumpCircleColor = v, false);
		slider("targetvisuals.option.jumpCircleSpeed", c.jumpCircleSpeed, 0.4F, 2.5F,
			v -> c.jumpCircleSpeed = v, v -> String.format("%.1fx", v));
		toggle("targetvisuals.option.landingRing", () -> c.landingRing, v -> c.landingRing = v);
		color("targetvisuals.option.landingRingColor", () -> c.landingRingColor, v -> c.landingRingColor = v, false);
		header("targetvisuals.world.movement");
		toggle("targetvisuals.option.sprintParticles", () -> c.sprintParticles, v -> c.sprintParticles = v);
		color("targetvisuals.option.sprintParticleColor", () -> c.sprintParticleColor, v -> c.sprintParticleColor = v, false);
		toggle("targetvisuals.option.footstepDust", () -> c.footstepDust, v -> c.footstepDust = v);
		header("targetvisuals.world.trails");
		toggle("targetvisuals.option.projectileTrails", () -> c.projectileTrails, v -> c.projectileTrails = v);
		color("targetvisuals.option.trailColor", () -> c.trailColor, v -> c.trailColor = v, false);
		cycle("targetvisuals.option.trailStyle", () -> c.trailStyle,
			Config.TrailStyle.values(), s -> c.trailStyle = s);
		header("targetvisuals.world.halo");
		toggle("targetvisuals.option.selfHalo", () -> c.selfHalo, v -> c.selfHalo = v);
		color("targetvisuals.option.haloColor", () -> c.haloColor, v -> c.haloColor = v, false);
		slider("targetvisuals.option.haloSize", c.haloSize, 0.5F, 2.5F,
			v -> c.haloSize = v, v -> String.format("%.1fx", v));
		slider("targetvisuals.option.selfHaloOpacity", c.selfHaloOpacity, 0.2F, 1.0F,
			v -> c.selfHaloOpacity = v, v -> percent(v));
		header("targetvisuals.world.block");
		toggle("targetvisuals.option.blockOverlay", () -> c.blockOverlay, v -> c.blockOverlay = v);
		toggle("targetvisuals.option.blockFill", () -> c.blockFill, v -> c.blockFill = v);
		color("targetvisuals.option.blockOutlineColor", () -> c.blockOutlineColor, v -> c.blockOutlineColor = v, false);
		color("targetvisuals.option.blockFillColor", () -> c.blockFillColor, v -> c.blockFillColor = v, true);
		slider("targetvisuals.option.blockOutlineWidth", c.blockOutlineWidth, 1.0F, 4.0F,
			v -> c.blockOutlineWidth = v, v -> String.format("%.1f", v));
	}

	private void buildEffectsRows() {
		Config c = Config.get();
		header("targetvisuals.effects.screen");
		toggle("targetvisuals.option.noHurtCam", () -> c.noHurtCam, v -> c.noHurtCam = v);
		toggle("targetvisuals.option.hidePumpkin", () -> c.hidePumpkin, v -> c.hidePumpkin = v);
		slider("targetvisuals.option.fireOpacity", c.fireOpacity, 0.0F, 1.0F, v -> c.fireOpacity = v, v -> percent(v));
		slider("targetvisuals.option.waterOpacity", c.waterOpacity, 0.0F, 1.0F, v -> c.waterOpacity = v, v -> percent(v));
		slider("targetvisuals.option.portalOpacity", c.portalOpacity, 0.0F, 1.0F, v -> c.portalOpacity = v, v -> percent(v));
		slider("targetvisuals.option.nauseaOpacity", c.nauseaOpacity, 0.0F, 1.0F, v -> c.nauseaOpacity = v, v -> percent(v));
		header("targetvisuals.effects.hud");
		toggle("targetvisuals.option.speedLines", () -> c.speedLines, v -> c.speedLines = v);
		slider("targetvisuals.option.speedLinesOpacity", c.speedLinesOpacity, 0.1F, 1.0F, v -> c.speedLinesOpacity = v, v -> percent(v));
		toggle("targetvisuals.option.damageFlash", () -> c.damageFlash, v -> c.damageFlash = v);
		slider("targetvisuals.option.damageFlashOpacity", c.damageFlashOpacity, 0.05F, 0.8F, v -> c.damageFlashOpacity = v, v -> percent(v));
		toggle("targetvisuals.option.lowHealthVignette", () -> c.lowHealthVignette, v -> c.lowHealthVignette = v);
		slider("targetvisuals.option.lowHealthThreshold", c.lowHealthThreshold, 1, 10,
			v -> c.lowHealthThreshold = (int) Math.round(v), v -> ((int) Math.round(v)) + " ♥");
		color("targetvisuals.option.lowHealthColor", () -> c.lowHealthColor, v -> c.lowHealthColor = v, false);
		toggle("targetvisuals.option.infoHud", () -> c.infoHud, v -> c.infoHud = v);
		toggle("targetvisuals.option.infoFps", () -> c.infoFps, v -> c.infoFps = v);
		toggle("targetvisuals.option.infoPing", () -> c.infoPing, v -> c.infoPing = v);
		toggle("targetvisuals.option.infoCoords", () -> c.infoCoords, v -> c.infoCoords = v);
		toggle("targetvisuals.option.infoTime", () -> c.infoTime, v -> c.infoTime = v);
		header("targetvisuals.effects.zoom");
		toggle("targetvisuals.option.zoomEnabled", () -> c.zoomEnabled, v -> c.zoomEnabled = v);
		slider("targetvisuals.option.zoomFactor", c.zoomFactor, 1.5F, 6.0F, v -> c.zoomFactor = v, v -> String.format("%.1fx", v));
		toggle("targetvisuals.option.zoomSmooth", () -> c.zoomSmooth, v -> c.zoomSmooth = v);
	}

	private void buildOptimizationRows() {
		Config c = Config.get();
		header("targetvisuals.optimization.title");
		info("targetvisuals.optimization.hint");
		button("targetvisuals.optimization.optimizeNow", () -> {
			ConfigManager.captureSnapshot();
			ConfigManager.applyProfile(ConfigManager.PROFILE_LOW);
			this.rebuildRows();
		});
		header("targetvisuals.optimization.profiles");
		button("targetvisuals.optimization.lowEnd", () -> {
			ConfigManager.captureSnapshot();
			ConfigManager.applyProfile(ConfigManager.PROFILE_LOW);
			this.rebuildRows();
		});
		button("targetvisuals.optimization.balanced", () -> {
			ConfigManager.captureSnapshot();
			ConfigManager.applyProfile(ConfigManager.PROFILE_BALANCED);
			this.rebuildRows();
		});
		button("targetvisuals.optimization.visualQuality", () -> {
			ConfigManager.captureSnapshot();
			ConfigManager.applyProfile(ConfigManager.PROFILE_VISUAL);
			this.rebuildRows();
		});
		button("targetvisuals.optimization.restore", () -> {
			if (ConfigManager.restoreSnapshot()) {
				this.rebuildRows();
			}
		});
		info("targetvisuals.optimization.restoreHint");
	}

	private void buildInterfaceRows() {
		header("targetvisuals.interface.keybinds");
		info("targetvisuals.interface.keybindConfig");
		info("targetvisuals.interface.keybindFullbright");
		info("targetvisuals.interface.keybindZoom");
		header("targetvisuals.interface.compatibility");
		info("targetvisuals.interface.vulkanOk");
		info("targetvisuals.interface.reallyworldOk");
		info("targetvisuals.interface.guiHint");
	}

	private void buildSettingsRows() {
		Config c = Config.get();
		header("targetvisuals.settings.profiles");
		for (String profile : ConfigManager.profiles()) {
			String name = profile;
			button("targetvisuals.settings.profile." + name, () -> {
				ConfigManager.captureSnapshot();
				ConfigManager.applyProfile(name);
				this.rebuildRows();
			});
		}
		info("targetvisuals.settings.activeProfile");
		header("targetvisuals.settings.files");
		info("targetvisuals.settings.configFile");
		button("targetvisuals.screen.reset", () -> {
			Config.reset();
			this.rebuildRows();
		});
		info("targetvisuals.settings.resetHint");
	}

	// ---------- Row helpers ----------

	private void header(String key) {
		Row r = new Row();
		r.type = RowType.HEADER;
		r.key = key;
		rows.add(r);
	}

	private void info(String key) {
		Row r = new Row();
		r.type = RowType.INFO;
		r.key = key;
		rows.add(r);
	}

	private void toggle(String key, BooleanSupplier getter, Consumer<Boolean> setter) {
		Row r = new Row();
		r.type = RowType.TOGGLE;
		r.key = key;
		r.boolGet = getter;
		r.boolSet = setter;
		rows.add(r);
	}

	private void slider(String key, float value, float min, float max, Consumer<Float> setter, Function<Float, String> format) {
		Row r = new Row();
		r.type = RowType.SLIDER;
		r.key = key;
		r.sliderMin = min;
		r.sliderMax = max;
		r.sliderValue = value;
		r.sliderFormat = format;
		r.sliderSet = setter;
		rows.add(r);
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private <E extends Enum<E>> void cycle(String key, Supplier<E> getter, E[] values, Consumer<E> setter) {
		Row r = new Row();
		r.type = RowType.CYCLE;
		r.key = key;
		r.cycleGet = getter;
		r.cycleSet = (Consumer<Enum<?>>) (Consumer) setter;
		r.cycleValues = values;
		rows.add(r);
	}

	private void color(String key, IntSupplier getter, Consumer<Integer> setter, boolean alpha) {
		Row r = new Row();
		r.type = RowType.COLOR;
		r.key = key;
		r.colorGet = getter;
		r.colorSet = setter;
		r.colorAlpha = alpha;
		rows.add(r);
	}

	private void button(String key, Runnable onClick) {
		Row r = new Row();
		r.type = RowType.BUTTON;
		r.key = key;
		r.onClick = onClick;
		rows.add(r);
	}

	private static String percent(float v) {
		return Math.round(v * 100.0F) + "%";
	}

	// ---------- Filtering & scroll ----------

	private List<Row> visibleRows() {
		List<Row> out = new ArrayList<>();
		String q = this.search.getValue().trim().toLowerCase();
		for (Row r : rows) {
			if (q.isEmpty() || r.key.toLowerCase().contains(q)) {
				out.add(r);
			}
		}
		return out;
	}

	private void updateMaxScroll() {
		int visible = Math.max(0, (this.height - 70) / ROW_STEP);
		int total = visibleRows().size() * ROW_STEP;
		this.maxScroll = Math.max(0, total - (this.height - 70));
	}

	// ---------- Rendering ----------

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		this.openAnim = Math.min(1.0F, this.openAnim + partialTick * 3.0F);

		graphics.fill(0, 0, this.width, this.height, GuiStyle.BG_DEEP);
		// Приглушённый фон-сетка.
		graphics.fill(0, 0, this.width, 1, 0x221A1428);
		graphics.fill(0, this.height - 1, this.width, 1, 0x221A1428);
		int grid = 40;
		for (int x = CONTENT_X; x < this.width; x += grid) {
			graphics.fill(x, 0, x + 1, this.height, 0x11FFFFFF);
		}

		// Лента вкладок.
		for (int i = 0; i < this.tabButtons.size(); i++) {
			AbstractWidget btn = this.tabButtons.get(i);
			boolean selected = this.tabTabs.get(i) == this.tab;
			GuiStyle.roundedPanel(graphics, btn.getX(), btn.getY(), btn.getWidth(), btn.getHeight(),
				selected ? 1.0F : 0.55F,
				selected ? GuiStyle.ACCENT : GuiStyle.BG_PANEL,
				selected ? GuiStyle.ACCENT_SOFT : GuiStyle.BORDER);
			graphics.drawCenteredString(this.font, btn.getMessage(), btn.getX() + btn.getWidth() / 2,
				btn.getY() + (btn.getHeight() - 8) / 2, selected ? GuiStyle.TEXT : GuiStyle.TEXT_DIM);
		}

		// Контейнер контента.
		int cx = CONTENT_X;
		int cw = this.width - CONTENT_X - 8;
		int contentTop = 40;
		int contentBottom = this.height - 34;
		graphics.enableScissor(cx, contentTop, cx + cw, contentBottom);

		graphics.pose().pushMatrix();
		graphics.pose().translate(0, (1.0F - this.openAnim) * -12.0F);

		int y = contentTop + (int) ((1.0F - this.openAnim) * 12.0F);
		int idx = 0;
		this.hoveredRow = -1;
		for (Row row : visibleRows()) {
			boolean hovered = mouseX >= cx && mouseX < cx + cw && mouseY >= y && mouseY < y + ROW_H
				&& mouseY >= contentTop && mouseY < contentBottom;
			if (hovered) {
				this.hoveredRow = idx;
			}
			renderRow(graphics, row, cx, y, cw, hovered, idx == dragSliderRow);
			y += ROW_STEP;
			idx++;
		}
		graphics.pose().popMatrix();
		graphics.disableScissor();

		// Поиск.
		this.search.render(graphics, mouseX, mouseY, partialTick);

		// Заголовок.
		graphics.drawCenteredString(this.font, this.title, this.width / 2, 8,
			(int) (GuiStyle.TEXT * this.openAnim));
	}

	private void renderRow(GuiGraphics g, Row r, int x, int y, int w, boolean hovered, boolean dragging) {
		if (hovered) {
			g.fill(x, y, x + w, y + ROW_H, 0x1F9B6CFF);
		}
		switch (r.type) {
			case HEADER -> {
				g.fill(x + 2, y + 4, x + 4, y + ROW_H - 4, GuiStyle.ACCENT);
				g.drawString(this.font, Component.translatable(r.key), x + 10, y + 7, GuiStyle.ACCENT_SOFT, true);
			}
			case INFO -> g.drawString(this.font, Component.translatable(r.key), x + 4, y + 9, GuiStyle.TEXT_DIM, true);
			case TOGGLE -> {
				GuiStyle.toggleSwitch(g, x + w - 70, y + 3, 36, 18, r.boolGet.getAsBoolean(),
					r.boolGet.getAsBoolean() ? 1.0F : 0.0F, GuiStyle.ACCENT);
				g.drawString(this.font, Component.translatable(r.key), x + 4, y + 9,
					hovered ? GuiStyle.TEXT : GuiStyle.TEXT_DIM, true);
			}
			case CYCLE -> {
				Enum<?> current = r.cycleGet.get();
				String val = Component.translatable("targetvisuals.style." + current.name().toLowerCase()).getString();
				g.drawString(this.font, Component.translatable(r.key), x + 4, y + 9,
					hovered ? GuiStyle.TEXT : GuiStyle.TEXT_DIM, true);
				GuiStyle.roundedPanel(g, x + w - 90, y + 4, 86, 18, 0.8F,
					hovered ? GuiStyle.ACCENT : GuiStyle.BG_PANEL, GuiStyle.BORDER);
				g.drawString(this.font, val, x + w - 84, y + 8, GuiStyle.ACCENT_SOFT, true);
			}
			case SLIDER -> {
				float v = r.sliderValue;
				float t = r.sliderMax > r.sliderMin
						? (v - r.sliderMin) / (r.sliderMax - r.sliderMin) : 0.0F;
				g.drawString(this.font, Component.translatable(r.key), x + 4, y + 9,
					hovered ? GuiStyle.TEXT : GuiStyle.TEXT_DIM, true);
				GuiStyle.sliderTrack(g, x + w - 160, y + 12, 150, 6, t, GuiStyle.ACCENT);
				int knobX = (int) (x + w - 160 + t * 150) + 3;
				g.fill(knobX - 4, y + 12, knobX + 4, y + 18, 0xFFE8E8F0);
				g.fill(knobX - 3, y + 13, knobX + 3, y + 17, GuiStyle.ACCENT);
				String text = r.sliderFormat.apply(v);
				g.drawString(this.font, text, x + w - 160, y + 3, GuiStyle.ACCENT_SOFT, true);
			}
			case COLOR -> {
				g.drawString(this.font, Component.translatable(r.key), x + 4, y + 9,
					hovered ? GuiStyle.TEXT : GuiStyle.TEXT_DIM, true);
				int current = r.colorGet.getAsInt();
				int swatchColor = r.colorAlpha ? current : (0xFF000000 | (current & 0xFFFFFF));
				GuiStyle.roundedPanel(g, x + w - 78, y + 4, 74, 18, 0.9F, swatchColor, 0);
				String name = COLOR_NAMES[colorIndex(current, r.colorAlpha)];
				g.drawString(this.font, Component.translatable(name), x + w - 72, y + 8, GuiStyle.TEXT_DIM, true);
			}
			case BUTTON -> {
				g.drawString(this.font, Component.translatable(r.key), x + 4, y + 9,
					hovered ? GuiStyle.TEXT : GuiStyle.TEXT_DIM, true);
				GuiStyle.roundedPanel(g, x + w - 110, y + 4, 106, 18, hovered ? 1.0F : 0.7F,
					hovered ? GuiStyle.ACCENT : GuiStyle.BG_PANEL, GuiStyle.BORDER);
				g.drawString(this.font, Component.translatable(r.key), x + w - 100, y + 8,
					hovered ? GuiStyle.TEXT : GuiStyle.ACCENT_SOFT, true);
			}
		}
	}

	private static int colorIndex(int color, boolean withAlpha) {
		int rgb = color & 0xFFFFFF;
		for (int i = 0; i < COLOR_PRESETS.length; i++) {
			if ((COLOR_PRESETS[i] & 0xFFFFFF) == rgb) {
				return i;
			}
		}
		return 0;
	}

	// ---------- Input ----------

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		this.scrollY = (int) Math.max(0, Math.min(this.maxScroll, this.scrollY - scrollY * 20));
		return true;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mouseX = event.x();
		double mouseY = event.y();
		if (this.search.mouseClicked(event, false)) {
			this.setFocused(this.search);
			return true;
		}
		int cx = CONTENT_X;
		int cw = this.width - CONTENT_X - 8;
		int contentTop = 40;
		if (mouseX >= cx && mouseX < cx + cw && mouseY >= contentTop && mouseY < this.height - 34) {
			int relY = (int) mouseY - contentTop + this.scrollY;
			int idx = relY / ROW_STEP;
			List<Row> visible = visibleRows();
			if (idx >= 0 && idx < visible.size()) {
				Row row = visible.get(idx);
				switch (row.type) {
					case TOGGLE -> {
						row.boolSet.accept(!row.boolGet.getAsBoolean());
						Config.save();
					}
					case CYCLE -> {
						Enum<?> current = row.cycleGet.get();
						int i = 0;
						for (int k = 0; k < row.cycleValues.length; k++) {
							if (row.cycleValues[k] == current) {
								i = k;
								break;
							}
						}
						Enum<?> next = row.cycleValues[(i + 1) % row.cycleValues.length];
						row.cycleSet.accept(next);
						Config.save();
					}
					case COLOR -> {
						int cur = colorIndex(row.colorGet.getAsInt(), row.colorAlpha);
						int next = (cur + 1) % COLOR_PRESETS.length;
						int color = COLOR_PRESETS[next];
						color = row.colorAlpha ? (0x40000000 | (color & 0xFFFFFF)) : (0xFF000000 | (color & 0xFFFFFF));
						row.colorSet.accept(color);
						Config.save();
					}
					case SLIDER -> {
						this.dragSliderRow = idx;
						applySlider(row, (float) mouseX);
					}
					case BUTTON -> row.onClick.run();
					default -> {
					}
				}
				return true;
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	private void applySlider(Row row, float mouseX) {
		int cx = CONTENT_X;
		int cw = this.width - CONTENT_X - 8;
		float trackX = cx + cw - 160;
		float t = (mouseX - trackX) / 150.0F;
		t = Math.max(0.0F, Math.min(1.0F, t));
		float v = row.sliderMin + t * (row.sliderMax - row.sliderMin);
		row.sliderValue = v;
		row.sliderSet.accept(v);
		Config.save();
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
		if (this.dragSliderRow >= 0) {
			List<Row> visible = visibleRows();
			if (this.dragSliderRow < visible.size()) {
				applySlider(visible.get(this.dragSliderRow), (float) event.x());
			}
			return true;
		}
		return super.mouseDragged(event, dragX, dragY);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		this.dragSliderRow = -1;
		return super.mouseReleased(event);
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		if (this.search.isFocused()) {
			return this.search.charTyped(event);
		}
		return super.charTyped(event);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (this.search.isFocused()) {
			return this.search.keyPressed(event);
		}
		if (event.isEscape() && this.shouldCloseOnEsc()) {
			this.onClose();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void onClose() {
		Config.save();
		this.minecraft.setScreen(this.parent);
	}
}
