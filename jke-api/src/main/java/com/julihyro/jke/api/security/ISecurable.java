package com.julihyro.jke.api.security;

import java.util.Set;
import java.util.UUID;

/**
 * Implemented by Capacitors, Machines, and Addon BlockEntities that support multiplayer
 * access control ({@link SecurityMode#PUBLIC}, {@link SecurityMode#PRIVATE}, {@link SecurityMode#TRUSTED}).
 */
public interface ISecurable {
    UUID getOwnerUuid();

    String getOwnerName();

    void setOwner(UUID uuid, String name);

    SecurityMode getSecurityMode();

    void setSecurityMode(SecurityMode mode);

    Set<UUID> getTrustedUuids();

    default void addTrusted(UUID uuid) {
        if (uuid != null) getTrustedUuids().add(uuid);
    }

    default void removeTrusted(UUID uuid) {
        if (uuid != null) getTrustedUuids().remove(uuid);
    }

    /**
     * Checks whether the given player can open or configure this block.
     * Server operators ({@code isOperator == true}) always bypass restrictions.
     */
    default boolean canAccess(UUID playerUuid, boolean isOperator) {
        if (isOperator) return true;
        SecurityMode mode = getSecurityMode();
        if (mode == null || mode == SecurityMode.PUBLIC) return true;
        UUID owner = getOwnerUuid();
        if (owner == null || playerUuid == null) return true;
        if (owner.equals(playerUuid)) return true;
        return mode == SecurityMode.TRUSTED && getTrustedUuids().contains(playerUuid);
    }

    /**
     * Checks whether the given player is allowed to change security settings (owner or operator only).
     */
    default boolean canModifySecurity(UUID playerUuid, boolean isOperator) {
        if (isOperator) return true;
        UUID owner = getOwnerUuid();
        return owner == null || owner.equals(playerUuid);
    }
}
