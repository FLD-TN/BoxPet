package com.dex.boxpet.pet;

import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.LivingEntity;

/**
 * Max-health attribute that works on Paper 1.21.1 (key generic.max_health, enum GENERIC_MAX_HEALTH)
 * and 1.21.3+ (key max_health, field MAX_HEALTH). Looked up through the registry so one jar runs on both.
 */
public final class Health {

    private static final Attribute MAX_HEALTH = resolve();

    private Health() {
    }

    private static Attribute resolve() {
        Attribute a = Registry.ATTRIBUTE.get(NamespacedKey.minecraft("max_health"));
        if (a == null) {
            a = Registry.ATTRIBUTE.get(NamespacedKey.minecraft("generic.max_health"));
        }
        return a;
    }

    public static AttributeInstance max(LivingEntity e) {
        return MAX_HEALTH == null ? null : e.getAttribute(MAX_HEALTH);
    }
}
