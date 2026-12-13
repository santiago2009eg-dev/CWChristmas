package net.craftwarmc.cwchristmas.hook;

import net.luckperms.api.LuckPerms;
import net.luckperms.api.model.group.Group;
import net.luckperms.api.model.group.GroupManager;
import net.luckperms.api.node.NodeType;
import net.luckperms.api.node.types.InheritanceNode;
import net.luckperms.api.node.types.PrefixNode;
import org.bukkit.Bukkit;
import org.bukkit.plugin.RegisteredServiceProvider;

import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Único lugar donde se usa la API de LuckPerms.
 * Solo se carga si LuckPerms está instalado (ver LuckPermsHook).
 */
final class LuckPermsBridge {

    private LuckPerms api;

    boolean init() {
        RegisteredServiceProvider<LuckPerms> rsp = Bukkit.getServicesManager().getRegistration(LuckPerms.class);
        if (rsp == null) return false;
        api = rsp.getProvider();
        return api != null;
    }

    CompletableFuture<Boolean> grantTemporaryGroup(UUID uuid, String groupName, Duration duration,
                                                   boolean createIfMissing, String prefix, int prefixPriority) {
        GroupManager groups = api.getGroupManager();
        Group existing = groups.getGroup(groupName);

        CompletableFuture<Group> groupFuture;
        if (existing != null) {
            groupFuture = CompletableFuture.completedFuture(existing);
        } else if (createIfMissing) {
            groupFuture = groups.createAndLoadGroup(groupName).thenApply(group -> {
                if (prefix != null && !prefix.isEmpty()) {
                    group.data().add(PrefixNode.builder(prefix, prefixPriority).build());
                }
                groups.saveGroup(group);
                return group;
            });
        } else {
            return CompletableFuture.completedFuture(false);
        }

        return groupFuture
                .thenCompose(group -> api.getUserManager().loadUser(uuid))
                .thenCompose(user -> {
                    // Solo reemplaza una versión TEMPORAL previa del mismo grupo.
                    // Nunca toca los rangos permanentes del jugador.
                    user.data().clear(NodeType.INHERITANCE.predicate(
                            node -> node.getGroupName().equalsIgnoreCase(groupName) && node.hasExpiry()));
                    user.data().add(InheritanceNode.builder(groupName).expiry(duration).build());
                    return api.getUserManager().saveUser(user);
                })
                .thenApply(v -> Boolean.TRUE)
                .exceptionally(ex -> {
                    Bukkit.getLogger().severe("[CWChristmas] Error de LuckPerms: " + ex.getMessage());
                    return Boolean.FALSE;
                });
    }
}
