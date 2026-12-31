package com.julihyro.jke.api.upgrade;

import java.util.Collection;
import java.util.Optional;

/**
 * Registry contract for registering new upgrade cards and overriding existing ones.
 */
public interface UpgradeRegistry {
    void register(IUpgradeCard card);

    void override(String cardId, IUpgradeCard replacement);

    Optional<IUpgradeCard> get(String cardId);

    Collection<IUpgradeCard> getAll();
}
