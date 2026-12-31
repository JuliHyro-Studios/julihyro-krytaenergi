package com.julihyro.jke.neoforge.item;

import com.julihyro.jke.api.upgrade.IUpgradeCard;
import com.julihyro.jke.core.upgrade.JkeUpgradeRegistry;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.Nullable;

/**
 * Physical item backing an {@link IUpgradeCard} registered in {@link JkeUpgradeRegistry}.
 */
public final class UpgradeCardItem extends Item {
    private static final Map<String, Item> CARD_ITEM_CACHE = new HashMap<>();

    private final String cardId;

    public UpgradeCardItem(String cardId, Properties properties) {
        super(properties);
        this.cardId = cardId;
    }

    public String getCardId() {
        return cardId;
    }

    /**
     * Resolves any registered core or addon {@link UpgradeCardItem} matching {@code cardId}
     * via automatic registry discovery with caching. Zero hardcoded card IDs required.
     */
    @Nullable
    public static Item resolveItem(String cardId) {
        if (cardId == null || cardId.isBlank()) return null;
        Item cached = CARD_ITEM_CACHE.get(cardId);
        if (cached != null) return cached;

        for (Item item : BuiltInRegistries.ITEM) {
            if (item instanceof UpgradeCardItem cardItem && cardId.equals(cardItem.getCardId())) {
                CARD_ITEM_CACHE.put(cardId, item);
                return item;
            }
        }
        return null;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        IUpgradeCard card = JkeUpgradeRegistry.getInstance().get(cardId).orElse(null);
        if (card != null) {
            tooltip.add(Component.literal(card.getDescription()).withStyle(ChatFormatting.GRAY));
        }
    }
}
