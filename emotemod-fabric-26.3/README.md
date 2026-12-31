# Emote Mod (Fabric, Minecraft 26.3)

## Bauen
Benötigt: JDK 25 und Internet (Gradle lädt Minecraft und Fabric).

- IntelliJ IDEA: Ordner als Gradle-Projekt öffnen, Gradle 9.6.0 und JDK 25 wählen, Task `build` oder `runClient`.
- Terminal (Gradle installiert): `gradle wrapper --gradle-version 9.6.0`, dann `./gradlew build`.

Die Mod liegt danach unter `build/libs/emotemod-1.1.0.jar` (nicht die `-sources`-Datei).
Zusammen mit Fabric API in den `mods`-Ordner legen.

## Bedienung
- `B` halten, auf ein Emote zeigen, loslassen. Oder antippen und klicken / Taste 1-8.
- Mausrad: Seite wechseln. Mitte: Stopp. `C`: automatische Kamera an/aus.
- `config/emotemod.properties`: autoThirdPerson, cancelOnMove, cancelOnCombat (Neustart nötig).

## Multiplayer
Die Mod (plus Fabric API) muss auf dem Server und bei allen Zuschauern installiert sein.
Ohne Server-Mod siehst nur du dein Emote. Ein Paper-Plugin/Relay ist nicht enthalten.

## Eigene Emotes
JSON-Datei in `<Spielordner>/emotes/` legen und das Rad neu öffnen. Fehler stehen im Log.
Importierte Emotes werden beim Abspielen mitgeschickt, andere brauchen die Datei nicht.

    {
      "name": "Salut", "icon": "minecraft:shield", "loop": false, "length": 30,
      "tracks": {
        "rightArm": { "pitch": [[0,0],[8,-135],[22,-135],[30,0]],
                      "yaw":   [[0,0],[8,-35],[22,-35],[30,0]] }
      }
    }

- 20 Ticks = 1 Sekunde, `length` maximal 1200, Datei kompakt maximal 16 000 Zeichen.
- Knochen: head, torso, rightArm, leftArm, rightLeg, leftLeg, root.
- Kanäle: pitch, yaw, roll (Grad), x, y, z (Pixel). root kennt x, y, z, yaw (y nach oben);
  torso kennt pitch, yaw, roll; bei Gliedmaßen zeigt y nach unten.
- Keyframe: `[Tick, Wert]`, optional `"linear"` als dritter Eintrag, sonst weich.
- Arm pitch -90 = nach vorn, -180 = nach oben. Rechter Arm roll positiv = nach außen,
  linker Arm roll negativ = nach außen.

## Testliste
1. `runClient`: alle 5 Emotes, Abbruch durch Laufen/Angriff, Kamera kehrt zurück.
2. Server mit zwei Clients: Sync, später dazukommen (z. B. während Sit).
3. Mit Rüstung und Skin-Außenschicht, danach mit Sodium/Iris.
