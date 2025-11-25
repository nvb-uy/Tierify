package elocindev.tierify.api;

import net.minecraft.entity.EquipmentSlot;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * A unified wrapper for both vanilla EquipmentSlot enums and Accessories string-based slots.
 * This allows the mod to handle both slot types uniformly while maintaining backwards compatibility.
 */
public class UnifiedSlot {
    private final EquipmentSlot vanillaSlot;
    private final String slotName;
    private final boolean isAccessorySlot;

    // UUIDs for vanilla equipment slots (indices 0-5)
    private static final UUID[] VANILLA_SLOT_UUIDS = {
        UUID.fromString("baf8e074-f7f9-4549-ba1f-e21f82684b8c"), // MAINHAND (0)
        UUID.fromString("9b3416de-98d1-407f-bc6b-e673c2ab5252"), // OFFHAND (1)
        UUID.fromString("1e3ceca6-aa30-4165-9715-20bb63c11348"), // FEET (2)
        UUID.fromString("c99bfa17-4886-4cbb-86c2-ebf9369616d5"), // LEGS (3)
        UUID.fromString("19e4dc8d-3892-4ffe-a558-f96c68491144"), // CHEST (4)
        UUID.fromString("b1641cff-84ed-4b63-85f8-2634005adc9b")  // HEAD (5)
    };

    // UUIDs for accessories slots (indices 6-8, expandable)
    private static final UUID[] ACCESSORY_SLOT_UUIDS = {
        UUID.fromString("92f546e9-0d00-4159-8c8f-0499e49f5811"), // accessories:ring (6)
        UUID.fromString("e25c7fa8-13b0-4ea0-8db7-e26b78f36c90"), // accessories:necklace (7)
        UUID.fromString("2f9dcfce-bd03-4181-86b7-91c88f71e67c")  // accessories:other (8)
    };

    /**
     * Create a UnifiedSlot from a vanilla EquipmentSlot.
     */
    public UnifiedSlot(EquipmentSlot slot) {
        this.vanillaSlot = slot;
        this.slotName = slot.getName();
        this.isAccessorySlot = false;
    }

    /**
     * Create a UnifiedSlot from an Accessories slot name.
     */
    public UnifiedSlot(String slotName) {
        this.vanillaSlot = null;
        this.slotName = slotName;
        this.isAccessorySlot = true;
    }

    /**
     * Parse a slot identifier string into a UnifiedSlot.
     * Supports vanilla slot names (e.g., "mainhand", "head", "MAINHAND", "HEAD") and Accessories slots with prefix (e.g., "accessories:ring").
     * Case-insensitive for vanilla slot names.
     * 
     * @param slotString The slot identifier string
     * @return UnifiedSlot, or null if the string is invalid or Accessories is not loaded
     */
    @Nullable
    public static UnifiedSlot fromString(String slotString) {
        if (slotString == null || slotString.isEmpty()) {
            return null;
        }

        // Check if it's an Accessories slot (has "accessories:" prefix)
        if (slotString.toLowerCase().startsWith("accessories:")) {
            // Only create accessories slots if the mod is loaded
            if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("accessories")) {
                return new UnifiedSlot(slotString.substring("accessories:".length()).toLowerCase());
            } else {
                // Silently skip accessories slots when mod is not present
                return null;
            }
        }

        // Try to parse as vanilla EquipmentSlot (case-insensitive)
        try {
            EquipmentSlot vanillaSlot = EquipmentSlot.byName(slotString.toLowerCase());
            return new UnifiedSlot(vanillaSlot);
        } catch (IllegalArgumentException e) {
            // Invalid slot name
            return null;
        }
    }

    /**
     * Get the vanilla EquipmentSlot if this is a vanilla slot.
     * @return EquipmentSlot or null if this is an Accessories slot
     */
    @Nullable
    public EquipmentSlot getVanillaSlot() {
        return vanillaSlot;
    }

    /**
     * Get the slot name (works for both vanilla and Accessories slots).
     * @return The slot name
     */
    public String getSlotName() {
        return slotName;
    }

    /**
     * Check if this is an Accessories slot.
     * @return true if this is an Accessories slot, false if vanilla
     */
    public boolean isAccessorySlot() {
        return isAccessorySlot;
    }

    /**
     * Get a unique UUID for this slot to use in EntityAttributeModifiers.
     * Vanilla slots use their armor stand slot IDs (0-5), Accessories slots use generated UUIDs.
     * 
     * @return UUID for this slot
     */
    public UUID getUUID() {
        if (!isAccessorySlot && vanillaSlot != null) {
            // Use vanilla slot UUID based on armor stand slot ID
            return VANILLA_SLOT_UUIDS[vanillaSlot.getArmorStandSlotId()];
        } else {
            // For accessories, generate UUID based on slot name
            // Common accessories slots get predefined UUIDs, others get generated
            return getAccessorySlotUUID(slotName);
        }
    }

    /**
     * Get or generate a UUID for an Accessories slot.
     */
    private static UUID getAccessorySlotUUID(String slotName) {
        // Predefined UUIDs for common accessories slots
        switch (slotName) {
            case "ring":
                return ACCESSORY_SLOT_UUIDS[0];
            case "necklace":
                return ACCESSORY_SLOT_UUIDS[1];
            default:
                // Generate a consistent UUID based on the slot name
                return UUID.nameUUIDFromBytes(("accessories:" + slotName).getBytes());
        }
    }

    @Override
    public String toString() {
        if (isAccessorySlot) {
            return "accessories:" + slotName;
        } else {
            return slotName;
        }
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof UnifiedSlot)) return false;
        UnifiedSlot other = (UnifiedSlot) obj;
        return this.slotName.equals(other.slotName) && this.isAccessorySlot == other.isAccessorySlot;
    }

    @Override
    public int hashCode() {
        return slotName.hashCode() + (isAccessorySlot ? 31 : 0);
    }
}
