package com.comphenix.protocol.events;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.comphenix.protocol.reflect.StructureModifier;
import com.comphenix.protocol.reflect.accessors.Accessors;
import com.comphenix.protocol.reflect.accessors.ConstructorAccessor;
import com.comphenix.protocol.reflect.accessors.FieldAccessor;
import com.comphenix.protocol.reflect.accessors.MethodAccessor;
import com.comphenix.protocol.utility.MinecraftReflection;
import com.comphenix.protocol.wrappers.BukkitConverters;
import com.comphenix.protocol.wrappers.WrappedPositionMoveRotation;
import org.bukkit.util.Vector;

/** Legacy field views for movement packets split into paths and rotations in 26.3. */
final class MovementModifiers<T> extends StructureModifier<T> {
    private static final Class<?> DELTA = MinecraftReflection.getMinecraftClass("network.protocol.game.VecDelta");
    private static final Class<?> LINEAR = MinecraftReflection.getMinecraftClass("network.protocol.game.VecDelta$Linear");
    private static final ConstructorAccessor NEW_DELTA = Accessors.getConstructorAccessor(LINEAR,
            short.class, short.class, short.class);
    private static final List<FieldAccessor> AXES = new StructureModifier<>(LINEAR).withType(short.class).getFields();
    private static final Class<?> SYNC = MinecraftReflection.getMinecraftClass("network.protocol.game.ClientboundEntityPositionSyncPacket");
    private static final Class<?> PATH = MinecraftReflection.getMinecraftClass("world.entity.PositionPath");
    private static final MethodAccessor END = Accessors.getMethodAccessor(PATH, "endPosition");
    private static final MethodAccessor OF = Accessors.getMethodAccessor(PATH, "of", MinecraftReflection.getVec3DClass());

    private MovementModifiers(StructureModifier<?> source, Class<?> type, List<FieldAccessor> fields) {
        initialize(source.getTargetType(), type, fields, Map.of(), null, new HashMap<>());
        target = source.getTarget();
    }

    static StructureModifier<Short> delta(StructureModifier<?> source, StructureModifier<Short> empty) {
        StructureModifier<Object> deltas = source.withType(DELTA);
        if (deltas.size() == 0) {
            return empty;
        }
        FieldAccessor delta = deltas.getFields().get(0);
        Object value = delta.get(source.getTarget());
        if (value != null && !LINEAR.isInstance(value)) {
            return empty; // A stepped path cannot be represented by three shorts.
        }
        List<FieldAccessor> axes = new ArrayList<>(3);
        for (FieldAccessor axis : AXES) {
            axes.add(new FieldAccessor() {
                @Override
                public Object get(Object packet) {
                    Object current = delta.get(packet);
                    return current == null ? (short) 0 : axis.get(current);
                }

                @Override
                public void set(Object packet, Object value) {
                    // Replace the record on every write. VecDelta.ZERO may be shared by packets.
                    Object current = delta.get(packet);
                    short[] xyz = new short[3];
                    for (int i = 0; i < xyz.length; i++) {
                        FieldAccessor component = AXES.get(i);
                        if (component == axis) {
                            xyz[i] = (short) value;
                        } else if (current != null) {
                            xyz[i] = (short) component.get(current);
                        }
                    }
                    delta.set(packet, NEW_DELTA.invoke(xyz[0], xyz[1], xyz[2]));
                }

                @Override
                public Field getField() {
                    return axis.getField();
                }
            });
        }
        return new MovementModifiers<>(source, short.class, axes);
    }

    static boolean isPositionSync(Object packet) {
        return SYNC.isInstance(packet);
    }

    static StructureModifier<WrappedPositionMoveRotation> position(StructureModifier<?> source) {
        FieldAccessor path = source.withType(PATH).getFields().get(0);
        List<FieldAccessor> angles = source.withType(float.class).getFields();
        FieldAccessor position = new FieldAccessor() {
            @Override
            public Object get(Object packet) {
                Object current = path.get(packet);
                if (current == null) {
                    return null;
                }
                Vector end = BukkitConverters.getVectorConverter().getSpecific(END.invoke(current));
                return WrappedPositionMoveRotation.create(end, new Vector(),
                        (float) angles.get(0).get(packet), (float) angles.get(1).get(packet));
            }

            @Override
            public void set(Object packet, Object value) {
                WrappedPositionMoveRotation movement = (WrappedPositionMoveRotation) value;
                if (movement == null) {
                    path.set(packet, null);
                    return;
                }
                Object end = BukkitConverters.getVectorConverter().getGeneric(movement.getPosition());
                path.set(packet, OF.invoke(null, end));
                angles.get(0).set(packet, movement.getYRot());
                angles.get(1).set(packet, movement.getXRot());
            }

            @Override
            public Field getField() {
                return path.getField();
            }
        };
        return new MovementModifiers<>(source, MinecraftReflection.getPositionMoveRotationClass(), List.of(position));
    }
}
