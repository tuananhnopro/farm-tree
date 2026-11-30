package com.example.autosprucefarmer;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class AutoSpruceFarmer implements ModInitializer {
    public static final String MOD_ID = "autosprucefarmer";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        LOGGER.info("Auto Spruce Farmer loaded.");
    }
}
