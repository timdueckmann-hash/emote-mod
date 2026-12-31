package de.emotemod.client;

import java.io.*;
import java.nio.file.*;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;

public final class Config {
    public static boolean autoThirdPerson = true, cancelOnMove = true, cancelOnCombat = true;
    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("emotemod.properties"); }

    public static void load() {
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(file())) { p.load(r); } catch (IOException ignored) {}
        autoThirdPerson = Boolean.parseBoolean(p.getProperty("autoThirdPerson", "true"));
        cancelOnMove = Boolean.parseBoolean(p.getProperty("cancelOnMove", "true"));
        cancelOnCombat = Boolean.parseBoolean(p.getProperty("cancelOnCombat", "true"));
        save();
    }

    public static void save() {
        Properties p = new Properties();
        p.setProperty("autoThirdPerson", String.valueOf(autoThirdPerson));
        p.setProperty("cancelOnMove", String.valueOf(cancelOnMove));
        p.setProperty("cancelOnCombat", String.valueOf(cancelOnCombat));
        try (Writer w = Files.newBufferedWriter(file())) { p.store(w, "Emote Mod"); } catch (IOException ignored) {}
    }
}
