package com.hazebyte.crate.cratereloaded.compat;

import java.util.regex.Pattern;

/**
 * MiniMessage formatting ({@code <gradient:red:gold>Prize</gradient>}, {@code <#ff8800>}, {@code <bold>}) in crate
 * text (#547), turned into legacy colour codes so it works wherever CrateReloaded shows text. Only on servers that
 * ship MiniMessage (Paper 1.18.2 and newer); elsewhere the text is left as written.
 */
public final class MiniMessageText {

    private static final Pattern TAG = Pattern.compile("<[a-zA-Z#/!][^<>]*>");
    private static final boolean AVAILABLE = available();

    private MiniMessageText() {}

    private static boolean available() {
        try {
            Class.forName("net.kyori.adventure.text.minimessage.MiniMessage");
            Class.forName("net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer");
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }

    /** @return whether this server can read MiniMessage */
    public static boolean isAvailable() {
        return AVAILABLE;
    }

    /** Converts MiniMessage tags in {@code text} to legacy codes; text without tags is returned unchanged. */
    public static String apply(String text) {
        if (!AVAILABLE
                || text == null
                || text.indexOf('<') < 0
                || !TAG.matcher(text).find()) {
            return text;
        }
        try {
            return Adventure.toLegacy(text);
        } catch (RuntimeException | LinkageError e) {
            return text; // not valid MiniMessage: show it as written
        }
    }

    /** Only loaded when MiniMessage is on the server. */
    private static final class Adventure {
        private static final net.kyori.adventure.text.minimessage.MiniMessage MINI =
                net.kyori.adventure.text.minimessage.MiniMessage.miniMessage();
        private static final net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer LEGACY =
                net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer.builder()
                        .character('§')
                        .hexColors()
                        .useUnusualXRepeatedCharacterHexFormat()
                        .build();

        static String toLegacy(String text) {
            // MiniMessage keeps & codes as text; they are translated after this, as before.
            return LEGACY.serialize(MINI.deserialize(text));
        }
    }
}
