package com.targetvisuals;

import com.targetvisuals.config.Config;

import net.fabricmc.api.ModInitializer;

import net.minecraft.resources.Identifier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * TargetVisuals — клиентский визуальный мод для Minecraft 1.21.11 (Fabric).
 *
 * <p>Только косметика: никаких преимуществ в геймплее, хитбоксов, ESP,
 * предсказаний траекторий и прочего, что запрещено на ReallyWorld.
 * Рендер построен исключительно на ванильных RenderType/пайплайнах,
 * поэтому совместим с VulkanMod.</p>
 */
public class TargetVisualsMod implements ModInitializer {
	public static final String MOD_ID = "targetvisuals";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		Config.load();
		LOGGER.info("TargetVisuals {} загружен — визуальные эффекты готовы к работе", getVersion());
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	public static String getVersion() {
		return "1.0.0";
	}
}
