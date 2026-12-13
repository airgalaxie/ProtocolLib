package com.comphenix.protocol.injector.packet;

import java.util.HashSet;
import java.util.Set;
import java.util.List;

import com.comphenix.protocol.BukkitInitialization;
import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.utility.MinecraftVersion;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class PacketRegistryTests {

	@BeforeAll
	public static void beforeAll() {
		BukkitInitialization.initializeAll();
	}

	@Test
	public void testRegistryInit() {
		PacketRegistry.reset();
		// completing without exception
		PacketRegistry.initialize();
	}

	@Test
	public void testAllPacketsRegistered() {
		Set<PacketType> expectedMissing = new HashSet<>();
		if (!MinecraftVersion.v26_4.atOrAbove()) {
			expectedMissing.addAll(List.of(PacketType.Play.Server.ADD_ENTITY_MOTION,
					PacketType.Configuration.Server.COMMANDS, PacketType.Login.Server.APPLY_OPTIONS,
					PacketType.Login.Client.OPTIONS_APPLIED));
		}
		if (!MinecraftVersion.v26_3.atOrAbove()) {
			expectedMissing.addAll(List.of(PacketType.Play.Client.PUNCH, PacketType.Play.Server.SWING_ANIMATION,
					PacketType.Play.Server.ADD_TRANSIENT_BLOCK, PacketType.Play.Server.POST_EFFECTS,
					PacketType.Configuration.Server.POST_EFFECTS));
		}
		Set<PacketType> missing = new HashSet<>();
		for (PacketType type : PacketType.values()) {
			if (type.isDeprecated()) {
				continue;
			}
			if (!PacketRegistry.tryGetPacketClass(type).isPresent()) {
				missing.add(type);
			}
		}
		assertEquals(expectedMissing, missing);
	}
}
