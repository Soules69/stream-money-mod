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
    long confirmAt = 50_000_000L;
    long minAlert = 0;
    float volume = 1f;
    boolean alertsAtBottom = false;
    /** Group 1 = player name, group 2 = amount. Edit if the server message differs. */
    String payPattern = "^(\\.?\\w{2,16}) paid you \\$?([\\d.,]+[KMBkmb]?)\\.?$";

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("streammoney.properties");
    }

    static Config load() {
        Config c = new Config();
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(file())) {
            p.load(r);
            c.confirmAt = Long.parseLong(p.getProperty("confirmAt", "" + c.confirmAt));
            c.minAlert = Long.parseLong(p.getProperty("minAlert", "" + c.minAlert));
            c.volume = Float.parseFloat(p.getProperty("volume", "" + c.volume));
            c.alertsAtBottom = Boolean.parseBoolean(p.getProperty("alertsAtBottom", "false"));
            c.payPattern = p.getProperty("payPattern", c.payPattern);
        } catch (IOException | NumberFormatException e) {
            c.save();
        }
        return c;
    }

    void save() {
        Properties p = new Properties();
        p.setProperty("confirmAt", "" + confirmAt);
        p.setProperty("minAlert", "" + minAlert);
        p.setProperty("volume", "" + volume);
        p.setProperty("alertsAtBottom", "" + alertsAtBottom);
        p.setProperty("payPattern", payPattern);
        try (Writer w = Files.newBufferedWriter(file())) {
            p.store(w, "Stream Money settings");
        } catch (IOException e) {
            System.err.println("[streammoney] could not save settings: " + e);
        }
    }
}
