package net.craftwarmc.cwchristmas.model;

import net.craftwarmc.cwchristmas.util.Util;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

/** Objeto configurable de rewards.yml. */
public final class ItemSpec {

    private final Material material;
    private final int amount;
    private final String name;
    private final List<String> lore;
    private final List<String> enchants;
    private final boolean glow;

    private ItemSpec(Material material, int amount, String name, List<String> lore, List<String> enchants, boolean glow) {
        this.material = material;
        this.amount = amount;
        this.name = name;
        this.lore = lore;
        this.enchants = enchants;
        this.glow = glow;
    }

    public static ItemSpec fromMap(Map<?, ?> map, Logger log) {
        Object matObj = map.get("material");
        Material mat = Util.material(matObj == null ? null : String.valueOf(matObj), null);
        if (mat == null) {
            log.warning("Material inválido en un objeto de rewards.yml: " + matObj);
            return null;
        }
        int amount = 1;
        Object amountObj = map.get("amount");
        if (amountObj instanceof Number) {
            amount = ((Number) amountObj).intValue();
        } else if (amountObj != null) {
            try {
                amount = Integer.parseInt(String.valueOf(amountObj).trim());
            } catch (NumberFormatException ignored) {
                // se queda en 1
            }
        }
        Object nameObj = map.get("name");
        String name = nameObj == null ? null : String.valueOf(nameObj);
        boolean glow = "true".equalsIgnoreCase(String.valueOf(map.get("glow")));
        return new ItemSpec(mat, amount, name, toList(map.get("lore")), toList(map.get("enchants")), glow);
    }

    private static List<String> toList(Object o) {
        List<String> out = new ArrayList<>();
        if (o instanceof List<?>) {
            for (Object e : (List<?>) o) out.add(String.valueOf(e));
        }
        return out;
    }

    public ItemStack build(String playerName) {
        List<String> parsedLore = new ArrayList<>();
        for (String line : lore) parsedLore.add(Util.replace(line, "{player}", playerName));
        String parsedName = name == null ? null : Util.replace(name, "{player}", playerName);
        ItemStack item = Util.item(material, amount, parsedName, parsedLore, glow);
        if (!enchants.isEmpty()) {
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                for (String entry : enchants) {
                    String[] parts = entry.split(":");
                    Enchantment enchantment = Util.enchant(parts[0]);
                    if (enchantment == null) continue;
                    int level = 1;
                    if (parts.length > 1) {
                        try {
                            level = Integer.parseInt(parts[1].trim());
                        } catch (NumberFormatException ignored) {
                            // nivel 1
                        }
                    }
                    meta.addEnchant(enchantment, level, true);
                }
                item.setItemMeta(meta);
            }
        }
        return item;
    }
}
