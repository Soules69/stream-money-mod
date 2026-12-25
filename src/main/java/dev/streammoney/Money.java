package dev.streammoney;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.OptionalLong;

/** Parses amounts like 500, 1.5k, 50m, $2B. */
public final class Money {
    public static OptionalLong parse(String s) {
        String t = s.trim().toLowerCase(Locale.ROOT).replace("$", "").replace(",", "");
        if (!t.matches("\\d+(\\.\\d+)?[kmb]?")) return OptionalLong.empty();
        long mult = 1;
        char last = t.charAt(t.length() - 1);
        if (Character.isLetter(last)) {
            mult = last == 'k' ? 1_000L : last == 'm' ? 1_000_000L : 1_000_000_000L;
            t = t.substring(0, t.length() - 1);
        }
        try {
            return OptionalLong.of(new BigDecimal(t).multiply(BigDecimal.valueOf(mult)).longValue());
        } catch (ArithmeticException e) {
            return OptionalLong.empty();
        }
    }

    /** True if a typed command (without the slash) needs the confirm popup. */
    public static boolean needsConfirm(String command, long threshold) {
        String[] p = command.trim().split("\\s+");
        return p.length == 3 && p[0].equalsIgnoreCase("pay")
                && parse(p[2]).orElse(0) >= threshold;
    }
}
