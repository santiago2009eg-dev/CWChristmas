package net.craftwarmc.cwchristmas.manager;

import net.craftwarmc.cwchristmas.CWChristmasPlugin;
import net.craftwarmc.cwchristmas.util.Util;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public final class MessageManager {

    private final CWChristmasPlugin plugin;
    private FileConfiguration cfg = new YamlConfiguration();

    public MessageManager(CWChristmasPlugin plugin) {
        this.plugin = plugin;
    }

    public void reload() {
        File file = new File(plugin.getDataFolder(), "messages.yml");
        if (!file.exists()) plugin.saveResource("messages.yml", false);
        cfg = YamlConfiguration.loadConfiguration(file);
    }

    public String prefixRaw() {
        return cfg.getString("prefix", "&8[&c&lCRAFTWARMC &f&lNAVIDAD&8]");
    }

    public String raw(String key) {
        return cfg.getString(key, "&cMensaje faltante: " + key);
    }

    public boolean isList(String key) {
        return cfg.isList(key);
    }

    private String format(String raw, String... pairs) {
        return Util.color(Util.replace(raw.replace("{prefix}", prefixRaw()), pairs));
    }

    /** Texto con colores, sin prefijo. */
    public String get(String key, String... pairs) {
        return format(raw(key), pairs);
    }

    /** Texto con colores, con el prefijo oficial al inicio. */
    public String prefixed(String key, String... pairs) {
        return Util.color(prefixRaw() + " ") + get(key, pairs);
    }

    /** Todas las líneas de una clave (lista o texto simple), sin prefijo extra. */
    public List<String> lines(String key, String... pairs) {
        List<String> out = new ArrayList<>();
        if (cfg.isList(key)) {
            for (String line : cfg.getStringList(key)) out.add(format(line, pairs));
        } else {
            out.add(get(key, pairs));
        }
        return out;
    }

    /** Envía un mensaje. Si es lista se envía tal cual; si es texto se le añade el prefijo. */
    public void send(CommandSender to, String key, String... pairs) {
        if (cfg.isList(key)) {
            for (String line : lines(key, pairs)) to.sendMessage(line);
        } else {
            to.sendMessage(prefixed(key, pairs));
        }
    }
}
