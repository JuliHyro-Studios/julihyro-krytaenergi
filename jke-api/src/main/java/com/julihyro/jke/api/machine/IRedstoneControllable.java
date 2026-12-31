package com.julihyro.jke.api.machine;

/**
 * Implemented by Capacitors, Machines, and Addon BlockEntities that support
 * Redstone automation control ({@link RedstoneMode#IGNORED}, {@link RedstoneMode#HIGH},
 * {@link RedstoneMode#LOW}, {@link RedstoneMode#DISABLED}).
 *
 * <p>Machines paused by Redstone MUST preserve {@code progressTicks} without losing active crafts.
 */
public interface IRedstoneControllable {
    RedstoneMode getRedstoneMode();

    void setRedstoneMode(RedstoneMode mode);

    /**
     * @return {@code true} if the host block is currently receiving a non-zero redstone signal.
     */
    boolean hasRedstoneSignal();

    default boolean isRedstoneAllowed() {
        RedstoneMode mode = getRedstoneMode();
        return mode == null || mode.allowsOperation(hasRedstoneSignal());
    }
}
