package net.craftwarmc.cwchristmas.model;

import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

/** Recompensa de un día (o una opción de una recompensa sorpresa). */
public final class Reward {

    private final int day;
    private final String name;
    private final List<String> description;
    private final boolean hidden;
    private final boolean rank;
    private final int weight;
    private final List<String> commands;
    private final List<ItemSpec> items;
    private final List<String> messages;
    private final List<Reward> options;

    private Reward(int day, String name, List<String> description, boolean hidden, boolean rank, int weight,
                   List<String> commands, List<ItemSpec> items, List<String> messages, List<Reward> options) {
        this.day = day;
        this.name = name;
        this.description = description;
        this.hidden = hidden;
        this.rank = rank;
        this.weight = weight;
        this.commands = commands;
        this.items = items;
        this.messages = messages;
        this.options = options;
    }

    public static Reward parse(int day, ConfigurationSection s, Logger log) {
        List<Reward> options = new ArrayList<>();
        ConfigurationSection optionsSection = s.getConfigurationSection("options");
        if (optionsSection != null) {
            for (String key : optionsSection.getKeys(false)) {
                ConfigurationSection o = optionsSection.getConfigurationSection(key);
                if (o != null) options.add(parse(day, o, log));
            }
        }
        List<ItemSpec> items = new ArrayList<>();
        for (Map<?, ?> map : s.getMapList("items")) {
            ItemSpec spec = ItemSpec.fromMap(map, log);
            if (spec != null) items.add(spec);
        }
        return new Reward(
                day,
                s.getString("name", "&fRecompensa"),
                s.getStringList("description"),
                s.getBoolean("hidden", false),
                s.getBoolean("rank", false),
                s.getInt("weight", 1),
                s.getStringList("commands"),
                items,
                s.getStringList("messages"),
                options);
    }

    public int getDay() { return day; }
    public String getName() { return name; }
    public List<String> getDescription() { return Collections.unmodifiableList(description); }
    public boolean isHidden() { return hidden; }
    public boolean isRank() { return rank; }
    public boolean isRandom() { return !options.isEmpty(); }
    public int getWeight() { return weight; }
    public List<String> getCommands() { return Collections.unmodifiableList(commands); }
    public List<ItemSpec> getItems() { return Collections.unmodifiableList(items); }
    public List<String> getMessages() { return Collections.unmodifiableList(messages); }
    public List<Reward> getOptions() { return Collections.unmodifiableList(options); }
}
