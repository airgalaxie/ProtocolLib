package com.comphenix.protocol.wrappers;

import java.util.concurrent.ThreadLocalRandom;

import com.comphenix.protocol.BukkitInitialization;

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
        long salt = ThreadLocalRandom.current().nextLong();
        byte[] signature = new byte[512];
        ThreadLocalRandom.current().nextBytes(signature);

        // test key data conversion
        WrappedSaltedSignature loginSignature = new WrappedSaltedSignature(salt, signature);

        Object handle = loginSignature.getHandle();
        Object data = MinecraftReflection.getSaltedSignatureClass().cast(handle);

        assertArrayEquals(signature, loginSignature.getSignature());
        assertEquals(salt, loginSignature.getSalt());

        // test key data unwrapping
        WrappedSaltedSignature unwrapped = BukkitConverters.getWrappedSignatureConverter().getSpecific(data);
        assertNotNull(unwrapped);
        assertTrue(unwrapped.isSigned());
        assertEquals(loginSignature.getSalt(), unwrapped.getSalt());
        assertArrayEquals(loginSignature.getSignature(), unwrapped.getSignature());
        assertArrayEquals(loginSignature.getSaltBytes(), unwrapped.getSaltBytes());

        // test key data wrapping
        Object wrappedData = BukkitConverters.getWrappedSignatureConverter().getGeneric(loginSignature);
        WrappedSaltedSignature wrapped = new WrappedSaltedSignature(wrappedData);

        assertTrue(wrapped.isSigned());
        assertEquals(loginSignature.getSalt(), wrapped.getSalt());
        assertArrayEquals(loginSignature.getSignature(), wrapped.getSignature());
        assertArrayEquals(loginSignature.getSaltBytes(), wrapped.getSaltBytes());
    }

    @Test
    void testSignedMessageWithoutSignature() {
        long salt = ThreadLocalRandom.current().nextLong();
        byte[] signature = {};

        // test key data conversion
        WrappedSaltedSignature loginSignature = new WrappedSaltedSignature(salt, signature);

        Object handle = loginSignature.getHandle();
        Object data = MinecraftReflection.getSaltedSignatureClass().cast(handle);

        assertArrayEquals(signature, loginSignature.getSignature());
        assertEquals(salt, loginSignature.getSalt());

        // test key data unwrapping
        WrappedSaltedSignature unwrapped = BukkitConverters.getWrappedSignatureConverter().getSpecific(data);
        assertNotNull(unwrapped);
        assertFalse(unwrapped.isSigned());
        assertEquals(loginSignature.getSalt(), unwrapped.getSalt());
        assertArrayEquals(loginSignature.getSignature(), unwrapped.getSignature());
        assertArrayEquals(loginSignature.getSaltBytes(), unwrapped.getSaltBytes());

        // test key data wrapping
        Object wrappedData = BukkitConverters.getWrappedSignatureConverter().getGeneric(loginSignature);
        WrappedSaltedSignature wrapped = new WrappedSaltedSignature(wrappedData);

        assertFalse(wrapped.isSigned());
        assertEquals(loginSignature.getSalt(), wrapped.getSalt());
        assertArrayEquals(loginSignature.getSignature(), wrapped.getSignature());
        assertArrayEquals(loginSignature.getSaltBytes(), wrapped.getSaltBytes());
    }
}
