package net.craftwarmc.cwchristmas.command;

import net.craftwarmc.cwchristmas.CWChristmasPlugin;
import net.craftwarmc.cwchristmas.manager.MessageManager;
import net.craftwarmc.cwchristmas.util.Util;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import java.util.UUID;

/** /cwchristmas reload | give | reset | setday | info */
public final class AdminCommand implements CommandExecutor, TabCompleter {

    private static final List<String> SUBS = List.of("reload", "give", "reset", "setday", "info");

    private final CWChristmasPlugin plugin;

    public AdminCommand(CWChristmasPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        MessageManager m = plugin.messages();
        if (!sender.hasPermission("cwchristmas.admin")) {
            m.send(sender, "no-permission");
            return true;
        }
        if (args.length == 0) {
            m.send(sender, "admin.usage");
            return true;
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "reload":
                plugin.reloadAll();
                m.send(sender, "reload-ok");
                break;
            case "give":
                handleGive(sender, args);
                break;
            case "reset":
                handleReset(sender, args);
                break;
            case "setday":
                handleSetDay(sender, args);
                break;
            case "info":
                handleInfo(sender, args);
                break;
            default:
                m.send(sender, "admin.usage");
                break;
        }
        return true;
    }

    private void handleGive(CommandSender sender, String[] args) {
        MessageManager m = plugin.messages();
        if (args.length < 3) {
            m.send(sender, "admin.usage");
            return;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            m.send(sender, "admin.player-not-found", "{player}", args[1]);
            return;
        }
        Integer day = parseDay(args[2]);
        if (day == null || plugin.rewards().get(day) == null || plugin.events().dateOf(day) == null) {
            m.send(sender, "admin.unknown-day");
            return;
        }
        boolean force = args.length > 3 && args[3].equalsIgnoreCase("force");
        if (!force && plugin.data().isClaimed(target.getUniqueId(), day)) {
            m.send(sender, "admin.give-already", "{player}", target.getName(), "{day}", String.valueOf(day));
            return;
        }
        if (plugin.claims().adminGive(target, day, force)) {
            m.send(sender, "admin.give-ok", "{player}", target.getName(), "{day}", String.valueOf(day));
        } else {
            m.send(sender, "admin.give-failed");
        }
    }

    private void handleReset(CommandSender sender, String[] args) {
        MessageManager m = plugin.messages();
        if (args.length < 2) {
            m.send(sender, "admin.usage");
            return;
        }
        OfflinePlayer target = findPlayer(args[1]);
        if (target == null) {
            m.send(sender, "admin.player-not-found", "{player}", args[1]);
            return;
        }
        plugin.data().reset(target.getUniqueId());
        plugin.refreshGui(target.getUniqueId());
        m.send(sender, "admin.reset-ok", "{player}", args[1]);
    }

    private void handleSetDay(CommandSender sender, String[] args) {
        MessageManager m = plugin.messages();
        if (args.length < 2) {
            m.send(sender, "admin.usage");
            return;
        }
        String arg = args[1].toLowerCase(Locale.ROOT);
        if (arg.equals("off") || arg.equals("reset") || arg.equals("auto")) {
            plugin.data().setOverrideDay(null);
            plugin.refreshAllGuis();
            m.send(sender, "admin.setday-off", "{date}", Util.dateLabel(plugin.events().today()));
            return;
        }
        Integer day = parseDay(arg);
        if (day == null || plugin.events().dateOf(day) == null) {
            m.send(sender, "admin.unknown-day");
            return;
        }
        plugin.data().setOverrideDay(day);
        plugin.refreshAllGuis();
        m.send(sender, "admin.setday-ok", "{date}", Util.dateLabel(plugin.events().dateOf(day)));
    }

    private void handleInfo(CommandSender sender, String[] args) {
        MessageManager m = plugin.messages();
        if (args.length < 2) {
            m.send(sender, "admin.usage");
            return;
        }
        OfflinePlayer target = findPlayer(args[1]);
        if (target == null) {
            m.send(sender, "admin.player-not-found", "{player}", args[1]);
            return;
        }
        UUID id = target.getUniqueId();
        sender.sendMessage(m.get("admin.info-header", "{player}", args[1]));

        List<Integer> days = plugin.data().claimedDays(id);
        if (days.isEmpty()) {
            sender.sendMessage(m.get("admin.info-none"));
        } else {
            StringBuilder sb = new StringBuilder();
            for (int d : days) {
                if (sb.length() > 0) sb.append("&7, &a");
                sb.append(d);
            }
            sender.sendMessage(m.get("admin.info-claimed", "{count}", String.valueOf(days.size()), "{days}", Util.color(sb.toString())));
        }

        long[] rank = plugin.data().getRank(id);
        if (rank == null) {
            sender.sendMessage(m.get("admin.info-rank-no"));
        } else {
            SimpleDateFormat fmt = new SimpleDateFormat("dd/MM/yyyy HH:mm");
            fmt.setTimeZone(TimeZone.getTimeZone(plugin.events().getZone()));
            sender.sendMessage(m.get("admin.info-rank-yes", "{expires}", fmt.format(new Date(rank[1]))));
        }
    }

    private OfflinePlayer findPlayer(String name) {
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) return online;
        OfflinePlayer offline = Bukkit.getOfflinePlayer(name);
        return offline.hasPlayedBefore() ? offline : null;
    }

    private Integer parseDay(String text) {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("cwchristmas.admin")) return new ArrayList<>();
        if (args.length == 1) return filter(SUBS, args[0]);

        String sub = args[0].toLowerCase(Locale.ROOT);
        if (args.length == 2) {
            if (sub.equals("give") || sub.equals("reset") || sub.equals("info")) {
                List<String> names = new ArrayList<>();
                for (Player p : Bukkit.getOnlinePlayers()) names.add(p.getName());
                return filter(names, args[1]);
            }
            if (sub.equals("setday")) {
                List<String> options = new ArrayList<>();
                options.add("off");
                for (int d : plugin.events().dayIds()) options.add(String.valueOf(d));
                return filter(options, args[1]);
            }
        }
        if (args.length == 3 && sub.equals("give")) {
            List<String> options = new ArrayList<>();
            for (int d : plugin.events().dayIds()) options.add(String.valueOf(d));
            return filter(options, args[2]);
        }
        if (args.length == 4 && sub.equals("give")) return filter(List.of("force"), args[3]);
        return new ArrayList<>();
    }

    private List<String> filter(List<String> options, String prefix) {
        List<String> out = new ArrayList<>();
        String p = prefix.toLowerCase(Locale.ROOT);
        for (String o : options) {
            if (o.toLowerCase(Locale.ROOT).startsWith(p)) out.add(o);
        }
        return out;
    }
}
