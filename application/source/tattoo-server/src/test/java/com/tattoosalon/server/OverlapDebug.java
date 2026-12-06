
package com.tattoosalon.server;

import java.time.LocalTime;

/** Small reproducible debugger exercise for adjacent appointments. */
public final class OverlapDebug {
    private OverlapDebug() {}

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
        boolean brokenResult = broken(a, b, c, d);

        boolean fixedResult = fixed(a, b, c, d);
        System.out.println("Broken adjacency: " + brokenResult);
        System.out.println("Fixed adjacency: " + fixedResult);
        if (fixedResult || !fixed(a, b, LocalTime.of(10, 30), d)) {
            throw new AssertionError("Interval regression failed");
        }
    }
}
