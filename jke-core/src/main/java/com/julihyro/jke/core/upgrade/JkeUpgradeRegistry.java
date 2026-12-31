package com.julihyro.jke.core.upgrade;

import com.julihyro.jke.api.upgrade.IUpgradeCard;
import com.julihyro.jke.api.upgrade.UpgradeRegistry;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Default implementation of {@link UpgradeRegistry} supporting addon registration and overrides.
 */
public final class JkeUpgradeRegistry implements UpgradeRegistry {
    private static final JkeUpgradeRegistry INSTANCE = new JkeUpgradeRegistry();

    private final Map<String, IUpgradeCard> cards = new LinkedHashMap<>();

    public JkeUpgradeRegistry() {
        register(CoreUpgradeCards.CAPACITY_UPGRADE);
        register(CoreUpgradeCards.IO_UPGRADE);
        register(CoreUpgradeCards.ENERGY_UPGRADE);
        register(CoreUpgradeCards.SPEED_UPGRADE);
        register(CoreUpgradeCards.EFFICIENCY_UPGRADE);
        register(CoreUpgradeCards.AUTO_EJECT_UPGRADE);
        register(CoreUpgradeCards.BONUS_OUTPUT_UPGRADE);
        register(CoreUpgradeCards.TANK_UPGRADE);
    }

    public static JkeUpgradeRegistry getInstance() {
        return INSTANCE;
    }

    @Override
    public synchronized void register(IUpgradeCard card) {
        if (cards.containsKey(card.getId())) {
            throw new IllegalArgumentException("Upgrade card already registered: " + card.getId());
        }
        cards.put(card.getId(), card);
    }

    @Override
    public synchronized void override(String cardId, IUpgradeCard replacement) {
        if (!cards.containsKey(cardId)) {
            throw new IllegalArgumentException("Cannot override unknown upgrade card: " + cardId);
        }
        cards.put(cardId, replacement);
    }

    @Override
    public synchronized Optional<IUpgradeCard> get(String cardId) {
        return Optional.ofNullable(cards.get(cardId));
    }

    @Override
    public synchronized Collection<IUpgradeCard> getAll() {
        return Collections.unmodifiableList(cards.values().stream().toList());
    }
}
