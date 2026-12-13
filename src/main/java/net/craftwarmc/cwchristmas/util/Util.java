package net.craftwarmc.cwchristmas.util;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Util {

    private static final Pattern HEX = Pattern.compile("&#([A-Fa-f0-9]{6})");
    private static final Locale ES = Locale.forLanguageTag("es-MX");
    private static final char SECTION = '\u00a7';

    private Util() {
    }

    /** Convierte &c y &#RRGGBB en colores de Minecraft. */
    public static String color(String text) {
        if (text == null) return "";
        Matcher m = HEX.matcher(text);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            StringBuilder rep = new StringBuilder().append(SECTION).append('x');
            for (char c : m.group(1).toCharArray()) {
                rep.append(SECTION).append(c);
            }
            m.appendReplacement(sb, Matcher.quoteReplacement(rep.toString()));
        }
        m.appendTail(sb);
        return ChatColor.translateAlternateColorCodes('&', sb.toString());
    }

    public static List<String> color(List<String> lines) {
        List<String> out = new ArrayList<>();
        if (lines == null) return out;
        for (String line : lines) out.add(color(line));
        return out;
    }

    /** Reemplaza pares clave/valor: replace(texto, "{a}", "1", "{b}", "2"). */
    public static String replace(String text, String... pairs) {
        if (text == null) return "";
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            text = text.replace(pairs[i], String.valueOf(pairs[i + 1]));
        }
        return text;
    }

    public static Material material(String name, Material fallback) {
        if (name == null || name.isBlank()) return fallback;
        Material m = Material.matchMaterial(name.trim().toUpperCase(Locale.ROOT));
        return m != null ? m : fallback;
    }

    public static String dateLabel(LocalDate date) {
        if (date == null) return "?";
        return date.getDayOfMonth() + " de " + date.getMonth().getDisplayName(TextStyle.FULL, ES);
    }

    /** Busca un encantamiento por su nombre (ej: sharpness) sin depender de la versión del servidor. */
    public static Enchantment enchant(String name) {
        try {
            Object o = Enchantment.class.getMethod("getByKey", NamespacedKey.class)
                    .invoke(null, NamespacedKey.minecraft(name.trim().toLowerCase(Locale.ROOT)));
            return o instanceof Enchantment ? (Enchantment) o : null;
        } catch (Throwable t) {
            return null;
        }
    }

    public static void glow(ItemMeta meta) {
        Enchantment e = enchant("unbreaking");
        if (e != null) {
            meta.addEnchant(e, 1, true);
            meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
        }
    }

    public static ItemStack item(Material material, int amount, String name, List<String> lore, boolean glow) {
        ItemStack item = new ItemStack(material, Math.max(1, Math.min(64, amount)));
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            if (name != null) meta.setDisplayName(color(name));
            if (lore != null && !lore.isEmpty()) meta.setLore(color(lore));
            if (glow) glow(meta);
            item.setItemMeta(meta);
        }
        return item;
    }
}
