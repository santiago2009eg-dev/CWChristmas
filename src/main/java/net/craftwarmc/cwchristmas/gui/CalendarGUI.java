package net.craftwarmc.cwchristmas.gui;

import net.craftwarmc.cwchristmas.CWChristmasPlugin;
import net.craftwarmc.cwchristmas.manager.EventManager;
import net.craftwarmc.cwchristmas.model.DayState;
import net.craftwarmc.cwchristmas.model.Reward;
import net.craftwarmc.cwchristmas.util.Util;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Menú del calendario navideño (54 casillas). */
public final class CalendarGUI implements InventoryHolder {

    private static final int SIZE = 54;

    private final CWChristmasPlugin plugin;
    private final Player player;
    private final Inventory inventory;
    private final Map<Integer, Integer> slotToDay = new HashMap<>();
    private final List<Integer> finalDecorSlots = new ArrayList<>();
    private BukkitTask animation;
    private int frame = 0;
    private boolean closed = false;

    public CalendarGUI(CWChristmasPlugin plugin, Player player) {
        this.plugin = plugin;
        this.player = player;
        this.inventory = Bukkit.createInventory(this, SIZE, plugin.messages().get("gui.title"));
        render();
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    public UUID getPlayerId() {
        return player.getUniqueId();
    }

    public void open() {
        player.openInventory(inventory);
        plugin.registerGui(player.getUniqueId(), this);
        startAnimation();
    }

    public void refresh() {
        if (!closed) render();
    }

    public void onClose() {
        closed = true;
        stopAnimation();
        plugin.unregisterGui(player.getUniqueId(), this);
    }

    public void handleClick(int slot) {
        if (closed) return;
        if (slot == plugin.getConfig().getInt("gui.close-slot", 49)) {
            Bukkit.getScheduler().runTask(plugin, player::closeInventory);
            return;
        }
        Integer day = slotToDay.get(slot);
        if (day == null) return;
        plugin.claims().claim(player, day);
        refresh();
    }

    // ------------------------------------------------------------------ render

    private void render() {
        FileConfiguration cfg = plugin.getConfig();
        EventManager ev = plugin.events();
        inventory.clear();
        slotToDay.clear();
        finalDecorSlots.clear();

        List<Integer> daySlots = cfg.getIntegerList("gui.day-slots");
        List<Integer> dayIds = ev.dayIds();
        for (int i = 0; i < dayIds.size() && i < daySlots.size(); i++) {
            slotToDay.put(daySlots.get(i), dayIds.get(i));
        }

        // Fondo de cristales rojos, verdes y blancos
        List<Material> pattern = materials(cfg.getStringList("gui.filler-pattern"), Material.WHITE_STAINED_GLASS_PANE);
        for (int slot = 0; slot < SIZE; slot++) {
            if (slotToDay.containsKey(slot)) continue;
            int row = slot / 9;
            int col = slot % 9;
            inventory.setItem(slot, filler(pattern.get((row + col) % pattern.size())));
        }

        // Esquinas doradas
        Material corner = Util.material(cfg.getString("gui.corner-material"), Material.YELLOW_STAINED_GLASS_PANE);
        for (int slot : cfg.getIntegerList("gui.corners")) setSafe(slot, filler(corner));

        // Decoración extra "casilla:MATERIAL"
        for (String entry : cfg.getStringList("gui.extra-items")) {
            String[] parts = entry.split(":");
            if (parts.length != 2) continue;
            try {
                int slot = Integer.parseInt(parts[0].trim());
                Material mat = Util.material(parts[1], null);
                if (mat != null && !slotToDay.containsKey(slot)) setSafe(slot, filler(mat));
            } catch (NumberFormatException ignored) {
                // entrada inválida
            }
        }

        // Decoración animada del día final
        Material firstFrame = materials(cfg.getStringList("gui.final-decor-frames"), Material.YELLOW_STAINED_GLASS_PANE).get(0);
        for (int slot : cfg.getIntegerList("gui.final-decor-slots")) {
            if (slot < 0 || slot >= SIZE || slotToDay.containsKey(slot)) continue;
            finalDecorSlots.add(slot);
            inventory.setItem(slot, filler(firstFrame));
        }

        setSafe(cfg.getInt("gui.info-slot", 4), infoItem());
        setSafe(cfg.getInt("gui.close-slot", 49), closeItem());

        for (int i = 0; i < dayIds.size() && i < daySlots.size(); i++) {
            setSafe(daySlots.get(i), dayItem(dayIds.get(i), i));
        }
    }

    private ItemStack dayItem(int day, int index) {
        FileConfiguration cfg = plugin.getConfig();
        EventManager ev = plugin.events();
        DayState state = ev.stateOf(player.getUniqueId(), day);
        boolean isFinal = day == ev.getFinalDay();
        Reward reward = plugin.rewards().get(day);

        Material mat;
        String key;
        boolean glow = false;
        switch (state) {
            case CLAIMED:
                mat = Util.material(cfg.getString(isFinal ? "gui.materials.final-claimed" : "gui.materials.claimed"), Material.EMERALD);
                key = "gui.claimed";
                break;
            case AVAILABLE:
                if (isFinal) {
                    mat = Util.material(cfg.getString("gui.materials.final-available"), Material.CHEST);
                    glow = true;
                } else {
                    List<Material> boxes = materials(cfg.getStringList("gui.materials.available"), Material.RED_SHULKER_BOX);
                    mat = boxes.get(index % boxes.size());
                }
                key = "gui.available";
                break;
            case EXPIRED:
                mat = Util.material(cfg.getString(isFinal ? "gui.materials.final-locked" : "gui.materials.locked"), Material.BARRIER);
                key = "gui.expired";
                break;
            default:
                mat = Util.material(cfg.getString(isFinal ? "gui.materials.final-locked" : "gui.materials.locked"), Material.BARRIER);
                key = "gui.locked";
                break;
        }

        String date = Util.dateLabel(ev.dateOf(day));
        String rewardName = reward == null ? "?" : reward.getName();

        List<String> lore = new ArrayList<>();
        for (String line : plugin.messages().lines(key + ".lore", "{day}", String.valueOf(day), "{date}", date, "{reward}", rewardName)) {
            if (line.contains("{description}")) {
                if (reward == null) continue;
                if (reward.isHidden()) {
                    lore.add(plugin.messages().get("gui.hidden-description"));
                } else {
                    for (String d : reward.getDescription()) lore.add(Util.color(d));
                }
            } else {
                lore.add(line);
            }
        }

        ItemStack item = new ItemStack(mat, Math.max(1, Math.min(64, day)));
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(plugin.messages().get(key + ".name"));
            meta.setLore(lore);
            if (glow) Util.glow(meta);
            meta.addItemFlags(ItemFlag.values());
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack infoItem() {
        EventManager ev = plugin.events();
        Material mat = Util.material(plugin.getConfig().getString("gui.materials.info"), Material.NETHER_STAR);
        List<String> lore = plugin.messages().lines("gui.info.lore",
                "{today}", Util.dateLabel(ev.today()),
                "{claimed}", String.valueOf(plugin.data().claimedCount(player.getUniqueId())),
                "{total}", String.valueOf(ev.dayIds().size()));
        return simple(mat, plugin.messages().get("gui.info.name"), lore);
    }

    private ItemStack closeItem() {
        Material mat = Util.material(plugin.getConfig().getString("gui.materials.close"), Material.BARRIER);
        return simple(mat, plugin.messages().get("gui.close.name"), plugin.messages().lines("gui.close.lore"));
    }

    private ItemStack simple(Material mat, String name, List<String> lore) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            meta.setLore(lore);
            meta.addItemFlags(ItemFlag.values());
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack filler(Material material) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(" ");
            meta.addItemFlags(ItemFlag.values());
            item.setItemMeta(meta);
        }
        return item;
    }

    private void setSafe(int slot, ItemStack item) {
        if (slot >= 0 && slot < SIZE) inventory.setItem(slot, item);
    }

    private static List<Material> materials(List<String> names, Material fallback) {
        List<Material> out = new ArrayList<>();
        for (String n : names) {
            Material m = Util.material(n, null);
            if (m != null) out.add(m);
        }
        if (out.isEmpty()) out.add(fallback);
        return out;
    }

    // --------------------------------------------------------------- animación

    private void startAnimation() {
        if (finalDecorSlots.isEmpty()) return;
        FileConfiguration cfg = plugin.getConfig();
        int period = Math.max(2, cfg.getInt("gui.animation-ticks", 10));
        List<Material> frames = materials(cfg.getStringList("gui.final-decor-frames"), Material.YELLOW_STAINED_GLASS_PANE);
        animation = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (closed || !player.isOnline()) {
                stopAnimation();
                return;
            }
            frame++;
            for (int i = 0; i < finalDecorSlots.size(); i++) {
                inventory.setItem(finalDecorSlots.get(i), filler(frames.get((frame + i) % frames.size())));
            }
        }, period, period);
    }

    private void stopAnimation() {
        if (animation != null) {
            animation.cancel();
            animation = null;
        }
    }
}
