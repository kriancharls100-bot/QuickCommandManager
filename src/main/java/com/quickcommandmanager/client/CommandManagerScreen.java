package com.quickcommandmanager.client;

import com.quickcommandmanager.data.CommandStore;
import com.quickcommandmanager.data.CommandText;
import com.quickcommandmanager.data.SavedCommand;
import com.quickcommandmanager.execution.CommandExecutor;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static com.quickcommandmanager.client.Texts.tr;

/** Main GUI: search, scrollable command list, typed-command bar. */
public class CommandManagerScreen extends Screen {
    private static final int ROW_H = 28;
    private static final int BTN_H = 20;
    private static final int GAP = 2;
    private static final int SCROLLBAR_W = 6;
    private static final int SCROLL_STEP = 14;
    private static final int[] BTN_W = {28, 30, 46, 44}; // Run, Edit, Rename, Delete
    private static final int BTN_AREA_W = 28 + 30 + 46 + 44 + 3 * GAP;

    private final CommandStore store = CommandStore.get();
    private final List<Row> rows = new ArrayList<>();
    private final long openedAt = Util.getMillis();

    private EditBox searchBox;
    private EditBox commandBox;
    private Button keepOpenButton;

    // Survive resize / returning from sub-screens.
    private String searchText = "";
    private String commandText = "";
    private double scroll;
    private boolean draggingScrollbar;

    private int listLeft, listRight, listTop, listBottom;

    public CommandManagerScreen() {
        super(tr("gui.title"));
    }

    // ------------------------------------------------------------ layout

    @Override
    protected void init() {
        int listW = Math.min(this.width - 16, 440);
        listLeft = (this.width - listW) / 2;
        listRight = listLeft + listW;
        listTop = 50;
        listBottom = Math.max(listTop + ROW_H, this.height - 60);

        // Search + Add
        int addW = 100;
        searchBox = new EditBox(this.font, listLeft, 24, listW - addW - 4, 20, tr("gui.search"));
        searchBox.setMaxLength(64);
        searchBox.setHint(tr("gui.search.hint"));
        searchBox.setValue(searchText);
        searchBox.setResponder(text -> {
            searchText = text;
            scroll = 0;
            rebuildRows();
        });
        addRenderableWidget(searchBox);
        addRenderableWidget(Button.builder(tr("gui.add"), b -> openEditor(EntryEditorScreen.Mode.ADD, null, "", null))
                .bounds(listRight - addW, 24, addW, 20).build());

        // Typed command bar
        int runW = 50;
        int saveW = 50;
        int cmdY = this.height - 52;
        int cmdW = listW - runW - saveW - 8;
        commandBox = new EditBox(this.font, listLeft, cmdY, cmdW, 20, tr("gui.command"));
        commandBox.setMaxLength(CommandText.MAX_COMMAND_LENGTH);
        commandBox.setHint(tr("gui.command.hint"));
        commandBox.setValue(commandText);
        commandBox.setResponder(text -> commandText = text);
        addRenderableWidget(commandBox);
        addRenderableWidget(Button.builder(tr("gui.run"), b -> runCommand(commandBox.getValue()))
                .bounds(listLeft + cmdW + 4, cmdY, runW, 20)
                .tooltip(Tooltip.create(tr("gui.typed_run.tooltip"))).build());
        addRenderableWidget(Button.builder(tr("gui.save"), b -> saveTyped())
                .bounds(listRight - saveW, cmdY, saveW, 20)
                .tooltip(Tooltip.create(tr("gui.typed_save.tooltip"))).build());

        // Bottom row
        int half = (listW - 4) / 2;
        int bottomY = this.height - 26;
        keepOpenButton = Button.builder(keepOpenLabel(), b -> {
            store.setKeepOpen(!store.isKeepOpen());
            b.setMessage(keepOpenLabel());
        }).bounds(listLeft, bottomY, half, 20)
                .tooltip(Tooltip.create(tr("gui.keep_open.tooltip"))).build();
        addRenderableWidget(keepOpenButton);
        addRenderableWidget(Button.builder(tr("gui.done"), b -> onClose())
                .bounds(listLeft + half + 4, bottomY, listW - half - 4, 20).build());

        rebuildRows();
    }

    private Component keepOpenLabel() {
        return tr("gui.keep_open", store.isKeepOpen() ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF);
    }

    private void rebuildRows() {
        rows.clear();
        String q = searchText.trim().toLowerCase(Locale.ROOT);
        for (SavedCommand c : store.getCommands()) {
            if (q.isEmpty()
                    || c.getName().toLowerCase(Locale.ROOT).contains(q)
                    || c.getCommand().toLowerCase(Locale.ROOT).contains(q)) {
                rows.add(new Row(c));
            }
        }
        clampScroll();
    }

    // ------------------------------------------------------------ actions

    /** Runs a command and closes the GUI unless "keep open" applies (Shift inverts it). */
    private void runCommand(String command) {
        if (CommandExecutor.execute(command)) {
            boolean keepOpen = store.isKeepOpen() != Screen.hasShiftDown();
            if (!keepOpen) {
                onClose();
            }
        }
    }

    private void saveTyped() {
        openEditor(EntryEditorScreen.Mode.ADD, null, commandBox.getValue(), () -> commandText = "");
    }

    private void openEditor(EntryEditorScreen.Mode mode, SavedCommand target, String presetCommand, Runnable onSaved) {
        this.minecraft.setScreen(new EntryEditorScreen(this, mode, target, presetCommand, onSaved));
    }

    private void confirmDelete(SavedCommand entry) {
        this.minecraft.setScreen(new ConfirmScreen(yes -> {
            if (yes) {
                store.remove(entry);
            }
            this.minecraft.setScreen(this);
        }, tr("gui.delete.title"), tr("gui.delete.message", entry.getName())));
    }

    // ------------------------------------------------------------ scrolling

    private int contentHeight() {
        return rows.size() * ROW_H;
    }

    private int viewHeight() {
        return listBottom - listTop;
    }

    private double maxScroll() {
        return Math.max(0, contentHeight() - viewHeight());
    }

    private void clampScroll() {
        scroll = Math.max(0, Math.min(scroll, maxScroll()));
    }

    private boolean inViewport(double x, double y) {
        return x >= listLeft && x < listRight && y >= listTop && y < listBottom;
    }

    private int thumbHeight() {
        return Math.max(16, (int) ((long) viewHeight() * viewHeight() / Math.max(1, contentHeight())));
    }

    private void scrollFromMouse(double mouseY) {
        double track = viewHeight() - thumbHeight();
        if (track <= 0) {
            return;
        }
        double ratio = (mouseY - listTop - thumbHeight() / 2.0) / track;
        scroll = ratio * maxScroll();
        clampScroll();
    }

    // ------------------------------------------------------------ rendering

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        g.fill(listLeft - 3, listTop - 3, listRight + 3, listBottom + 3, 0xB0000000);
        g.renderOutline(listLeft - 3, listTop - 3, listRight - listLeft + 6, listBottom - listTop + 6, 0xFF555555);
        g.drawCenteredString(this.font, this.title, this.width / 2, 8, 0xFFFFFFFF);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);

        boolean inside = inViewport(mouseX, mouseY);
        int hx = inside ? mouseX : -10000;
        int hy = inside ? mouseY : -10000;

        g.enableScissor(listLeft, listTop, listRight, listBottom);
        int y = listTop - (int) Math.round(scroll);
        for (Row row : rows) {
            if (y + ROW_H > listTop && y < listBottom) {
                row.render(g, y, hx, hy, partialTick);
            }
            y += ROW_H;
        }
        g.disableScissor();

        if (rows.isEmpty()) {
            Component msg = store.getCommands().isEmpty() ? tr("gui.empty") : tr("gui.no_results");
            int ly = listTop + 20;
            for (FormattedCharSequence line : this.font.split(msg, listRight - listLeft - 24)) {
                g.drawString(this.font, line, this.width / 2 - this.font.width(line) / 2, ly, 0xFFAAAAAA);
                ly += 11;
            }
        }

        if (maxScroll() > 0) {
            g.fill(listRight - SCROLLBAR_W, listTop, listRight, listBottom, 0x80000000);
            int thumbH = thumbHeight();
            int thumbY = listTop + (int) ((viewHeight() - thumbH) * (scroll / maxScroll()));
            g.fill(listRight - SCROLLBAR_W + 1, thumbY, listRight - 1, thumbY + thumbH,
                    draggingScrollbar ? 0xFFFFFFFF : 0xFFAAAAAA);
        }

        // Full command as a tooltip while hovering a name area
        if (inside) {
            int ry = listTop - (int) Math.round(scroll);
            for (Row row : rows) {
                if (mouseY >= ry && mouseY < ry + ROW_H) {
                    if (mouseX < nameAreaEnd()) {
                        g.renderTooltip(this.font,
                                this.font.split(Component.literal(row.entry.getCommand()), 240), mouseX, mouseY);
                    }
                    break;
                }
                ry += ROW_H;
            }
        }
    }

    private int nameAreaEnd() {
        return listRight - SCROLLBAR_W - 4 - BTN_AREA_W - 4;
    }

    // ------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0 && inViewport(mx, my)) {
            setFocused(null);
            if (maxScroll() > 0 && mx >= listRight - SCROLLBAR_W) {
                draggingScrollbar = true;
                scrollFromMouse(my);
                return true;
            }
            int y = listTop - (int) Math.round(scroll);
            for (Row row : rows) {
                if (my >= y && my < y + ROW_H) {
                    return row.click(y, mx, my, button);
                }
                y += ROW_H;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (draggingScrollbar) {
            scrollFromMouse(my);
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        draggingScrollbar = false;
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        if (inViewport(mx, my)) {
            scroll -= scrollY * SCROLL_STEP;
            clampScroll();
            return true;
        }
        return super.mouseScrolled(mx, my, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (commandBox.isFocused() && (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER)) {
            runCommand(commandBox.getValue());
            return true;
        }
        // Pressing N again closes the GUI (unless typing; short delay ignores key-repeat from opening).
        if (!searchBox.isFocused() && !commandBox.isFocused()
                && Util.getMillis() - openedAt > 400
                && ClientEvents.OPEN_KEY.matches(keyCode, scanCode)) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ------------------------------------------------------------ row

    private final class Row {
        final SavedCommand entry;
        final Button[] buttons = new Button[4];

        Row(SavedCommand entry) {
            this.entry = entry;
            buttons[0] = make("gui.run", BTN_W[0], "gui.run.tooltip",
                    () -> runCommand(entry.getCommand()));
            buttons[1] = make("gui.edit", BTN_W[1], "gui.edit.tooltip",
                    () -> openEditor(EntryEditorScreen.Mode.EDIT_COMMAND, entry, "", null));
            buttons[2] = make("gui.rename", BTN_W[2], "gui.rename.tooltip",
                    () -> openEditor(EntryEditorScreen.Mode.RENAME, entry, "", null));
            buttons[3] = make("gui.delete", BTN_W[3], "gui.delete.tooltip",
                    () -> confirmDelete(entry));
        }

        private Button make(String labelKey, int w, String tipKey, Runnable action) {
            return Button.builder(tr(labelKey), b -> action.run())
                    .size(w, BTN_H)
                    .tooltip(Tooltip.create(tr(tipKey)))
                    .build();
        }

        void layout(int y) {
            int x = listRight - SCROLLBAR_W - 4 - BTN_AREA_W;
            for (Button b : buttons) {
                b.setPosition(x, y + 4);
                x += b.getWidth() + GAP;
            }
        }

        void render(GuiGraphics g, int y, int mx, int my, float pt) {
            layout(y);
            int nameEnd = nameAreaEnd();
            boolean hover = mx >= listLeft && mx < nameEnd && my >= y && my < y + ROW_H;
            g.fill(listLeft, y, listRight - SCROLLBAR_W - 1, y + ROW_H - 2, hover ? 0x66FFFFFF : 0x40000000);
            int textW = nameEnd - listLeft - 10;
            g.drawString(CommandManagerScreen.this.font,
                    CommandManagerScreen.this.font.plainSubstrByWidth(entry.getName(), textW),
                    listLeft + 6, y + 4, 0xFFFFFFFF);
            g.drawString(CommandManagerScreen.this.font,
                    CommandManagerScreen.this.font.plainSubstrByWidth(entry.getCommand(), textW),
                    listLeft + 6, y + 15, 0xFFAAAAAA);
            for (Button b : buttons) {
                b.render(g, mx, my, pt);
            }
        }

        boolean click(int y, double mx, double my, int button) {
            layout(y);
            for (Button b : buttons) {
                if (b.mouseClicked(mx, my, button)) {
                    return true;
                }
            }
            if (mx >= listLeft && mx < nameAreaEnd()) {
                CommandManagerScreen.this.minecraft.getSoundManager()
                        .play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                runCommand(entry.getCommand());
                return true;
            }
            return false;
        }
    }
}
