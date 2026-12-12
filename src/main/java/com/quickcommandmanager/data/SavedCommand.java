package com.quickcommandmanager.data;

/**
 * A saved command. The display name and the actual command are fully
 * independent: changing one never touches the other.
 */
public final class SavedCommand {
    private String name;
    private String command;

    public SavedCommand() {
        this("", "");
    }

    public SavedCommand(String name, String command) {
        this.name = name;
        this.command = command;
    }

    public String getName() {
        return name == null ? "" : name;
    }

    public String getCommand() {
        return command == null ? "" : command;
    }

    /** Changes ONLY the display name. */
    void setName(String name) {
        this.name = name;
    }

    /** Changes ONLY the actual command. */
    void setCommand(String command) {
        this.command = command;
    }

    public boolean isValid() {
        return CommandText.isValidName(name) && CommandText.isValidCommand(command);
    }
}
