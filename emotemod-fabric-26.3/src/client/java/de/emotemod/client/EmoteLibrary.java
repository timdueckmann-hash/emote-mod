package de.emotemod.client;

import de.emotemod.Emote;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.LoggerFactory;

public final class EmoteLibrary {
    private static final String[] BUILTIN = { "wave", "clap", "dance", "gg", "sit" };

    /** Eingebaute Emotes + alle *.json aus <Spielordner>/emotes (gleicher Dateiname überschreibt). */
    public static List<Emote> load() {
        Map<String, Emote> result = new LinkedHashMap<>();
        for (String name : BUILTIN) {
            try (InputStream in = EmoteLibrary.class.getResourceAsStream("/assets/emotemod/emotes/" + name + ".json")) {
                result.put(name + ".json", Emote.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8)));
            } catch (Exception e) { warn(name, e); }
        }
        Path dir = FabricLoader.getInstance().getGameDir().resolve("emotes");
        try {
            Files.createDirectories(dir);
            try (var files = Files.list(dir)) {
                for (Path file : files.filter(p -> p.toString().endsWith(".json")).sorted().toList()) {
                    try {
                        if (Files.size(file) > 64_000) throw new IOException("Datei zu groß");
                        result.put(file.getFileName().toString(), Emote.parse(Files.readString(file)));
                    } catch (Exception e) { warn(file.toString(), e); }
                }
            }
        } catch (IOException e) { warn(dir.toString(), e); }
        return new ArrayList<>(result.values());
    }

    private static void warn(String what, Exception e) {
        LoggerFactory.getLogger("emotemod").warn("Emote {} nicht geladen: {}", what, e.getMessage());
    }
}
