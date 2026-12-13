package net.craftwarmc.cwchristmas.manager;

import net.craftwarmc.cwchristmas.CWChristmasPlugin;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

/** Sonidos, partículas y animaciones. Todo se lee de config.yml (sección effects). */
public final class EffectManager {

    private final CWChristmasPlugin plugin;

    public EffectManager(CWChristmasPlugin plugin) {
        this.plugin = plugin;
    }

    public void openMenu(Player player) {
        sound(player, "effects.open");
        spawn(player, "effects.open", false);
    }

    public void claim(Player player) {
        sound(player, "effects.claim");
        spawn(player, "effects.claim", true);
    }

    public void deny(Player player) {
        sound(player, "effects.deny");
    }

    /** Efectos especiales del regalo final: sonido, partículas, fuegos artificiales y espiral dorada. */
    public void finalReward(Player player) {
        FileConfiguration cfg = plugin.getConfig();
        sound(player, "effects.final");
        spawn(player, "effects.final", true);
        fireworks(player);

        final int duration = cfg.getInt("effects.final.duration-ticks", 80);
        final Particle dust = resolve("DUST");
        final Particle snow = resolve("SNOWFLAKE");
        final Object gold = new Particle.DustOptions(Color.fromRGB(255, 200, 0), 1.4f);
        final Object none = null;

        new BukkitRunnable() {
            int tick = 0;

            @Override
            public void run() {
                if (!player.isOnline() || tick >= duration) {
                    cancel();
                    return;
                }
                Location base = player.getLocation();
                World world = player.getWorld();
                double y = (tick % 40) * 0.05;
                for (int i = 0; i < 2; i++) {
                    double angle = tick * 0.35 + i * Math.PI;
                    Location loc = base.clone().add(Math.cos(angle) * 1.2, y, Math.sin(angle) * 1.2);
                    try {
                        if (dust != null) world.spawnParticle(dust, loc, 1, 0.0, 0.0, 0.0, 0.0, gold);
                        if (snow != null) world.spawnParticle(snow, loc, 1, 0.05, 0.05, 0.05, 0.0, none);
                    } catch (Throwable ignored) {
                        // partícula no soportada en esta versión
                    }
                }
                tick++;
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    private void fireworks(Player player) {
        for (int i = 0; i < 3; i++) {
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (!player.isOnline()) return;
                ThreadLocalRandom r = ThreadLocalRandom.current();
                Location loc = player.getLocation().add(r.nextDouble(-3, 3), 7, r.nextDouble(-3, 3));
                try {
                    Firework fw = player.getWorld().spawn(loc, Firework.class);
                    FireworkMeta meta = fw.getFireworkMeta();
                    meta.addEffect(FireworkEffect.builder()
                            .with(FireworkEffect.Type.STAR)
                            .withColor(Color.RED, Color.GREEN, Color.WHITE)
                            .withFade(Color.YELLOW)
                            .flicker(true)
                            .trail(true)
                            .build());
                    fw.setFireworkMeta(meta);
                    fw.detonate();
                } catch (Throwable ignored) {
                    // no es crítico
                }
            }, i * 10L);
        }
    }

    private void sound(Player player, String path) {
        ConfigurationSection s = plugin.getConfig().getConfigurationSection(path);
        if (s == null) return;
        String key = s.getString("sound", "");
        if (key == null || key.isEmpty()) return;
        try {
            player.playSound(player.getLocation(), key, (float) s.getDouble("volume", 1.0), (float) s.getDouble("pitch", 1.0));
        } catch (Throwable ignored) {
            // sonido inexistente
        }
    }

    private void spawn(Player player, String path, boolean everyone) {
        ConfigurationSection particles = plugin.getConfig().getConfigurationSection(path + ".particles");
        if (particles == null) return;
        for (String key : particles.getKeys(false)) {
            ConfigurationSection s = particles.getConfigurationSection(key);
            if (s == null) continue;
            String type = s.getString("type", "SNOWFLAKE").toUpperCase(Locale.ROOT);
            Particle particle = resolve(type);
            if (particle == null) continue;

            int count = s.getInt("count", 10);
            double spread = s.getDouble("spread", 0.5);
            double speed = s.getDouble("speed", 0.01);
            Location loc = player.getLocation().add(0, s.getDouble("y-offset", 1.0), 0);

            Object data = null;
            if (type.equals("DUST") || type.equals("REDSTONE")) {
                data = new Particle.DustOptions(parseColor(s.getString("color", "#FFFFFF")), (float) s.getDouble("size", 1.0));
            }
            try {
                if (everyone) {
                    player.getWorld().spawnParticle(particle, loc, count, spread, spread, spread, speed, data);
                } else {
                    player.spawnParticle(particle, loc, count, spread, spread, spread, speed, data);
                }
            } catch (Throwable ignored) {
                // partícula no soportada
            }
        }
    }

    private static Color parseColor(String hex) {
        try {
            String h = hex.startsWith("#") ? hex.substring(1) : hex;
            return Color.fromRGB(Integer.parseInt(h, 16));
        } catch (Exception e) {
            return Color.WHITE;
        }
    }

    /** Busca la partícula por nombre, probando alias de distintas versiones del servidor. */
    private static Particle resolve(String name) {
        String n = name.toUpperCase(Locale.ROOT);
        String[][] aliases = {
                {"REDSTONE", "DUST"},
                {"VILLAGER_HAPPY", "HAPPY_VILLAGER"},
                {"FIREWORKS_SPARK", "FIREWORK"}
        };
        try {
            return Particle.valueOf(n);
        } catch (Throwable ignored) {
            // probar alias
        }
        for (String[] pair : aliases) {
            String other = pair[0].equals(n) ? pair[1] : (pair[1].equals(n) ? pair[0] : null);
            if (other == null) continue;
            try {
                return Particle.valueOf(other);
            } catch (Throwable ignored) {
                // siguiente
            }
        }
        return null;
    }
}
