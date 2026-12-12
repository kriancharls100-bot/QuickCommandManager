package com.quickcommandmanager.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.quickcommandmanager.QuickCommandManager;
import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Persistent JSON storage (config/quickcommandmanager.json) using Gson. */
public final class CommandStore {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final CommandStore INSTANCE = new CommandStore();

    private static final class Data {
        int version = 1;
        boolean keepOpen = false;
        List<SavedCommand> commands = new ArrayList<>();
    }

    private final List<SavedCommand> commands = new ArrayList<>();
    private boolean keepOpen;

    private CommandStore() {}

    public static CommandStore get() {
        return INSTANCE;
    }

    private Path path() {
        return FMLPaths.CONFIGDIR.get().resolve("quickcommandmanager.json");
    }

    // ---------- queries ----------

    public synchronized List<SavedCommand> getCommands() {
        return Collections.unmodifiableList(new ArrayList<>(commands));
    }

    public synchronized boolean isKeepOpen() {
        return keepOpen;
    }

    // ---------- mutations (each one saves to disk) ----------

    public synchronized void setKeepOpen(boolean value) {
        this.keepOpen = value;
        save();
    }

    /** @return the new entry, or null if the name or command is empty/invalid. */
    public synchronized SavedCommand add(String name, String command) {
        String n = CommandText.cleanName(name);
        String c = CommandText.normalize(command);
        if (!CommandText.isValidName(n) || !CommandText.isValidCommand(c)) {
            return null;
        }
        SavedCommand entry = new SavedCommand(n, c);
        commands.add(entry);
        save();
        return entry;
    }

    /** Changes only the display name. */
    public synchronized boolean rename(SavedCommand entry, String newName) {
        String n = CommandText.cleanName(newName);
        if (!commands.contains(entry) || !CommandText.isValidName(n)) {
            return false;
        }
        entry.setName(n);
        save();
        return true;
    }

    /** Changes only the actual command. */
    public synchronized boolean updateCommand(SavedCommand entry, String newCommand) {
        String c = CommandText.normalize(newCommand);
        if (!commands.contains(entry) || !CommandText.isValidCommand(c)) {
            return false;
        }
        entry.setCommand(c);
        save();
        return true;
    }

    public synchronized boolean remove(SavedCommand entry) {
        boolean removed = commands.remove(entry);
        if (removed) {
            save();
        }
        return removed;
    }

    // ---------- persistence ----------

    public synchronized void load() {
        commands.clear();
        Path file = path();
        if (!Files.exists(file)) {
            return;
        }
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            Data data = GSON.fromJson(reader, Data.class);
            if (data != null) {
                keepOpen = data.keepOpen;
                if (data.commands != null) {
                    for (SavedCommand c : data.commands) {
                        if (c != null && c.isValid()) {
                            commands.add(c);
                        }
                    }
                }
            }
        } catch (IOException | JsonParseException e) {
            QuickCommandManager.LOGGER.error("Could not read {}, keeping a backup copy", file, e);
            try {
                Files.move(file, file.resolveSibling(file.getFileName() + ".corrupt"),
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException ignored) {
                // nothing more we can do
            }
            commands.clear();
        }
    }

    public synchronized void save() {
        Path file = path();
        Data data = new Data();
        data.keepOpen = keepOpen;
        data.commands = new ArrayList<>(commands);
        try {
            Files.createDirectories(file.getParent());
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            try (Writer writer = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
                GSON.toJson(data, writer);
            }
            try {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            QuickCommandManager.LOGGER.error("Could not save {}", file, e);
        }
    }
}
