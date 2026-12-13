package net.craftwarmc.cwchristmas.hook;

import net.craftwarmc.cwchristmas.CWChristmasPlugin;
import org.bukkit.Bukkit;

import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/** Integración con LuckPerms (softdepend). Si no está instalado, el plugin sigue funcionando sin el rango. */
public final class LuckPermsHook {

    private final CWChristmasPlugin plugin;
    private LuckPermsBridge bridge;

    public LuckPermsHook(CWChristmasPlugin plugin) {
        this.plugin = plugin;
    }

    public boolean hook() {
        try {
            if (Bukkit.getPluginManager().getPlugin("LuckPerms") == null) return false;
            LuckPermsBridge candidate = new LuckPermsBridge();
            if (candidate.init()) {
                bridge = candidate;
                return true;
            }
        } catch (Throwable t) {
            plugin.getLogger().warning("No se pudo enlazar con LuckPerms: " + t.getMessage());
        }
        return false;
    }

    public boolean isAvailable() {
        return bridge != null || hook();
    }

    /** Entrega el grupo de forma temporal. LuckPerms lo retira solo al vencer. */
    public CompletableFuture<Boolean> grantTemporaryGroup(UUID uuid, String group, Duration duration,
                                                          boolean createIfMissing, String prefix, int prefixPriority) {
        if (!isAvailable()) return CompletableFuture.completedFuture(false);
        try {
            return bridge.grantTemporaryGroup(uuid, group, duration, createIfMissing, prefix, prefixPriority);
        } catch (Throwable t) {
            plugin.getLogger().severe("Error al entregar el rango: " + t.getMessage());
            return CompletableFuture.completedFuture(false);
        }
    }
}
