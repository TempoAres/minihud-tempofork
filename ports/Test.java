import fi.dy.masa.minihud.Hours;
import java.text.SimpleDateFormat;
import java.util.*;

class Test {
    public static void main(String[] args) {
        Locale.setDefault(Locale.US);
        assert Hours.format(0).equals("Hours: 0.000");
        assert Hours.format(36000).equals("Hours: 0.500");
        assert Hours.format(72000).equals("Hours: 1.000");
        assert Hours.format(72000L * 100000).equals("Hours: 100000.000");
        assert Hours.format(24000).equals("Hours: 0.333");
        var modern = java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss", Locale.ROOT);
        assert modern.format(java.time.LocalDateTime.of(2026,12,21,17,4,9)).equals("21.12.2026 17:04:09");
        var date = new GregorianCalendar(2026, 11, 21, 17, 4, 9);
        assert new SimpleDateFormat("dd.MM.yyyy HH:mm:ss").format(date.getTime()).equals("21.12.2026 17:04:09");
    }
}
