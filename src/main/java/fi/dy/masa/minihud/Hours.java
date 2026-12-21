package fi.dy.masa.minihud;

// Game time advances at a nominal 20 ticks/s, independently of daylight changes.
public final class Hours {
    private Hours() {}
    public static String format(long ticks) {
        return String.format("Hours: %.3f", ticks / 72000.0);
    }
}
