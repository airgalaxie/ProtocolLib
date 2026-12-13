package com.comphenix.protocol.wrappers;

import java.util.concurrent.ThreadLocalRandom;

import com.comphenix.protocol.BukkitInitialization;
import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.events.PacketContainer;
import com.comphenix.protocol.utility.MinecraftReflection;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WrappedSaltedSignatureTest {

    @BeforeAll
    static void initializeBukkit() {
        BukkitInitialization.initializeAll();
    }

    @Test
    void testLoginSignature() {
        Class<?> saltedSignatureClass = MinecraftReflection.getSaltedSignatureClass();

        long salt = ThreadLocalRandom.current().nextLong();
        byte[] signature = new byte[512];
        ThreadLocalRandom.current().nextBytes(signature);

        // test key data conversion
        WrappedSaltedSignature loginSignature = new WrappedSaltedSignature(salt, signature);

        Object handle = loginSignature.getHandle();
        if (saltedSignatureClass != null) {
            assertTrue(saltedSignatureClass.isInstance(handle));
        } else {
            assertFalse(handle.getClass().getName().startsWith("net.minecraft."));
        }

        assertTrue(loginSignature.isSigned());
        assertArrayEquals(signature, loginSignature.getSignature());
        assertEquals(salt, loginSignature.getSalt());

        // test key data unwrapping
        WrappedSaltedSignature unwrapped = BukkitConverters.getWrappedSignatureConverter().getSpecific(handle);
        assertNotNull(unwrapped);
        assertTrue(unwrapped.isSigned());
        assertEquals(loginSignature.getSalt(), unwrapped.getSalt());
        assertArrayEquals(loginSignature.getSignature(), unwrapped.getSignature());
        assertArrayEquals(loginSignature.getSaltBytes(), unwrapped.getSaltBytes());

        // test key data wrapping
        Object wrappedData = BukkitConverters.getWrappedSignatureConverter().getGeneric(loginSignature);
        assertSame(handle, wrappedData);

        WrappedSaltedSignature wrappedSignature = BukkitConverters.getWrappedSignatureConverter().getSpecific(wrappedData);
        assertNotNull(wrappedSignature);
        assertEquals(loginSignature.getSalt(), wrappedSignature.getSalt());
        assertArrayEquals(loginSignature.getSignature(), wrappedSignature.getSignature());
        assertArrayEquals(loginSignature.getSaltBytes(), wrappedSignature.getSaltBytes());
    }

    @Test
    void testSignedMessageWithoutSignature() {
        Class<?> saltedSignatureClass = MinecraftReflection.getSaltedSignatureClass();
        if (saltedSignatureClass == null) {
            assertEquals(0, new PacketContainer(PacketType.Play.Server.CHAT).getSignatures().size());
            assertEquals(0, new PacketContainer(PacketType.Login.Server.ENCRYPTION_BEGIN).getLoginSignatures().size());
        }

        long salt = ThreadLocalRandom.current().nextLong();
        byte[] signature = {};

        // test key data conversion
        WrappedSaltedSignature loginSignature = new WrappedSaltedSignature(salt, signature);

        Object handle = loginSignature.getHandle();
        if (saltedSignatureClass != null) {
            assertTrue(saltedSignatureClass.isInstance(handle));
        } else {
            assertFalse(handle.getClass().getName().startsWith("net.minecraft."));
        }

        assertFalse(loginSignature.isSigned());
        assertArrayEquals(signature, loginSignature.getSignature());
        assertEquals(salt, loginSignature.getSalt());

        // test key data unwrapping
        WrappedSaltedSignature unwrapped = BukkitConverters.getWrappedSignatureConverter().getSpecific(handle);
        assertNotNull(unwrapped);
        assertFalse(unwrapped.isSigned());
        assertEquals(loginSignature.getSalt(), unwrapped.getSalt());
        assertArrayEquals(loginSignature.getSignature(), unwrapped.getSignature());
        assertArrayEquals(loginSignature.getSaltBytes(), unwrapped.getSaltBytes());

        // test key data wrapping
        Object wrappedData = BukkitConverters.getWrappedSignatureConverter().getGeneric(loginSignature);
        assertSame(handle, wrappedData);

        WrappedSaltedSignature wrappedSignature = BukkitConverters.getWrappedSignatureConverter().getSpecific(wrappedData);
        assertNotNull(wrappedSignature);
        assertEquals(loginSignature.getSalt(), wrappedSignature.getSalt());
        assertArrayEquals(loginSignature.getSignature(), wrappedSignature.getSignature());
        assertArrayEquals(loginSignature.getSaltBytes(), wrappedSignature.getSaltBytes());
    }
}
