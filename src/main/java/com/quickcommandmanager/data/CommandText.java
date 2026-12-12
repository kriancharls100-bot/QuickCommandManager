package com.quickcommandmanager.data;

/** Pure string helpers: validation and normalisation. No Minecraft classes. */
public final class CommandText {
    public static final int MAX_NAME_LENGTH = 48;
    public static final int MAX_COMMAND_LENGTH = 256;

    private CommandText() {}

    private static String stripControl(String raw) {
        return raw == null ? "" : raw.replaceAll("\\p{Cntrl}", " ");
    }

    public static String cleanName(String raw) {
        String s = stripControl(raw).trim();
        return s.length() > MAX_NAME_LENGTH ? s.substring(0, MAX_NAME_LENGTH).trim() : s;
    }

    /** The text sent to the server: no leading slash, trimmed. */
    public static String toServerCommand(String raw) {
        String s = stripControl(raw).trim();
        if (s.startsWith("/")) {
            s = s.substring(1);
        }
        return s.trim();
    }

    /** The form stored on disk: always with a leading slash, or "" if empty. */
    public static String normalize(String raw) {
        String s = toServerCommand(raw);
        return s.isEmpty() ? "" : "/" + s;
    }

    public static boolean isValidName(String raw) {
        return !cleanName(raw).isEmpty();
    }

    public static boolean isValidCommand(String raw) {
        String s = toServerCommand(raw);
        return !s.isEmpty() && s.length() <= MAX_COMMAND_LENGTH;
    }
}
