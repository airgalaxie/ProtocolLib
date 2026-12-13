package com.comphenix.protocol.wrappers;

import com.comphenix.protocol.reflect.StructureModifier;
import com.comphenix.protocol.reflect.accessors.Accessors;
import com.comphenix.protocol.reflect.accessors.ConstructorAccessor;
import com.comphenix.protocol.utility.MinecraftReflection;
import com.google.common.primitives.Longs;

/**
 * Wrapper representing the signature data associated to signed data by the player. This includes signed chat messages
 * and login encryption acknowledgments. Since 26.4, standalone conversions use a local handle.
 * Minecraft no longer has a corresponding packet field or native signature pair.
 */
public class WrappedSaltedSignature extends AbstractWrapper {

    private static ConstructorAccessor CONSTRUCTOR;

    private final StructureModifier<Object> modifier;

    /**
     * Construct a wrapper from a native or local handle
     * 
     * @param handle NMS Signature object
     */
    public WrappedSaltedSignature(Object handle) {
        super(signatureType());

        this.setHandle(handle);
        this.modifier = StructureModifier.forClass(getHandleType()).withTarget(handle);
    }

    /**
     * Construct a wrapper and handle containing the given values
     * @param salt salt/nonce for this signature
     * @param signature binary cryptographic signature
     */
    public WrappedSaltedSignature(long salt, byte[] signature) {
        super(signatureType());

        if (CONSTRUCTOR == null) {
            CONSTRUCTOR = Accessors.getConstructorAccessor(
                this.getHandleType(),
                Long.TYPE, byte[].class);
        }

        this.setHandle(CONSTRUCTOR.invoke(salt, signature));
        this.modifier = StructureModifier.forClass(getHandleType()).withTarget(this.handle);
    }

    private static Class<?> signatureType() {
        Class<?> handleType = MinecraftReflection.getSaltedSignatureClass();
        return handleType != null ? handleType : LocalSignature.class;
    }

    private static final class LocalSignature {
        private long salt;
        private byte[] signature;

        private LocalSignature(long salt, byte[] signature) {
            this.salt = salt;
            this.signature = signature;
        }
    }

    /**
     * @return if a cryptographic signature data is present
     */
    public boolean isSigned() {
        return getSignature().length > 0;
    }

    /**
     * @return cryptographic salt/nonce
     */
    public long getSalt() {
        return (long) modifier.withType(Long.TYPE).read(0);
    }

    /**
     * @param salt cryptographic salt/nonce
     */
    public void setSalt(long salt) {
        modifier.withType(Long.TYPE).write(0, salt);
    }

    /**
     * @return binary signature data associated to the salt and message 
     */
    public byte[] getSignature() {
        return modifier.<byte[]>withType(byte[].class).read(0);
    }

    /**
     * @param signature binary signature data associated to the salt and message
     */
    public void setSignature(byte[] signature) {
        modifier.<byte[]>withType(byte[].class).write(0, signature);
    }

    /**
     * @return the long salt represented in 8 bytes
     */
    public byte[] getSaltBytes() {
        return Longs.toByteArray(getSalt());
    }
}
