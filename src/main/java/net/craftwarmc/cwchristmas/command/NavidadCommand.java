package net.craftwarmc.cwchristmas.command;

import net.craftwarmc.cwchristmas.CWChristmasPlugin;
import net.craftwarmc.cwchristmas.gui.CalendarGUI;
import net.craftwarmc.cwchristmas.manager.EventManager;
import net.craftwarmc.cwchristmas.util.Util;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** /navidad (alias /christmas): abre el calendario navideño. */
public final class NavidadCommand implements CommandExecutor {

    private final CWChristmasPlugin plugin;

    public NavidadCommand(CWChristmasPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            plugin.messages().send(sender, "only-players");
            return true;
        }
        Player player = (Player) sender;
        if (!player.hasPermission("cwchristmas.use")) {
            plugin.messages().send(player, "no-permission");
            return true;
        }

        EventManager ev = plugin.events();
        if (ev.today().isBefore(ev.getStart())) {
            plugin.messages().send(player, "event-not-started-on-open", "{start}", Util.dateLabel(ev.getStart()));
        } else if (ev.today().isAfter(ev.getEnd())) {
            plugin.messages().send(player, "event-ended-on-open");
        }

        new CalendarGUI(plugin, player).open();
        plugin.effects().openMenu(player);
        return true;
    }
}
