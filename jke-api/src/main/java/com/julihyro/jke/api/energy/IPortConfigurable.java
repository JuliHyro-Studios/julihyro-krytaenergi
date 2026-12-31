package com.julihyro.jke.api.energy;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Implemented by blocks or block entities that expose configurable per-face IO ports
 * for one or more {@link PortType}s (including optional hierarchical child sub-ports).
 *
 * <p>Root ports (such as {@link PortType#ENERGY} and {@link PortType#ITEM}) appear in Wrench modes
 * and Side Config tabs. Child sub-ports supported by a block (queried via
 * {@link #getSupportedChildPortTypes(PortType)}) are cycled seamlessly inside their parent port
 * after the parent's own modes, without requiring separate top-level tabs or hardcoding.
 *
 * <p>Addons can override {@link #getAllowedPortModes(PortType)} to restrict any parent or child
 * port to a custom subset of modes (for example, IN-only, OUT-only, or full INPUT/OUTPUT).
 */
public interface IPortConfigurable {
    /**
     * @return {@code true} if this block supports configuring the given {@link PortType}.
     */
    boolean supportsPortType(PortType type);

    /**
     * @return the set of allowed {@link PortMode}s for {@code type}.
     * Defaults to all modes ({@code DISABLED}, {@code INPUT}, {@code OUTPUT}) for both parent and child ports.
     */
    default Set<PortMode> getAllowedPortModes(PortType type) {
        return EnumSet.allOf(PortMode.class);
    }

    /**
     * @return {@code true} if {@code mode} is permitted on {@code type} for this block.
     */
    default boolean isPortModeAllowed(PortType type, PortMode mode) {
        return mode != null && getAllowedPortModes(type).contains(mode);
    }

    /**
     * @return the current {@link PortMode} configured on {@code face} for {@code type}.
     */
    PortMode getPortMode(PortType type, JkeFace face);

    /**
     * Updates the {@link PortMode} on {@code face} for {@code type}.
     * Implementations must persist the change, invalidate capabilities, notify neighbors,
     * and sync to clients so world 4-corner port brackets and Side Config UI tiles always match.
     */
    void setPortMode(PortType type, JkeFace face, PortMode mode);

    /**
     * Returns all child sub-ports under {@code parent} that this specific block supports.
     */
    default List<PortType> getSupportedChildPortTypes(PortType parent) {
        List<PortType> out = new ArrayList<>();
        for (PortType child : PortType.getChildrenOf(parent)) {
            if (supportsPortType(child)) {
                out.add(child);
            }
        }
        return out;
    }

    /**
     * Returns the active (non-{@code DISABLED}) child sub-port under {@code parent} on {@code face},
     * or {@code null} if none is currently active.
     */
    default PortType getActiveChildPortType(PortType parent, JkeFace face) {
        for (PortType child : getSupportedChildPortTypes(parent)) {
            if (getPortMode(child, face) != PortMode.DISABLED) {
                return child;
            }
        }
        return null;
    }

    /**
     * Returns the first non-{@code DISABLED} mode allowed for {@code type}, or {@code PortMode.DISABLED}.
     */
    default PortMode getFirstActiveAllowedMode(PortType type) {
        for (PortMode m : PortMode.values()) {
            if (m != PortMode.DISABLED && isPortModeAllowed(type, m)) {
                return m;
            }
        }
        return PortMode.DISABLED;
    }

    /**
     * Disables all supported child sub-ports under {@code parent} on {@code face}.
     */
    default void clearChildPortModes(PortType parent, JkeFace face) {
        for (PortType child : getSupportedChildPortTypes(parent)) {
            if (getPortMode(child, face) != PortMode.DISABLED) {
                setPortMode(child, face, PortMode.DISABLED);
            }
        }
    }

    /**
     * Sets {@code face} to a specific child sub-port (or clears children when {@code child == null}).
     */
    default void setActiveChildPort(PortType parent, JkeFace face, PortType child) {
        if (!supportsPortType(parent)) return;
        setPortMode(parent, face, PortMode.DISABLED);
        for (PortType c : getSupportedChildPortTypes(parent)) {
            if (c == child) {
                PortMode mode = getFirstActiveAllowedMode(c);
                setPortMode(c, face, mode);
            } else if (getPortMode(c, face) != PortMode.DISABLED) {
                setPortMode(c, face, PortMode.DISABLED);
            }
        }
    }

    /**
     * Unified cycle across a root {@code parent} port's allowed modes followed by any child sub-ports
     * supported by this block: e.g. {@code OFF -> IN -> OUT -> EXTRA 1 -> EXTRA 2 -> OFF}.
     *
     * @return a concise display label for the newly selected state (e.g. {@code "IN"}, {@code "EXTRA 1"}).
     */
    default String cycleFaceChannel(PortType parent, JkeFace face, boolean reverse) {
        if (!supportsPortType(parent)) {
            return "OFF";
        }
        List<PortMode> parentModes = new ArrayList<>();
        for (PortMode m : PortMode.values()) {
            if (isPortModeAllowed(parent, m)) {
                parentModes.add(m);
            }
        }
        List<PortType> children = getSupportedChildPortTypes(parent);
        int totalStates = parentModes.size() + children.size();
        if (totalStates == 0) {
            return "OFF";
        }

        PortType activeChild = getActiveChildPortType(parent, face);
        int currentIndex = 0;
        if (activeChild != null) {
            int childIdx = children.indexOf(activeChild);
            currentIndex = parentModes.size() + Math.max(0, childIdx);
        } else {
            PortMode pm = getPortMode(parent, face);
            int pmIdx = parentModes.indexOf(pm);
            currentIndex = Math.max(0, pmIdx);
        }

        int nextIndex = reverse
                ? (currentIndex - 1 + totalStates) % totalStates
                : (currentIndex + 1) % totalStates;

        if (nextIndex < parentModes.size()) {
            clearChildPortModes(parent, face);
            PortMode nextMode = parentModes.get(nextIndex);
            setPortMode(parent, face, nextMode);
            return nextMode == PortMode.INPUT ? "IN" : (nextMode == PortMode.OUTPUT ? "OUT" : "OFF");
        } else {
            PortType nextChild = children.get(nextIndex - parentModes.size());
            setActiveChildPort(parent, face, nextChild);
            return nextChild.getDisplayName().toUpperCase();
        }
    }

    /**
     * Bulk helper that sets all 6 faces of a {@link PortType} to the same {@link PortMode}.
     */
    default void setAllPortModes(PortType type, PortMode mode) {
        if (!supportsPortType(type) || !isPortModeAllowed(type, mode)) return;
        for (JkeFace face : JkeFace.values()) {
            clearChildPortModes(type, face);
            setPortMode(type, face, mode);
        }
    }

    /**
     * Cycles the given face forward through {@link #getAllowedPortModes(PortType)}.
     */
    default PortMode cyclePortMode(PortType type, JkeFace face) {
        if (!supportsPortType(type)) {
            return PortMode.DISABLED;
        }
        PortMode current = getPortMode(type, face);
        PortMode next = current;
        for (int i = 0; i < PortMode.values().length; i++) {
            next = next.next();
            if (isPortModeAllowed(type, next)) {
                setPortMode(type, face, next);
                return next;
            }
        }
        return current;
    }

    /**
     * Cycles the given face backward through {@link #getAllowedPortModes(PortType)}.
     */
    default PortMode cyclePortModeReverse(PortType type, JkeFace face) {
        if (!supportsPortType(type)) {
            return PortMode.DISABLED;
        }
        PortMode current = getPortMode(type, face);
        PortMode prev = current;
        for (int i = 0; i < PortMode.values().length; i++) {
            prev = switch (prev) {
                case DISABLED -> PortMode.OUTPUT;
                case OUTPUT -> PortMode.INPUT;
                case INPUT -> PortMode.DISABLED;
            };
            if (isPortModeAllowed(type, prev)) {
                setPortMode(type, face, prev);
                return prev;
            }
        }
        return current;
    }

    /**
     * @return {@code true} if the Side Config UI should display the Auto-Eject toggle when viewing {@code type}.
     * Defaults to {@code true} only for {@link PortType#ITEM}.
     */
    default boolean supportsAutoEject(PortType type) {
        return type == PortType.ITEM;
    }

    /**
     * @return {@code true} if an addon allows toggling Auto-Eject even without an installed Auto-Eject Upgrade card.
     * Defaults to {@code false}.
     */
    default boolean allowsAutoEjectWithoutUpgrade() {
        return false;
    }

    /**
     * @return whether Auto-Eject is currently toggled ON for this block.
     */
    default boolean isAutoEjectEnabled() {
        return false;
    }

    /**
     * Updates the Auto-Eject ON/OFF toggle state.
     */
    default void setAutoEjectEnabled(boolean enabled) {}
}
