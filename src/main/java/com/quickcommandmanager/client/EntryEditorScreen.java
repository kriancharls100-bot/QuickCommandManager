package com.quickcommandmanager.client;

import com.quickcommandmanager.data.CommandStore;
import com.quickcommandmanager.data.CommandText;
import com.quickcommandmanager.data.SavedCommand;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import static com.quickcommandmanager.client.Texts.tr;

/**
 * Add / Edit command / Rename dialog.
 * EDIT_COMMAND changes only the command; RENAME changes only the display name.
 */
public class EntryEditorScreen extends Screen {
    public enum Mode { ADD, EDIT_COMMAND, RENAME }

    private final Screen parent;
    private final Mode mode;
    private final SavedCommand target;   // null in ADD mode
    private final Runnable onSaved;      // may be null

    private String nameValue;
    private String commandValue;
    private boolean touched;
    private Component error;

    private EditBox nameBox;
    private EditBox commandBox;
    private Button saveButton;
    private int panelX, panelY, panelW;

    public EntryEditorScreen(Screen parent, Mode mode, SavedCommand target, String presetCommand, Runnable onSaved) {
        super(switch (mode) {
            case ADD -> tr("gui.editor.title.add");
            case EDIT_COMMAND -> tr("gui.editor.title.edit");
            case RENAME -> tr("gui.editor.title.rename");
        });
        this.parent = parent;
        this.mode = mode;
        this.target = target;
        this.onSaved = onSaved;
        this.nameValue = mode == Mode.RENAME && target != null ? target.getName() : "";
        this.commandValue = mode == Mode.EDIT_COMMAND && target != null ? target.getCommand()
                : (presetCommand == null ? "" : presetCommand);
    }

    @Override
    protected void init() {
        panelW = Math.min(260, this.width - 24);
        panelX = (this.width - panelW) / 2;
        panelY = Math.max(24, this.height / 2 - 70);

        nameBox = null;
        commandBox = null;

        if (mode != Mode.EDIT_COMMAND) {
            nameBox = new EditBox(this.font, panelX, panelY + 34, panelW, 20, tr("gui.editor.name"));
            nameBox.setMaxLength(CommandText.MAX_NAME_LENGTH);
            nameBox.setHint(tr("gui.editor.name_hint"));
            nameBox.setValue(nameValue);
            nameBox.setResponder(s -> { nameValue = s; touched = true; validate(); });
            addRenderableWidget(nameBox);
        }
        if (mode != Mode.RENAME) {
            commandBox = new EditBox(this.font, panelX, panelY + 76, panelW, 20, tr("gui.editor.command"));
            commandBox.setMaxLength(CommandText.MAX_COMMAND_LENGTH);
            commandBox.setHint(tr("gui.editor.command_hint"));
            commandBox.setValue(commandValue);
            commandBox.setResponder(s -> { commandValue = s; touched = true; validate(); });
            addRenderableWidget(commandBox);
        }

        int btnW = (panelW - 4) / 2;
        saveButton = Button.builder(tr("gui.editor.save"), b -> save())
                .bounds(panelX, panelY + 116, btnW, 20).build();
        addRenderableWidget(saveButton);
        addRenderableWidget(Button.builder(tr("gui.editor.cancel"), b -> onClose())
                .bounds(panelX + btnW + 4, panelY + 116, panelW - btnW - 4, 20).build());

        setInitialFocus(nameBox != null ? nameBox : commandBox);
        validate();
    }

    private void validate() {
        Component err = null;
        if (nameBox != null && !CommandText.isValidName(nameBox.getValue())) {
            err = tr("gui.editor.error.name");
        } else if (commandBox != null && !CommandText.isValidCommand(commandBox.getValue())) {
            err = tr("gui.editor.error.command");
        }
        this.error = err;
        if (saveButton != null) {
            saveButton.active = err == null;
        }
    }

    private void save() {
        if (error != null) {
            return;
        }
        CommandStore store = CommandStore.get();
        boolean ok = switch (mode) {
            case ADD -> store.add(nameBox.getValue(), commandBox.getValue()) != null;
            case EDIT_COMMAND -> store.updateCommand(target, commandBox.getValue());
            case RENAME -> store.rename(target, nameBox.getValue());
        };
        if (ok) {
            if (onSaved != null) {
                onSaved.run();
            }
            this.minecraft.setScreen(parent);
        }
    }

    @Override
    public void onClose() {
        this.minecraft.setScreen(parent);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            save();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        g.fill(panelX - 10, panelY - 14, panelX + panelW + 10, panelY + 146, 0xC0101010);
        g.renderOutline(panelX - 10, panelY - 14, panelW + 20, 160, 0xFF555555);
        g.drawCenteredString(this.font, this.title, this.width / 2, panelY - 4, 0xFFFFFFFF);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);

        g.drawString(this.font, tr("gui.editor.name"), panelX, panelY + 22, 0xFFA0A0A0);
        g.drawString(this.font, tr("gui.editor.command"), panelX, panelY + 64, 0xFFA0A0A0);

        // Read-only values for the field that is not being changed
        if (mode == Mode.EDIT_COMMAND && target != null) {
            g.drawString(this.font, this.font.plainSubstrByWidth(target.getName(), panelW),
                    panelX, panelY + 40, 0xFFFFFFFF);
        }
        if (mode == Mode.RENAME && target != null) {
            g.drawString(this.font, this.font.plainSubstrByWidth(target.getCommand(), panelW),
                    panelX, panelY + 82, 0xFFFFFFFF);
        }

        if (touched && error != null) {
            g.drawString(this.font, error, panelX, panelY + 102, 0xFFFF5555);
        } else if (mode == Mode.EDIT_COMMAND) {
            g.drawString(this.font, tr("gui.editor.note.edit"), panelX, panelY + 102, 0xFF808080);
        } else if (mode == Mode.RENAME) {
            g.drawString(this.font, tr("gui.editor.note.rename"), panelX, panelY + 102, 0xFF808080);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
