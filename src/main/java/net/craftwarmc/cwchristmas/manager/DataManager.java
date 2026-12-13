package net.craftwarmc.cwchristmas.manager;

import net.craftwarmc.cwchristmas.CWChristmasPlugin;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

/**
 * Guardado persistente (data.yml). Cada reclamación se escribe a disco de inmediato
 * y de forma atómica, por lo que reiniciar el servidor no permite reclamar de nuevo.
 */
public final class DataManager {

    private final CWChristmasPlugin plugin;
    private final File file;
    private final Map<UUID, Set<Integer>> claimed = new HashMap<>();
    private final Map<UUID, String> names = new HashMap<>();
    private final Map<UUID, long[]> ranks = new HashMap<>();
    private Integer overrideDay = null;

    public DataManager(CWChristmasPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "data.yml");
    }

    public synchronized void load() {
        claimed.clear();
        names.clear();
        ranks.clear();
        overrideDay = null;
        if (!file.exists()) return;

        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        if (yaml.contains("override-day")) overrideDay = yaml.getInt("override-day");

        ConfigurationSection players = yaml.getConfigurationSection("players");
        if (players == null) return;
        for (String key : players.getKeys(false)) {
            UUID id;
            try {
                id = UUID.fromString(key);
            } catch (IllegalArgumentException e) {
                continue;
            }
            ConfigurationSection s = players.getConfigurationSection(key);
            if (s == null) continue;
            claimed.put(id, new TreeSet<>(s.getIntegerList("claimed")));
            if (s.contains("name")) names.put(id, s.getString("name"));
            if (s.contains("rank.granted")) {
                ranks.put(id, new long[]{s.getLong("rank.granted"), s.getLong("rank.expires")});
            }
        }
    }

    public synchronized void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        if (overrideDay != null) yaml.set("override-day", overrideDay);

        Set<UUID> all = new TreeSet<>();
        all.addAll(claimed.keySet());
        all.addAll(ranks.keySet());
        for (UUID id : all) {
            String base = "players." + id;
            if (names.containsKey(id)) yaml.set(base + ".name", names.get(id));
            Set<Integer> days = claimed.get(id);
            yaml.set(base + ".claimed", days == null ? new ArrayList<Integer>() : new ArrayList<>(days));
            long[] rank = ranks.get(id);
            if (rank != null) {
                yaml.set(base + ".rank.granted", rank[0]);
                yaml.set(base + ".rank.expires", rank[1]);
            }
        }

        File folder = file.getParentFile();
        if (folder != null && !folder.exists() && !folder.mkdirs()) {
            plugin.getLogger().severe("No se pudo crear la carpeta del plugin.");
            return;
        }
        File tmp = new File(folder, "data.yml.tmp");
        try {
            yaml.save(tmp);
            try {
                Files.move(tmp.toPath(), file.toPath(),
                        StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            plugin.getLogger().severe("¡No se pudo guardar data.yml! " + e.getMessage());
        }
    }

    public synchronized boolean isClaimed(UUID id, int day) {
        Set<Integer> days = claimed.get(id);
        return days != null && days.contains(day);
    }

    /** Marca el día como reclamado y guarda. Devuelve false si ya estaba reclamado. */
    public synchronized boolean markClaimed(UUID id, String name, int day) {
        Set<Integer> days = claimed.computeIfAbsent(id, k -> new TreeSet<>());
        boolean added = days.add(day);
        if (name != null) names.put(id, name);
        if (added) save();
        return added;
    }

    public synchronized void unmarkClaimed(UUID id, int day) {
        Set<Integer> days = claimed.get(id);
        if (days != null && days.remove(day)) save();
    }

    public synchronized List<Integer> claimedDays(UUID id) {
        Set<Integer> days = claimed.get(id);
        return days == null ? new ArrayList<>() : new ArrayList<>(days);
    }

    public synchronized int claimedCount(UUID id) {
        Set<Integer> days = claimed.get(id);
        return days == null ? 0 : days.size();
    }

    /** Reinicia el calendario del jugador (reclamaciones y registro del rango). */
    public synchronized void reset(UUID id) {
        claimed.remove(id);
        ranks.remove(id);
        save();
    }

    public synchronized boolean hasRank(UUID id) {
        return ranks.containsKey(id);
    }

    public synchronized long[] getRank(UUID id) {
        return ranks.get(id);
    }

    public synchronized void recordRank(UUID id, String name, long granted, long expires) {
        ranks.put(id, new long[]{granted, expires});
        if (name != null) names.put(id, name);
        save();
    }

    public synchronized Integer getOverrideDay() {
        return overrideDay;
    }

    public synchronized void setOverrideDay(Integer day) {
        this.overrideDay = day;
        save();
    }
}
