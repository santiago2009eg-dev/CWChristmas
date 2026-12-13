package net.craftwarmc.cwchristmas.gui;

import net.craftwarmc.cwchristmas.CWChristmasPlugin;
import net.craftwarmc.cwchristmas.model.DayState;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.Inventory;

public final class GuiListener implements Listener {

    private final CWChristmasPlugin plugin;

    public GuiListener(CWChristmasPlugin plugin) {
        this.plugin = plugin;
    }

    /** Protección total: nadie puede sacar, mover ni intercambiar objetos del menú. */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onClick(InventoryClickEvent event) {
        Inventory top = event.getInventory();
        if (!(top.getHolder() instanceof CalendarGUI)) return;
        event.setCancelled(true);

        int raw = event.getRawSlot();
        if (raw < 0 || raw >= top.getSize()) return;
        if (!(event.getWhoClicked() instanceof Player)) return;

        CalendarGUI gui = (CalendarGUI) top.getHolder();
        if (!gui.getPlayerId().equals(event.getWhoClicked().getUniqueId())) return;
        gui.handleClick(raw);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder() instanceof CalendarGUI) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (event.getInventory().getHolder() instanceof CalendarGUI) {
            ((CalendarGUI) event.getInventory().getHolder()).onClose();
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        if (!plugin.getConfig().getBoolean("join-reminder", true)) return;
        Player player = event.getPlayer();
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!player.isOnline() || !player.hasPermission("cwchristmas.use")) return;
            Integer day = plugin.events().todayDayId();
            if (day == null) return;
            if (plugin.events().stateOf(player.getUniqueId(), day) == DayState.AVAILABLE) {
                plugin.messages().send(player, "join-reminder");
            }
        }, 60L);
    }
}
