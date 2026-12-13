package com.comphenix.protocol.utility;

import net.minecraft.SharedConstants;

public class MinecraftReflectionTestUtil {

    public static final String RELEASE_TARGET = SharedConstants.getCurrentVersion().name();
    public static final String NMS = "net.minecraft";
    public static final String OBC = "org.bukkit.craftbukkit";

    public static void init() {
        MinecraftReflection.setMinecraftPackage(NMS, OBC);
        MinecraftVersion.setCurrentVersion(new MinecraftVersion(RELEASE_TARGET));
    }
}
