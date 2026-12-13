package net.craftwarmc.cwchristmas.manager;

import net.craftwarmc.cwchristmas.CWChristmasPlugin;
import net.craftwarmc.cwchristmas.model.DayState;
import org.bukkit.configuration.file.FileConfiguration;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Calendario del evento: fechas, zona horaria y estado de cada día. */
public final class EventManager {

    private static final LocalDate DEFAULT_START = LocalDate.of(2026, 12, 13);
    private static final LocalDate DEFAULT_END = LocalDate.of(2026, 12, 25);

    private final CWChristmasPlugin plugin;
    private ZoneId zone = ZoneId.of("America/Mexico_City");
    private LocalDate start = DEFAULT_START;
    private LocalDate end = DEFAULT_END;
    /** Día del mes -> fecha completa (en orden). */
    private final Map<Integer, LocalDate> days = new LinkedHashMap<>();

    public EventManager(CWChristmasPlugin plugin) {
        this.plugin = plugin;
    }

    public void reload() {
        FileConfiguration c = plugin.getConfig();
        String zoneName = c.getString("event.timezone", "America/Mexico_City");
        try {
            zone = ZoneId.of(zoneName);
        } catch (DateTimeException e) {
            plugin.getLogger().warning("Zona horaria inválida '" + zoneName + "', usando America/Mexico_City.");
            zone = ZoneId.of("America/Mexico_City");
        }
        start = parseDate(c.getString("event.start-date"), DEFAULT_START, "start-date");
        end = parseDate(c.getString("event.end-date"), DEFAULT_END, "end-date");
        if (end.isBefore(start)) {
            plugin.getLogger().warning("end-date es anterior a start-date, usando fechas por defecto.");
            start = DEFAULT_START;
            end = DEFAULT_END;
        }
        days.clear();
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            if (days.putIfAbsent(d.getDayOfMonth(), d) != null) {
                plugin.getLogger().warning("El evento dura más de un mes: el día " + d.getDayOfMonth() + " se repite. Acorta el evento.");
            }
        }
    }

    private LocalDate parseDate(String text, LocalDate fallback, String key) {
        if (text == null) return fallback;
        try {
            return LocalDate.parse(text.trim());
        } catch (DateTimeException e) {
            plugin.getLogger().warning("Fecha inválida en event." + key + ": '" + text + "' (usa AAAA-MM-DD).");
            return fallback;
        }
    }

    /** "Hoy" según la zona horaria del evento (o el día forzado con /cwchristmas setday). */
    public LocalDate today() {
        Integer override = plugin.data().getOverrideDay();
        if (override != null && days.containsKey(override)) return days.get(override);
        return LocalDate.now(zone);
    }

    public List<Integer> dayIds() {
        return new ArrayList<>(days.keySet());
    }

    public int getFinalDay() {
        int last = -1;
        for (int d : days.keySet()) last = d;
        return last;
    }

    public LocalDate dateOf(int day) {
        return days.get(day);
    }

    /** Día del mes que corresponde a hoy, o null si hoy no es un día del evento. */
    public Integer todayDayId() {
        LocalDate t = today();
        for (Map.Entry<Integer, LocalDate> e : days.entrySet()) {
            if (e.getValue().equals(t)) return e.getKey();
        }
        return null;
    }

    public LocalDate getStart() { return start; }
    public LocalDate getEnd() { return end; }
    public ZoneId getZone() { return zone; }

    public DayState stateOf(UUID id, int day) {
        LocalDate date = days.get(day);
        if (date == null) return DayState.LOCKED;
        if (plugin.data().isClaimed(id, day)) return DayState.CLAIMED;
        LocalDate today = today();
        if (today.isAfter(end)) return DayState.EXPIRED;
        if (today.isBefore(start)) return DayState.LOCKED;
        int cmp = date.compareTo(today);
        if (cmp == 0) return DayState.AVAILABLE;
        return cmp > 0 ? DayState.LOCKED : DayState.EXPIRED;
    }
}
