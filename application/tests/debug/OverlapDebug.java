import java.time.LocalTime;

/** Isolated defective module for the debugging assignment. */
public class OverlapDebug {
    static boolean overlap;
    static boolean broken(LocalTime a, LocalTime b, LocalTime c, LocalTime d) {
        return !b.isBefore(c) && !d.isBefore(a);
    }
    static boolean fixed(LocalTime a, LocalTime b, LocalTime c, LocalTime d) {
        return a.isBefore(d) && c.isBefore(b);
    }
    public static void main(String[] args) {
        LocalTime a = LocalTime.of(10, 0);
        LocalTime b = LocalTime.of(11, 0);
        LocalTime c = LocalTime.of(11, 0);
        LocalTime d = LocalTime.of(12, 0);
        overlap = broken(a, b, c, d);
        System.out.println("Broken adjacency: " + overlap);
        System.out.println("Fixed adjacency: " + fixed(a, b, c, d));
        if (fixed(a,b,c,d)) throw new AssertionError("Adjacent slots overlap");
        if (!fixed(a,b,LocalTime.of(10,30),d)) throw new AssertionError("Overlap missed");
    }
}
