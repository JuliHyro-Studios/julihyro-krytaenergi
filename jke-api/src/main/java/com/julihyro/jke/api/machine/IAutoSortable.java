package com.julihyro.jke.api.machine;

/**
 * Implemented by machines with multiple parallel input lanes that support
 * automatic stack balancing across matching or empty input slots.
 */
public interface IAutoSortable {
    /**
     * @return {@code true} if this machine supports Auto-Sort (for example, when lane count is 2 or higher).
     */
    default boolean supportsAutoSort() {
        return true;
    }

    /**
     * @return whether Auto-Sort is currently enabled on this machine.
     */
    boolean isAutoSortEnabled();

    /**
     * Enables or disables Auto-Sort. Implementations must persist and sync this flag to clients.
     */
    void setAutoSortEnabled(boolean enabled);
}
