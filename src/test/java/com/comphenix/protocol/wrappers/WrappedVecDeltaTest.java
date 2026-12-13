package com.comphenix.protocol.wrappers;

import java.util.List;

import com.comphenix.protocol.BukkitInitialization;
import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.events.PacketContainer;

import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundMoveEntityPacket;
import net.minecraft.network.protocol.game.VecDelta;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class WrappedVecDeltaTest {

    @BeforeAll
    public static void beforeClass() {
        BukkitInitialization.initializeAll();
    }

    @Test
    public void testLinear() {
        WrappedVecDelta delta = WrappedVecDelta.linear((short) 1, (short) -2, (short) 4096);

        assertFalse(delta.isStepped());
        assertEquals(1, delta.getDeltaX());
        assertEquals(-2, delta.getDeltaY());
        assertEquals(4096, delta.getDeltaZ());
        assertThrows(IllegalStateException.class, delta::getSteps);

        assertEquals(new VecDelta.Linear((short) 1, (short) -2, (short) 4096), delta.getHandle());
    }

    @Test
    public void testStepped() {
        List<WrappedVecDelta.Step> steps = List.of(
                new WrappedVecDelta.Step((short) 10, (short) 0, (short) -10, 1),
                new WrappedVecDelta.Step((short) 5, (short) 6, (short) 7, 3));
        WrappedVecDelta delta = WrappedVecDelta.stepped(steps);

        assertTrue(delta.isStepped());
        assertEquals(steps, delta.getSteps());
        assertThrows(IllegalStateException.class, delta::getDeltaX);

        VecDelta handle = (VecDelta) delta.getHandle();
        assertEquals(2, handle.stepCount());
        assertTrue(handle.hasDeltaX());
    }

    @Test
    public void testSteppedRequiresSteps() {
        assertThrows(IllegalArgumentException.class, () -> WrappedVecDelta.stepped(List.of()));
    }

    @Test
    public void testEquality() {
        WrappedVecDelta first = WrappedVecDelta.linear((short) 1, (short) 2, (short) 3);
        WrappedVecDelta second = WrappedVecDelta.fromHandle(new VecDelta.Linear((short) 1, (short) 2, (short) 3));

        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
        assertNotEquals(first, WrappedVecDelta.linear((short) 1, (short) 2, (short) 4));
    }

    @Test
    public void testRelativeMovePacket() {
        PacketContainer packet = new PacketContainer(PacketType.Play.Server.REL_ENTITY_MOVE);
        packet.getIntegers().write(0, 123);
        packet.getBooleans().write(0, true);

        WrappedVecDelta delta = WrappedVecDelta.linear((short) 100, (short) 200, (short) -300);
        packet.getVecDeltas().write(0, delta);

        assertEquals(1, packet.getVecDeltas().size());
        assertEquals(delta, packet.getVecDeltas().read(0));
        assertEquals(123, packet.getIntegers().read(0));
        assertTrue(packet.getBooleans().read(0));
    }

    @Test
    public void testSteppedRelativeMovePacketRoundTrip() {
        PacketContainer packet = new PacketContainer(PacketType.Play.Server.REL_ENTITY_MOVE);
        packet.getIntegers().write(0, 7);
        packet.getBooleans().write(0, true);

        WrappedVecDelta delta = WrappedVecDelta.stepped(List.of(
                new WrappedVecDelta.Step((short) 1, (short) 2, (short) 3, 1),
                new WrappedVecDelta.Step((short) -4, (short) 5, (short) -6, 2)));
        packet.getVecDeltas().write(0, delta);

        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        ClientboundMoveEntityPacket.Pos.STREAM_CODEC.encode(buf, (ClientboundMoveEntityPacket.Pos) packet.getHandle());
        ClientboundMoveEntityPacket.Pos decoded = ClientboundMoveEntityPacket.Pos.STREAM_CODEC.decode(buf);

        PacketContainer roundTrip = PacketContainer.fromPacket(decoded);
        assertEquals(delta.getSteps(), roundTrip.getVecDeltas().read(0).getSteps());
        assertEquals(7, roundTrip.getIntegers().read(0));
        assertTrue(roundTrip.getBooleans().read(0));
    }

    @Test
    public void testLegacyShortsOnRelativeMovePacket() {
        PacketContainer packet = new PacketContainer(PacketType.Play.Server.REL_ENTITY_MOVE_LOOK);
        packet.getVecDeltas().write(0, WrappedVecDelta.linear((short) 0, (short) 0, (short) 0));
        var shorts = packet.getShorts();
        assertEquals(3, shorts.size());
        assertEquals(3, shorts.getFields().size());
        assertEquals(short.class, shorts.getField(0).getType());
        assertSame(packet.getHandle(), shorts.getTarget());
        assertNull(shorts.readSafely(3));
        assertDoesNotThrow(() -> shorts.writeSafely(3, (short) 4));
        assertDoesNotThrow(shorts::writeDefaults);
        shorts.write(0, (short) 1).write(1, (short) -2).write(2, (short) 3);
        assertEquals(List.of((short) 1, (short) -2, (short) 3), packet.getShorts().getValues());
        assertEquals(-2, packet.getVecDeltas().read(0).getDeltaY());

        PacketContainer other = new PacketContainer(PacketType.Play.Server.REL_ENTITY_MOVE_LOOK);
        shorts.withTarget(other.getHandle()).write(1, (short) 45);
        assertEquals(45, other.getVecDeltas().read(0).getDeltaY());
        assertEquals((short) -2, shorts.read(1));

        packet.getVecDeltas().write(0, WrappedVecDelta.stepped(List.of(
                new WrappedVecDelta.Step((short) 1, (short) 0, (short) 0, 1))));
        assertEquals(0, packet.getShorts().size());
        assertEquals(0, shorts.size());
        assertTrue(shorts.getFields().isEmpty());
        assertNull(shorts.readSafely(0));
        shorts.writeSafely(0, (short) 42);
        assertEquals(1, packet.getVecDeltas().size());
        assertTrue(packet.getVecDeltas().read(0).isStepped());
        assertEquals((short) 45, shorts.withTarget(other.getHandle()).read(1));
        assertEquals(0, other.getShorts().withTarget(packet.getHandle()).size());
    }
}
