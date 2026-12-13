package com.comphenix.protocol.events;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.comphenix.protocol.reflect.StructureModifier;
import com.comphenix.protocol.reflect.accessors.FieldAccessor;
import com.comphenix.protocol.utility.MinecraftReflection;
import com.comphenix.protocol.wrappers.WrappedPositionMoveRotation;
import com.comphenix.protocol.wrappers.WrappedPositionPath;
import com.comphenix.protocol.wrappers.WrappedVecDelta;

import org.bukkit.util.Vector;

/** Legacy field views for movement packets split into paths and rotations in 26.3. */
final class MovementModifiers<T> extends StructureModifier<T> {
    private static final Class<?> DELTA = MinecraftReflection.getVecDeltaClass().orElse(void.class);
    private static final Class<?> PATH = MinecraftReflection.getPositionPathClass().orElse(void.class);
    private static final Class<?> SYNC = MinecraftReflection.getMinecraftClass("network.protocol.game.ClientboundEntityPositionSyncPacket");

    private static final class Linear {
        static final Class<?> TYPE = WrappedVecDelta.linear((short) 0, (short) 0, (short) 0).getHandle().getClass();
        static final List<FieldAccessor> AXES = StructureModifier.forClass(TYPE).withType(short.class).getFields();
    }

    private final FieldAccessor deltaField;

    private MovementModifiers(StructureModifier<?> source, Class<?> type, List<FieldAccessor> fields,
                              FieldAccessor deltaField) {
        initialize(source.getTargetType(), type, fields, Map.of(), null, null);
        this.deltaField = deltaField;
        target = source.getTarget();
    }

    private MovementModifiers(MovementModifiers<T> source, Object target) {
        initialize(source);
        this.deltaField = source.deltaField;
        this.target = target;
    }

    @Override
    public StructureModifier<T> withTarget(Object target) {
        return new MovementModifiers<>(this, target);
    }

    // A packet can switch between linear and stepped deltas while a plugin holds this view.
    private boolean hasSteps() {
        if (deltaField == null || target == null) {
            return false;
        }
        Object value = deltaField.get(target);
        return value != null && !Linear.TYPE.isInstance(value);
    }

    @Override
    public int size() {
        return hasSteps() ? 0 : super.size();
    }

    @Override
    public List<FieldAccessor> getFields() {
        return hasSteps() ? List.of() : super.getFields();
    }

    @Override
    protected FieldAccessor findFieldAccessor(int index) {
        return hasSteps() ? null : super.findFieldAccessor(index);
    }

    static StructureModifier<Short> delta(StructureModifier<?> source, StructureModifier<Short> empty) {
        StructureModifier<Object> deltas = source.withType(DELTA);
        if (deltas.size() == 0) {
            return empty;
        }
        FieldAccessor delta = deltas.getFields().get(0);
        List<FieldAccessor> axes = new ArrayList<>(3);
        for (FieldAccessor axis : Linear.AXES) {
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
                        FieldAccessor component = Linear.AXES.get(i);
                        if (component == axis) {
                            xyz[i] = (short) value;
                        } else if (current != null) {
                            xyz[i] = (short) component.get(current);
                        }
                    }
                    delta.set(packet, WrappedVecDelta.linear(xyz[0], xyz[1], xyz[2]).getHandle());
                }

                @Override
                public Field getField() {
                    return axis.getField();
                }
            });
        }
        return new MovementModifiers<>(source, short.class, axes, delta);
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
                Vector end = WrappedPositionPath.fromHandle(current).getEndPosition();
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
                Vector end = movement.getPosition();
                Object current = path.get(packet);
                // A rotation-only edit must retain all steps and path flags.
                if (current == null || !WrappedPositionPath.fromHandle(current).getEndPosition().equals(end)) {
                    path.set(packet, WrappedPositionPath.linear(end).getHandle());
                }
                angles.get(0).set(packet, movement.getYRot());
                angles.get(1).set(packet, movement.getXRot());
            }

            @Override
            public Field getField() {
                return path.getField();
            }
        };
        return new MovementModifiers<>(source, PATH, List.of(position), null);
    }
}
