package yolo_lib;

import net.fabricmc.api.ModInitializer;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import yolo_lib.http.YoloHttp;

public class YoloLib implements ModInitializer {
	public static final String MOD_ID = "yolo-lib";

	/** id мода, которому библиотека поставляет HTTP-классы. */
	public static final String HTTP_GOOD_OLD_MOD_ID = "httpgoodoldmod";

	// This logger is used to write text to the console and the log file.
	// It is considered best practice to use your mod id as the logger's name.
	// That way, it's clear which mod wrote info, warnings, and errors.
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		// This code runs as soon as Minecraft is in a mod-load-ready state.
		// However, some things (like resources) may still be uninitialized.
		// Proceed with mild caution.

		boolean librariesOk = YoloHttp.verifyLibraries();

		if (FabricLoader.getInstance().isModLoaded(HTTP_GOOD_OLD_MOD_ID)) {
			if (librariesOk) {
				LOGGER.info("{} detected: Apache HttpClient is provided by {}", HTTP_GOOD_OLD_MOD_ID, MOD_ID);
			} else {
				throw new IllegalStateException(HTTP_GOOD_OLD_MOD_ID
						+ " requires Apache HttpClient, but bundled libraries failed to load. See log above.");
			}
		}
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
