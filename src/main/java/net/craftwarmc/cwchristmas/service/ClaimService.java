package net.craftwarmc.cwchristmas.service;

import net.craftwarmc.cwchristmas.CWChristmasPlugin;
import net.craftwarmc.cwchristmas.manager.EventManager;
import net.craftwarmc.cwchristmas.model.Reward;
import net.craftwarmc.cwchristmas.util.Util;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.util.UUID;

/**
 * Lógica de reclamación. Regla clave anti-duplicación: el día se marca como reclamado
 * y se guarda en disco ANTES de entregar cualquier premio.
 */
public final class ClaimService {

    public enum ClaimCheck {
        OK, NO_REWARD, EVENT_NOT_STARTED, EVENT_ENDED, ALREADY_CLAIMED, NOT_YET, EXPIRED
    }

    private final CWChristmasPlugin plugin;

    public ClaimService(CWChristmasPlugin plugin) {
        this.plugin = plugin;
    }

    public ClaimCheck check(UUID id, int day) {
        EventManager ev = plugin.events();
        if (ev.dateOf(day) == null || plugin.rewards().get(day) == null) return ClaimCheck.NO_REWARD;
        switch (ev.stateOf(id, day)) {
            case AVAILABLE:
                return ClaimCheck.OK;
            case CLAIMED:
                return ClaimCheck.ALREADY_CLAIMED;
            case EXPIRED:
                return ev.today().isAfter(ev.getEnd()) ? ClaimCheck.EVENT_ENDED : ClaimCheck.EXPIRED;
            default:
                return ev.today().isBefore(ev.getStart()) ? ClaimCheck.EVENT_NOT_STARTED : ClaimCheck.NOT_YET;
        }
    }

    /** Reclamación hecha por el jugador desde el menú (respeta fechas y reglas). */
    public void claim(Player player, int day) {
        if (!player.hasPermission("cwchristmas.use")) {
            plugin.messages().send(player, "no-permission");
            return;
        }
        ClaimCheck check = check(player.getUniqueId(), day);
        if (check != ClaimCheck.OK) {
            deny(player, check, day);
            return;
        }
        process(player, plugin.rewards().get(day), day, false);
    }

    /** Entrega desde un administrador (ignora fechas). */
    public boolean adminGive(Player target, int day, boolean force) {
        Reward reward = plugin.rewards().get(day);
        if (reward == null) return false;
        return process(target, reward, day, force);
    }

    private boolean process(Player player, Reward reward, int day, boolean force) {
        UUID id = player.getUniqueId();

        if (reward.isRank()) {
            if (!plugin.luckPerms().isAvailable()) {
                plugin.messages().send(player, "rank.unavailable");
                return false;
            }
            if (plugin.data().hasRank(id) && !force) {
                plugin.messages().send(player, "rank.already");
                return false;
            }
        }

        // 1) Marcar y guardar ANTES de entregar (protección contra duplicación)
        boolean newlyMarked = plugin.data().markClaimed(id, player.getName(), day);

        // 2) Entregar
        if (reward.isRank()) {
            grantRank(player, reward, day, newlyMarked);
        } else {
            plugin.rewards().deliver(player, reward);
            plugin.effects().claim(player);
            plugin.refreshGui(id);
        }
        return true;
    }

    private void grantRank(Player player, Reward reward, int day, boolean newlyMarked) {
        FileConfiguration cfg = plugin.getConfig();
        final UUID id = player.getUniqueId();
        final String playerName = player.getName();
        final int days = Math.max(1, cfg.getInt("rank.duration-days", 7));
        final String group = cfg.getString("rank.group", "navidad");

        plugin.luckPerms().grantTemporaryGroup(
                id, group, Duration.ofDays(days),
                cfg.getBoolean("rank.create-group-if-missing", true),
                cfg.getString("rank.prefix", ""),
                cfg.getInt("rank.prefix-priority", 100)
        ).whenComplete((ok, error) -> Bukkit.getScheduler().runTask(plugin, () -> {
            Player online = Bukkit.getPlayer(id);

            if (error != null || !Boolean.TRUE.equals(ok)) {
                // Si falló LuckPerms no se consume el regalo: se devuelve para que pueda reintentar.
                if (newlyMarked) plugin.data().unmarkClaimed(id, day);
                plugin.getLogger().severe("No se pudo entregar el rango " + group + " a " + playerName
                        + (error != null ? ": " + error.getMessage() : "."));
                if (online != null) {
                    plugin.messages().send(online, "rank.failed");
                    plugin.refreshGui(id);
                }
                return;
            }

            long now = System.currentTimeMillis();
            plugin.data().recordRank(id, playerName, now, now + days * 86_400_000L);
            plugin.getLogger().info("Rango " + group + " entregado a " + playerName + " por " + days + " días.");

            if (online == null) return;

            // Premios extra opcionales del día final
            plugin.rewards().deliver(online, reward);

            String daysText = String.valueOf(days);
            for (String line : plugin.messages().lines("rank.message", "{days}", daysText, "{player}", playerName)) {
                online.sendMessage(line);
            }
            online.sendTitle(
                    plugin.messages().get("rank.title", "{days}", daysText),
                    plugin.messages().get("rank.subtitle", "{days}", daysText),
                    10, 80, 20);
            for (String line : plugin.messages().lines("rank.broadcast", "{days}", daysText, "{player}", playerName)) {
                if (!line.trim().isEmpty()) Bukkit.broadcastMessage(line);
            }
            plugin.effects().claim(online);
            plugin.effects().finalReward(online);
            plugin.refreshGui(id);
        }));
    }

    private void deny(Player player, ClaimCheck check, int day) {
        String key;
        switch (check) {
            case ALREADY_CLAIMED: key = "errors.already-claimed"; break;
            case NOT_YET: key = "errors.not-yet"; break;
            case EXPIRED: key = "errors.expired"; break;
            case EVENT_NOT_STARTED: key = "errors.event-not-started"; break;
            case EVENT_ENDED: key = "errors.event-ended"; break;
            default: key = "errors.no-reward"; break;
        }
        plugin.messages().send(player, key,
                "{day}", String.valueOf(day),
                "{date}", Util.dateLabel(plugin.events().dateOf(day)));
        plugin.effects().deny(player);
    }
}
