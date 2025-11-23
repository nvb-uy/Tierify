package elocindev.tierify.compat;

import draylar.tiered.api.PotentialAttribute;
import elocindev.tierify.Tierify;
import io.wispforest.accessories.api.events.AdjustAttributeModifierCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

/**
 * Optional integration with the Accessories mod.
 * This class is only loaded when Accessories is present at runtime.
 * All Accessories API calls must be contained in this class to avoid ClassNotFoundException.
 */
public class AccessoriesCompat {
    
    private static boolean initialized = false;
    private static boolean accessoriesAvailable = false;

    /**
     * Check if Accessories mod is available and initialize the integration.
     */
    public static void init() {
        if (initialized) return;
        
        accessoriesAvailable = FabricLoader.getInstance().isModLoaded("accessories");
        initialized = true;
        
        if (accessoriesAvailable) {
            Tierify.LOGGER.info("Accessories mod detected - enabling accessory slot support");
            registerAccessoriesCallback();
        } else {
            Tierify.LOGGER.debug("Accessories mod not present - using vanilla slots only");
        }
    }

    /**
     * Check if Accessories is available.
     */
    public static boolean isAvailable() {
        return accessoriesAvailable;
    }

    /**
     * Register the Accessories attribute callback.
     * This method contains direct Accessories API calls and will only be invoked if the mod is present.
     * 
     * The callback:
     * 1. Listens for AdjustAttributeModifierCallback events when accessories query attributes
     * 2. Checks if the item has Tierify NBT data
     * 3. Matches the accessory slot against attribute templates
     * 4. Applies attributes using the builder's addExclusive() method
     * 5. Accessories automatically renders these attributes in tooltips
     */
    private static void registerAccessoriesCallback() {
        try {
            AdjustAttributeModifierCallback.EVENT.register((stack, reference, builder) -> {
                // Check if this item has Tierify attributes
                if (stack.getSubNbt(Tierify.NBT_SUBTAG_KEY) == null) return;
                
                Identifier tier = new Identifier(
                    stack.getOrCreateSubNbt(Tierify.NBT_SUBTAG_KEY).getString(Tierify.NBT_SUBTAG_DATA_KEY)
                );
                
                // Skip if item has vanilla AttributeModifiers NBT (custom attributes)
                if (stack.hasNbt() && stack.getNbt().contains("AttributeModifiers", 9)) return;
                
                // Get the attribute data for this tier
                PotentialAttribute potentialAttribute = Tierify.ATTRIBUTE_DATA_LOADER.getItemAttributes().get(tier);
                if (potentialAttribute == null) return;
                
                // Get the accessory slot name (e.g., "ring", "necklace")
                String slotName = reference.slotName();
                
                // Process each attribute template for this tier
                potentialAttribute.getAttributes().forEach(template -> {
                    boolean shouldApply = false;
                    
                    // Check required equipment slots (must match)
                    if (template.getRequiredEquipmentSlots() != null) {
                        for (String requiredSlot : template.getRequiredEquipmentSlots()) {
                            // Strip "accessories:" prefix if present (supports both formats)
                            String cleanSlot = requiredSlot.replace("accessories:", "");
                            if (cleanSlot.equalsIgnoreCase(slotName)) {
                                shouldApply = true;
                                break;
                            }
                        }
                    }
                    
                    // Check optional equipment slots (applies if item can use this slot)
                    if (!shouldApply && template.getOptionalEquipmentSlots() != null) {
                        for (String optionalSlot : template.getOptionalEquipmentSlots()) {
                            String cleanSlot = optionalSlot.replace("accessories:", "");
                            if (cleanSlot.equalsIgnoreCase(slotName)) {
                                // Note: Could check template.isPreferredEquipmentSlot() here
                                // For now, apply to all matching optional slots
                                shouldApply = true;
                                break;
                            }
                        }
                    }
                    
                    // Apply the attribute if slot matched
                    if (shouldApply) {
                        try {
                            applyAttributeToBuilder(template, slotName, builder);
                            
                            Tierify.LOGGER.debug(
                                "Applied Tierify attribute {} to {} slot for item {}",
                                template.getAttributeTypeID(),
                                slotName,
                                Registries.ITEM.getId(stack.getItem())
                            );
                        } catch (Exception e) {
                            Tierify.LOGGER.error("Failed to apply attribute {} to accessory slot {}", 
                                template.getAttributeTypeID(), slotName, e);
                        }
                    }
                });
            });
            
            Tierify.LOGGER.info("Successfully registered Accessories attribute callback");
        } catch (Exception e) {
            Tierify.LOGGER.error("Failed to register Accessories callback", e);
        }
    }
    
    /**
     * Apply an attribute template to the Accessories attribute builder.
     * 
     * Uses reflection to call: builder.addExclusive(attribute, modifierId, value, operation)
     * 
     * Why reflection? Accessories uses intermediary mappings at runtime (net.minecraft.class_XXXX),
     * while Tierify uses Yarn mappings (EntityAttribute, Identifier, etc.).
     * Reflection allows us to bridge these mapping systems without compile-time dependencies.
     * 
     * @param template The attribute template from Tierify's data loader
     * @param slotName The accessory slot name (e.g., "ring", "necklace")
     * @param builder The Accessories AccessoryAttributeBuilder instance
     */
    private static void applyAttributeToBuilder(
            draylar.tiered.api.AttributeTemplate template, 
            String slotName, 
            Object builder) throws Exception {
        
        EntityAttributeModifier modifier = template.getEntityAttributeModifier();
        EntityAttribute attribute = Registries.ATTRIBUTE.get(new Identifier(template.getAttributeTypeID()));
        
        if (attribute == null) {
            Tierify.LOGGER.warn("Attribute {} not found in registry", template.getAttributeTypeID());
            return;
        }
        
        // Find the 4-parameter addExclusive method via reflection
        // Signature: addExclusive(Attribute, Identifier, double, Operation)
        java.lang.reflect.Method addExclusiveMethod = null;
        for (java.lang.reflect.Method method : builder.getClass().getMethods()) {
            if (method.getName().equals("addExclusive") && method.getParameterCount() == 4) {
                addExclusiveMethod = method;
                break;
            }
        }
        
        if (addExclusiveMethod == null) {
            throw new NoSuchMethodException("Could not find addExclusive(Attribute, Identifier, double, Operation) method");
        }
        
        // Prepare parameters for the method call
        Identifier modifierId = new Identifier("tiered", 
            "bonus_" + template.getAttributeTypeID().replace(":", "_") + "_" + slotName);
        
        // Get Operation enum from method signature and convert by ordinal
        // (ADD_VALUE=0, ADD_MULTIPLIED_BASE=1, ADD_MULTIPLIED_TOTAL=2 are consistent across mappings)
        Class<?> operationClass = addExclusiveMethod.getParameterTypes()[3];
        Object operation = operationClass.getEnumConstants()[modifier.getOperation().ordinal()];
        
        // Invoke: builder.addExclusive(attribute, modifierId, value, operation)
        addExclusiveMethod.invoke(builder, attribute, modifierId, modifier.getValue(), operation);
    }
}
