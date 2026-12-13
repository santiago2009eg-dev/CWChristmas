package net.craftwarmc.cwchristmas;

import net.craftwarmc.cwchristmas.command.AdminCommand;
import net.craftwarmc.cwchristmas.command.NavidadCommand;
import net.craftwarmc.cwchristmas.gui.CalendarGUI;
import net.craftwarmc.cwchristmas.gui.GuiListener;
import net.craftwarmc.cwchristmas.hook.LuckPermsHook;
import net.craftwarmc.cwchristmas.manager.DataManager;
import net.craftwarmc.cwchristmas.manager.EffectManager;
import net.craftwarmc.cwchristmas.manager.EventManager;
import net.craftwarmc.cwchristmas.manager.MessageManager;
import net.craftwarmc.cwchristmas.manager.RewardManager;
import net.craftwarmc.cwchristmas.service.ClaimService;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** CWChristmas - CRAFTWARMC CHRISTMAS 2026 | CRAFTWARMC NETWORK */
public final class CWChristmasPlugin extends JavaPlugin {

    private MessageManager messages;
    private DataManager data;
    private EventManager events;
    private RewardManager rewards;
    private EffectManager effects;
    private LuckPermsHook luckPerms;
    private ClaimService claims;

    private final Map<UUID, CalendarGUI> openGuis = new HashMap<>();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        saveResourceIfMissing("messages.yml");
        saveResourceIfMissing("rewards.yml");

        messages = new MessageManager(this);
        data = new DataManager(this);
        events = new EventManager(this);
        rewards = new RewardManager(this);
        effects = new EffectManager(this);
        luckPerms = new LuckPermsHook(this);
        claims = new ClaimService(this);

        messages.reload();
        data.load();
        events.reload();
        rewards.reload();

        if (luckPerms.hook()) {
            getLogger().info("Integración con LuckPerms activada.");
        } else {
            getLogger().warning("LuckPerms no detectado: el regalo del rango NAVIDAD no se podrá entregar hasta instalarlo.");
        }

        PluginCommand navidad = getCommand("navidad");
        if (navidad != null) navidad.setExecutor(new NavidadCommand(this));

        AdminCommand admin = new AdminCommand(this);
        PluginCommand adminCmd = getCommand("cwchristmas");
        if (adminCmd != null) {
            adminCmd.setExecutor(admin);
            adminCmd.setTabCompleter(admin);
        }

        getServer().getPluginManager().registerEvents(new GuiListener(this), this);

        Integer override = data.getOverrideDay();
        if (override != null) {
            getLogger().warning("¡ATENCIÓN! Hay un día activo forzado con /cwchristmas setday (día " + override
                    + "). Usa /cwchristmas setday off para volver al reloj real.");
        }
        getLogger().info("CWChristmas activado: " + events.getStart() + " -> " + events.getEnd()
                + " (" + events.getZone() + ")");
    }

    @Override
    public void onDisable() {
        for (CalendarGUI gui : new ArrayList<>(openGuis.values())) {
            Player p = getServer().getPlayer(gui.getPlayerId());
            if (p != null) p.closeInventory();
        }
        openGuis.clear();
        if (data != null) data.save();
    }

    public void reloadAll() {
        reloadConfig();
        messages.reload();
        events.reload();
        rewards.reload();
        refreshAllGuis();
    }

    private void saveResourceIfMissing(String name) {
        if (!new File(getDataFolder(), name).exists()) saveResource(name, false);
    }

    // ------------------------------------------------------------ menús abiertos

    public void registerGui(UUID id, CalendarGUI gui) {
        openGuis.put(id, gui);
    }

    public void unregisterGui(UUID id, CalendarGUI gui) {
        openGuis.remove(id, gui);
    }

    public void refreshGui(UUID id) {
        CalendarGUI gui = openGuis.get(id);
        if (gui != null) gui.refresh();
    }

    public void refreshAllGuis() {
        for (CalendarGUI gui : new ArrayList<>(openGuis.values())) gui.refresh();
    }

    // ------------------------------------------------------------------ getters

    public MessageManager messages() { return messages; }
    public DataManager data() { return data; }
    public EventManager events() { return events; }
    public RewardManager rewards() { return rewards; }
    public EffectManager effects() { return effects; }
    public LuckPermsHook luckPerms() { return luckPerms; }
    public ClaimService claims() { return claims; }
}
