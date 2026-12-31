package com.julihyro.jke.api.machine;

/**
 * Contract for any JKE Capacitor, Machine, or Addon BlockEntity that supports the shared
 * {@code ON / OFF} power/state toggle switch widget.
 *
 * <p><b>IMPORTANT FOR ADDON DEVELOPERS:</b> When {@link #setEnabled(boolean)} is called with
 * {@code false}, you <b>MUST</b> pause your processing loop cleanly and <b>MUST NOT</b> clear
 * {@code progressTicks}, consume/destroy in-progress ingredients, or discard queued work.
 * Clearing progress on toggle-off causes players to lose items and energy when flipping the switch.
 * Always preserve state and resume cleanly when {@code setEnabled(true)} is called again.
 *
 * <p>For Capacitors/energy banks, disabling ({@code false}) should freeze energy storage:
 * reject both incoming energy ({@code receiveEnergy -> 0}) and outgoing energy
 * ({@code extractEnergy -> 0}) while keeping stored energy intact.
 */
public interface IStateToggleable {
    /**
     * @return {@code true} if the block is currently active (ON), or {@code false} if paused/frozen (OFF).
     */
    boolean isEnabled();

    /**
     * Updates the enabled state of the block.
     * <p><b>WARNING:</b> Implementors must pause without wiping in-progress recipe state or stored energy.
     */
    void setEnabled(boolean enabled);

    /**
     * Convenience helper that flips the current enabled state and returns the new value.
     */
    default boolean toggleEnabled() {
        boolean next = !isEnabled();
        setEnabled(next);
        return next;
    }
}
