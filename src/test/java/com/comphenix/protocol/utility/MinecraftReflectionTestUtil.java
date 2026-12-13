package com.comphenix.protocol.utility;

public class MinecraftReflectionTestUtil {

    public static final String RELEASE_TARGET = org.bukkit.craftbukkit.util.Versioning.getBukkitVersion().split("-")[0];
    public static final String NMS = "net.minecraft";
    public static final String OBC = "org.bukkit.craftbukkit";

    public static void init() {
        MinecraftReflection.setMinecraftPackage(NMS, OBC);
        MinecraftVersion.setCurrentVersion(new MinecraftVersion(RELEASE_TARGET));
    }
}
