package com.dex.boxpet.pet;

import com.dex.boxpet.config.PetType;
import com.dex.boxpet.config.Settings;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.logging.Logger;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

/**
 * MMOItems stats through MythicLib stat modifiers (all MythicLib calls live in {@link MythicStats}) (spec 5). Key {@code boxpet} for the active pet, key
 * {@code boxpet_collection} for collection milestones. Re-applying always removes the key first, so a stat is never
 * counted twice.
 */
public final class StatService {

    public static final String PET_KEY = "boxpet";
    public static final String COLLECTION_KEY = "boxpet_collection";

    /** null when MythicLib is not installed: pets then give no MMOItems stats (0.28.5). */
    private final @Nullable MythicStats ml;

    public StatService(Logger log, boolean mythicLib) {
        this.ml = mythicLib ? new MythicStats(log) : null;
        if (!mythicLib) log.warning("MythicLib not found: pets give no MMOItems stats, skill damage is plain damage");
    }

    public boolean enabled() {
        return ml != null;
    }

    /** Final stats of a pet: {@code def × rarity × stage × bond tier}. */
    public static Map<String, Double> petStats(PetType type, int level, double rarityMultiplier, int stage,
                                               double bondMultiplier) {
        Map<String, Double> out = new LinkedHashMap<>();
        double stageMul = type.stage(stage).statMultiplier();
        for (PetType.StatDef def : type.stats) {
            double v = def.at(level) * rarityMultiplier * stageMul * bondMultiplier;
            out.merge(def.stat(), Math.round(v * 100.0) / 100.0, Double::sum);
        }
        return out;
    }

    /**
     * 0.8.0 final stats: the pet's stats × rarity × config stats.multiplier × (1 + breakthroughs × bonus%) × stage ×
     * bond, plus the 3rd stat once unlocked (it grows from its unlock level).
     */
    public static Map<String, Double> petStats(com.dex.boxpet.config.Settings s, PetType type,
                                               com.dex.boxpet.config.Rarity r, int level, int stage, double bondMultiplier) {
        double bt = 1 + s.breakthroughsPassed(level, r.maxLevel()) * s.breakthroughStatBonus / 100.0;
        double mul = r.statMultiplier() * s.statMultiplier * bt;
        Map<String, Double> out = petStats(type, level, mul, stage, bondMultiplier);
        int unlock = s.bonusUnlock(r.id());
        if (type.bonusStat != null && unlock > 0 && level >= unlock) {
            double v = (type.bonusStat.base() + type.bonusStat.perLevel() * (level - unlock)) * mul
                    * type.stage(stage).statMultiplier() * bondMultiplier;
            out.merge(type.bonusStat.stat(), Math.round(v * 100.0) / 100.0, Double::sum);
        }
        return out;
    }

    public static boolean relative(PetType type, String stat) {
        for (PetType.StatDef d : type.stats) if (d.stat().equals(stat)) return d.relative();
        return false;
    }

    /** @return false when MythicLib has not loaded the player yet (retry later) */
    public boolean applyPet(Player player, ActivePet pet, Settings settings) {
        return ml == null || ml.applyPet(player, pet, settings);
    }

    public boolean applyCollection(Player player, Map<String, Double> stats) {
        return ml == null || ml.applyCollection(player, stats);
    }

    public void clearPet(Player player) {
        if (ml != null) ml.clearPet(player);
    }

    public void clearAll(Player player) {
        if (ml != null) ml.clearAll(player);
    }

    /** 0.8.0: a stat modifier for {@code ticks}; re-applying the same key and stat refreshes it. */
    public void tempStat(org.bukkit.plugin.Plugin plugin, Player player, String key, String stat, double value,
                         boolean relative, int ticks) {
        if (ml != null) ml.tempStat(plugin, player, key, stat, value, relative, ticks);
    }

    public void clearOwnBuff(Player player) {
        if (ml != null) ml.clearOwnBuff(player);
    }

    public void clearTemp(Player player) {
        if (ml != null) ml.clearTemp(player);
    }
}
