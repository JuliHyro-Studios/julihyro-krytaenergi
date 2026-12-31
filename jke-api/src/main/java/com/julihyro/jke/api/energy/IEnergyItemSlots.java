package com.julihyro.jke.api.energy;

/**
 * Implemented by Capacitors, Machines, and Addon BlockEntities that provide portable
 * energy item slots (Discharge to power the block, and/or Charge to recharge items like
 * Mekanism Energy Cubes or electric armor).
 *
 * <p>Slot indices are local to the energy-item container exposed by the host block entity:
 * <ul>
 *   <li>{@link #ENERGY_SLOT_DISCHARGE}: drains FE from the placed item into this block.</li>
 *   <li>{@link #ENERGY_SLOT_CHARGE}: pushes FE from this block into the placed item.</li>
 * </ul>
 */
public interface IEnergyItemSlots {
    int ENERGY_SLOT_DISCHARGE = 0;
    int ENERGY_SLOT_CHARGE = 1;

    /**
     * @return {@code true} if this block supports draining portable energy items into its buffer.
     */
    default boolean supportsDischargeSlot() {
        return true;
    }

    /**
     * @return {@code true} if this block supports charging portable energy items from its buffer.
     */
    default boolean supportsChargeSlot() {
        return false;
    }

    /**
     * Maximum FE transferred per tick for the Discharge slot.
     */
    long getDischargeSlotMaxFePerTick();

    /**
     * Maximum FE transferred per tick for the Charge slot.
     */
    default long getChargeSlotMaxFePerTick() {
        return 0L;
    }
}
