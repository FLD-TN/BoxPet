package com.dex.boxpet.ability;

import io.lumine.mythic.lib.api.player.EquipmentSlot;
import io.lumine.mythic.lib.api.player.MMOPlayerData;
import io.lumine.mythic.lib.damage.DamageType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

/** Pet skill damage through MythicLib. Only loaded when MythicLib is installed. */
final class MythicAttack {

    private MythicAttack() {
    }

    static void attack(Player owner, LivingEntity target, double damage, boolean knockback, boolean dot) {
        var caster = MMOPlayerData.get(owner).getStatMap().cache(EquipmentSlot.MAIN_HAND);
        if (dot) caster.attack(target, damage, knockback, DamageType.SKILL, DamageType.MAGIC, DamageType.DOT);
        else caster.attack(target, damage, knockback, DamageType.SKILL, DamageType.MAGIC);
    }
}
