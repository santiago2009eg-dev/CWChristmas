package net.craftwarmc.cwchristmas.manager;

import net.craftwarmc.cwchristmas.CWChristmasPlugin;
import net.craftwarmc.cwchristmas.model.ItemSpec;
import net.craftwarmc.cwchristmas.model.Reward;
import net.craftwarmc.cwchristmas.util.Util;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

public final class RewardManager {

    private final CWChristmasPlugin plugin;
    private final Map<Integer, Reward> rewards = new LinkedHashMap<>();

    public RewardManager(CWChristmasPlugin plugin) {
        this.plugin = plugin;
    }

    public void reload() {
        rewards.clear();
        File file = new File(plugin.getDataFolder(), "rewards.yml");
        if (!file.exists()) plugin.saveResource("rewards.yml", false);
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection days = yaml.getConfigurationSection("days");
        if (days == null) {
            plugin.getLogger().warning("rewards.yml no tiene la sección 'days'.");
            return;
        }
        for (String key : days.getKeys(false)) {
            int day;
            try {
                day = Integer.parseInt(key.trim());
            } catch (NumberFormatException e) {
                plugin.getLogger().warning("Día inválido en rewards.yml: " + key);
                continue;
            }
            ConfigurationSection s = days.getConfigurationSection(key);
            if (s == null) continue;
            rewards.put(day, Reward.parse(day, s, plugin.getLogger()));
        }
        for (int day : plugin.events().dayIds()) {
            if (!rewards.containsKey(day)) {
                plugin.getLogger().warning("El día " + day + " no tiene recompensa en rewards.yml.");
            }
        }
    }

    public Reward get(int day) {
        return rewards.get(day);
    }

    /**
     * Entrega el contenido de la recompensa (comandos, objetos y mensajes).
     * Si es una recompensa sorpresa, elige una opción al azar según su peso.
     */
    public Reward deliver(Player player, Reward base) {
        Reward chosen = base.isRandom() ? pickRandom(base) : base;

        if (chosen != base) {
            for (String line : base.getMessages()) player.sendMessage(Util.color(apply(line, player, base, chosen)));
        }

        for (String command : chosen.getCommands()) {
            String cmd = apply(command, player, base, chosen).trim();
            if (cmd.startsWith("/")) cmd = cmd.substring(1);
            if (cmd.isEmpty()) continue;
            boolean ok = Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);
            if (!ok) {
                plugin.getLogger().warning("El comando de recompensa del día " + base.getDay()
                        + " no se pudo ejecutar (¿existe?): " + cmd);
            }
        }

        boolean full = false;
        for (ItemSpec spec : chosen.getItems()) {
            ItemStack item = spec.build(player.getName());
            Map<Integer, ItemStack> left = player.getInventory().addItem(item);
            for (ItemStack rest : left.values()) {
                player.getWorld().dropItemNaturally(player.getLocation(), rest);
                full = true;
            }
        }

        for (String line : chosen.getMessages()) player.sendMessage(Util.color(apply(line, player, base, chosen)));
        if (full) plugin.messages().send(player, "claim.inventory-full");
        return chosen;
    }

    private Reward pickRandom(Reward base) {
        List<Reward> options = base.getOptions();
        int total = 0;
        for (Reward o : options) total += Math.max(0, o.getWeight());
        if (total <= 0) return base;
        int roll = ThreadLocalRandom.current().nextInt(total);
        for (Reward o : options) {
            roll -= Math.max(0, o.getWeight());
            if (roll < 0) return o;
        }
        return base;
    }

    private String apply(String text, Player player, Reward base, Reward chosen) {
        String replaced = Util.replace(text,
                "{player}", player.getName(),
                "{uuid}", player.getUniqueId().toString(),
                "{day}", String.valueOf(base.getDay()),
                "{reward}", chosen.getName());
        return replaced.replace("{prefix}", plugin.messages().prefixRaw());
    }
}
