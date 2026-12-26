package dev.streammoney;

import java.util.function.LongSupplier;

/** All animations read time from here, so the screenshot test can freeze it. */
final class Clock {
    static LongSupplier source = System::currentTimeMillis;

    static long now() { return source.getAsLong(); }

    static float seconds() { return (now() % 3_600_000L) / 1000f; }
}
