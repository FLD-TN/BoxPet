package com.dex.boxpet.pet;

import com.dex.boxpet.config.Settings;
import io.lumine.mythic.lib.api.player.MMOPlayerData;
import io.lumine.mythic.lib.api.stat.StatInstance;
import io.lumine.mythic.lib.api.stat.StatMap;
import io.lumine.mythic.lib.api.stat.modifier.StatModifier;
import io.lumine.mythic.lib.player.modifier.ModifierType;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import com.dex.boxpet.config.PetType;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

/** Every MythicLib call of {@link StatService}. Only loaded when MythicLib is installed. */
final class MythicStats {

    private final Logger log;
    private boolean warned;

    MythicStats(Logger log) {
        this.log = log;
    }

    private @Nullable StatMap map(Player player) {
        try {
            if (!MMOPlayerData.has(player.getUniqueId())) return null;
            return MMOPlayerData.get(player).getStatMap();
        } catch (RuntimeException | LinkageError ex) {
            if (!warned) {
                warned = true;
                log.log(Level.WARNING, "MythicLib stat map unavailable (reported once)", ex);
            }
            return null;
        }
    }

    /** @return false when MythicLib has not loaded the player yet (retry later) */
    boolean applyPet(Player player, ActivePet pet, Settings settings) {
        // a hungry pet (fullness 0) gives no stats at all: at least 1 fullness is needed (0.5.2)
        Map<String, Double> stats = pet.hungry() ? Map.of() : StatService.petStats(settings, pet.type, pet.rarity, pet.data.level,
                pet.data.stage, settings.bondTier(pet.data.bond).stats());
        return apply(player, StatService.PET_KEY, stats, pet.type);
    }

    boolean applyCollection(Player player, Map<String, Double> stats) {
        return apply(player, StatService.COLLECTION_KEY, stats, null);
    }

    private boolean apply(Player player, String key, Map<String, Double> stats, @Nullable PetType type) {
        StatMap map = map(player);
        if (map == null) return false;
        clear(map, key);
        MMOPlayerData data = map.getData();
        for (Map.Entry<String, Double> e : stats.entrySet()) {
            if (e.getValue() == 0) continue;
            ModifierType mt = type != null && StatService.relative(type, e.getKey()) ? ModifierType.RELATIVE : ModifierType.FLAT;
            try {
                new StatModifier(key, e.getKey(), e.getValue(), mt, io.lumine.mythic.lib.api.player.EquipmentSlot.OTHER,
                        io.lumine.mythic.lib.player.modifier.ModifierSource.OTHER).register(data);
            } catch (RuntimeException ex) {
                log.warning("MythicLib refused stat " + e.getKey() + " (" + ex.getMessage() + "): check the stat id in the pet file");
            }
        }
        return true;
    }

    void clearPet(Player player) {
        StatMap map = map(player);
        if (map != null) clear(map, StatService.PET_KEY);
    }

    void clearAll(Player player) {
        StatMap map = map(player);
        if (map == null) return;
        clear(map, StatService.PET_KEY);
        clear(map, StatService.COLLECTION_KEY);
        clear(map, com.dex.boxpet.ability.AbilityService.BUFF_KEY);
        clear(map, com.dex.boxpet.ability.AbilityService.DEBUFF_KEY);
    }

    /** "player|key|stat" -> when the temporary modifier ends (epoch ms). */
    private final Map<String, Long> tempUntil = new java.util.HashMap<>();

    /**
     * 0.8.0: a stat modifier for {@code ticks} (skill buffs on the owner, stats taken from an enemy). Re-applying the
     * same key and stat refreshes it instead of stacking.
     */
    void tempStat(org.bukkit.plugin.Plugin plugin, Player player, String key, String stat, double value,
                         boolean relative, int ticks) {
        StatMap map = map(player);
        if (map == null || value == 0) return;
        try {
            map.getInstance(stat).removeIf(key::equals);
            new StatModifier(key, stat, value, relative ? ModifierType.RELATIVE : ModifierType.FLAT,
                    io.lumine.mythic.lib.api.player.EquipmentSlot.OTHER,
                    io.lumine.mythic.lib.player.modifier.ModifierSource.OTHER).register(map.getData());
        } catch (RuntimeException ex) {
            log.warning("MythicLib refused stat " + stat + " (" + ex.getMessage() + "): check abilities.yml");
            return;
        }
        String id = player.getUniqueId() + "|" + key + "|" + stat;
        long until = System.currentTimeMillis() + ticks * 50L;
        tempUntil.put(id, until);
        org.bukkit.Bukkit.getScheduler().runTaskLater(plugin, () -> {
            Long u = tempUntil.get(id);
            if (u == null || u > System.currentTimeMillis() + 60) return;
            tempUntil.remove(id);
            StatMap m = map(player);
            if (m == null) return;
            try {
                m.getInstance(stat).removeIf(key::equals);
            } catch (RuntimeException ignored) {
                // gone already
            }
        }, ticks);
    }

    void clearOwnBuff(Player player) {
        tempUntil.keySet().removeIf(k -> k.startsWith(player.getUniqueId() + "|" + com.dex.boxpet.ability.AbilityService.BUFF_KEY + "|"));
        StatMap map = map(player);
        if (map != null) clear(map, com.dex.boxpet.ability.AbilityService.BUFF_KEY);
    }

    void clearTemp(Player player) {
        tempUntil.keySet().removeIf(k -> k.startsWith(player.getUniqueId() + "|"));
        StatMap map = map(player);
        if (map == null) return;
        clear(map, com.dex.boxpet.ability.AbilityService.BUFF_KEY);
        clear(map, com.dex.boxpet.ability.AbilityService.DEBUFF_KEY);
    }

    private static void clear(StatMap map, String key) {
        for (StatInstance instance : map.getInstances()) {
            try {
                instance.removeIf(key::equals);
            } catch (RuntimeException ignored) {
                // no modifier with that key
            }
        }
    }
}
