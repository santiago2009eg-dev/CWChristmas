package net.craftwarmc.cwchristmas.model;

public enum DayState {
    /** El jugador ya reclamó este día. */
    CLAIMED,
    /** Es el día de hoy y puede reclamarse. */
    AVAILABLE,
    /** Día futuro (o el evento aún no empieza). */
    LOCKED,
    /** Día pasado sin reclamar (o el evento ya terminó): no se puede recuperar. */
    EXPIRED
}
