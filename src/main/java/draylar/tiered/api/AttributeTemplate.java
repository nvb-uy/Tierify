package draylar.tiered.api;

import com.google.common.collect.Multimap;
import com.google.gson.annotations.SerializedName;

import elocindev.tierify.Tierify;
import elocindev.tierify.api.UnifiedSlot;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

/**
 * Stores information on an AttributeModifier template applied to an ItemStack.
 *
 * The ID of the AttributeTemplate is the logical ID used to determine what "type" of attribute of is. An EntityAttributeModifier has: - a UUID, which is a mythic identifier to separate different
 * attributes of the same type - a name, which is used for generating a non-specified UUID and displaying in tooltips in some context - an amount, which is used in combination with the operation to
 * modify the final relevant value - a modifier, which can be something such as addition or subtraction
 *
 * The EquipmentSlot is used to only apply this template to certain items.
 */
public class AttributeTemplate {

    @SerializedName("type")
    private final String attributeTypeID;

    @SerializedName("modifier")
    private final EntityAttributeModifier entityAttributeModifier;

    @SerializedName("required_equipment_slots")
    private final String[] requiredEquipmentSlots;

    @SerializedName("optional_equipment_slots")
    private final String[] optionalEquipmentSlots;

    public AttributeTemplate(String attributeTypeID, EntityAttributeModifier entityAttributeModifier, String[] requiredEquipmentSlots, String[] optionalEquipmentSlots) {
        this.attributeTypeID = attributeTypeID;
        this.entityAttributeModifier = entityAttributeModifier;
        this.requiredEquipmentSlots = requiredEquipmentSlots;
        this.optionalEquipmentSlots = optionalEquipmentSlots;
    }

    public String[] getRequiredEquipmentSlots() {
        return requiredEquipmentSlots;
    }

    public String[] getOptionalEquipmentSlots() {
        return optionalEquipmentSlots;
    }

    public EntityAttributeModifier getEntityAttributeModifier() {
        return entityAttributeModifier;
    }

    public String getAttributeTypeID() {
        return attributeTypeID;
    }

    /**
     * Uses this {@link AttributeTemplate} to create an {@link EntityAttributeModifier}, which is placed into the given {@link Multimap}.
     * <p>
     * Note that this method assumes the given {@link Multimap} is mutable.
     *
     * @param multimap map to add {@link AttributeTemplate}
     * @param slot the unified slot (supports both vanilla and Accessories slots)
     */
    public void realize(Multimap<EntityAttribute, EntityAttributeModifier> multimap, UnifiedSlot slot) {
        EntityAttributeModifier cloneModifier = new EntityAttributeModifier(
                slot.getUUID(), 
                entityAttributeModifier.getName() + "_" + slot.getSlotName(),
                entityAttributeModifier.getValue(), 
                entityAttributeModifier.getOperation()
        );

        EntityAttribute key = Registries.ATTRIBUTE.get(new Identifier(attributeTypeID));
        if (key == null) {
            Tierify.LOGGER.warn(String.format("%s was referenced as an attribute type, but it does not exist! A data file in /tiered/item_attributes/ has an invalid type property.", attributeTypeID));
        } else {
            multimap.put(key, cloneModifier);
        }
    }
}
