package zzzank.probejs.features.minecraft;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.network.chat.HoverEvent;
import org.jetbrains.annotations.NotNull;
import zzzank.probejs.utils.ProbeText;

import java.util.Collection;
import java.util.List;

/**
 * @author ZZZank
 */
public class DumpMessageList extends ContainerObjectSelectionList<DumpMessageList.Entry>
    implements DumpMessage.Factory {
    private static final int LIST_HORIZONTAL_PADDING = 10;

    public final ProbeJSDumpScreen screen;
    private int headWidth;

    public DumpMessageList(Minecraft mc, int width, int height, int top, int bottom, ProbeJSDumpScreen screen) {
        super(mc, width, height, top, bottom, mc.font.lineHeight * 2);
        this.screen = screen;
    }

    @Override
    public int getRowWidth() {
        // 155 * 2 + 10, 2 buttons + padding
        return 310;
    }

    @Override
    protected int getScrollbarPosition() {
        return width - LIST_HORIZONTAL_PADDING;
    }

    @Override
    public DumpMessage addEntry(ProbeText text) {
        var entry = new Entry(text);
        this.addEntry(entry);
        updateHeadWidth();
        return entry.message;
    }

    @Override
    protected void replaceEntries(@NotNull Collection<Entry> entries) {
        super.replaceEntries(entries);
        updateHeadWidth();
    }

    protected void updateHeadWidth() {
        var font = minecraft.font;
        headWidth = this.children()
            .stream()
            .mapToInt(entry -> font.width(entry.message.getHead().unwrap()))
            .max()
            .orElse(0) + 2;
    }

    public static class Entry extends ContainerObjectSelectionList.Entry<Entry> {
        public final DumpMessage message;

        Entry(ProbeText head) {
            this.message = new DumpMessage(head) {
                @Override
                protected ProbeText modifyText(ProbeText text) {
                    if (text.getStyle().getHoverEvent() == null) {
                        return text.hover(HoverEvent.Action.SHOW_TEXT, text.unwrap().copy());
                    }
                    return text;
                }
            };
        }

        @Override
        public void render(
            @NotNull GuiGraphics guiGraphics,
            int index,
            int top,
            int left,
            int width,
            int height,
            int mouseX,
            int mouseY,
            boolean isMouseOver,
            float partialTicks
        ) {
            @SuppressWarnings("deprecation")
            var list = (DumpMessageList) this.list;
            if (list == null) {
                return;
            }
            var font = list.minecraft.font;

            guiGraphics.drawString(font, message.getHead().unwrap(), LIST_HORIZONTAL_PADDING, top, 0xffffff, false);

            var body = message.getBody();
            if (body != null) {
                guiGraphics.drawString(font, body.unwrap(), LIST_HORIZONTAL_PADDING + list.headWidth, top, 0xffffff, false);

                if (isMouseOver) {
                    guiGraphics.renderComponentHoverEffect(font, body.getStyle(), mouseX, mouseY);
                }
            }
        }

        @Override
        public @NotNull List<? extends NarratableEntry> narratables() {
            return java.util.Collections.emptyList();
        }

        @Override
        public @NotNull List<? extends GuiEventListener> children() {
            return List.of();
        }
    }
}
