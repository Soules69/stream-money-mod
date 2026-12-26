package dev.streammoney;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;

/** Saved in config/streammoney.properties */
final class Config {
    /** Group 1 = player name, group 2 = amount. */
    static final String DEFAULT_PATTERN = "^(\\.?\\w{2,16}) (?:has )?paid you \\$?([\\d.,]+[KMBTkmbt]?)[.!]?$";
    private static final String OLD_PATTERN = "^(\\.?\\w{2,16}) paid you \\$?([\\d.,]+[KMBkmb]?)\\.?$";

    long confirmAt = 50_000_000L;
    long minAlert = 0;
    int volume = 100;
    int alertSeconds = 5;
    boolean alertsAtBottom = false;
    /** 0 left, 1 middle, 2 right */
    int cardSide = 1;
    /** percent */
    int cardSize = 90;
    boolean showSupporters = false;
    String payPattern = DEFAULT_PATTERN;

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("streammoney.properties");
    }

    static Config load() {
        Config c = new Config();
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(file())) {
            p.load(r);
            c.confirmAt = number(p, "confirmAt", c.confirmAt);
            c.minAlert = number(p, "minAlert", c.minAlert);
            // version 1.0 saved volume as 0..1
            String volume = p.getProperty("volume", "100");
            c.volume = volume.contains(".") ? Math.round(Float.parseFloat(volume) * 100) : Integer.parseInt(volume);
            c.alertSeconds = (int) number(p, "alertSeconds", c.alertSeconds);
            c.alertsAtBottom = Boolean.parseBoolean(p.getProperty("alertsAtBottom", "false"));
            c.cardSide = (int) number(p, "cardSide", c.cardSide);
            c.cardSize = (int) number(p, "cardSize", c.cardSize);
            c.showSupporters = Boolean.parseBoolean(p.getProperty("showSupporters", "false"));
            c.payPattern = p.getProperty("payPattern", c.payPattern);
            if (c.payPattern.equals(OLD_PATTERN)) c.payPattern = DEFAULT_PATTERN;
        } catch (IOException | NumberFormatException e) {
            c.save();
        }
        return c;
    }

    private static long number(Properties p, String key, long fallback) {
        return Long.parseLong(p.getProperty(key, "" + fallback));
    }

    void save() {
        Properties p = new Properties();
        p.setProperty("confirmAt", "" + confirmAt);
        p.setProperty("minAlert", "" + minAlert);
        p.setProperty("volume", "" + volume);
        p.setProperty("alertSeconds", "" + alertSeconds);
        p.setProperty("alertsAtBottom", "" + alertsAtBottom);
        p.setProperty("cardSide", "" + cardSide);
        p.setProperty("cardSize", "" + cardSize);
        p.setProperty("showSupporters", "" + showSupporters);
        p.setProperty("payPattern", payPattern);
        try (Writer w = Files.newBufferedWriter(file())) {
            p.store(w, "Stream Money settings");
        } catch (IOException e) {
            System.err.println("[streammoney] could not save settings: " + e);
        }
    }
}
