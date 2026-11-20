package zzzank.probejs.features.minecraft;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.network.chat.HoverEvent;
import zzzank.probejs.utils.ProbeText;

import java.util.Collection;

/**
 * @author ZZZank
 */
public class DumpMessageList extends AbstractSelectionList<DumpMessageList.Entry>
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
    public DumpMessage addEntry(String text) {
        return addEntry(ProbeText.literal(text).gray());
    }

    @Override
    protected void replaceEntries(Collection<Entry> entries) {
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

    public static class Entry extends AbstractSelectionList.Entry<Entry> {
        public final DumpMessage message;

        Entry(ProbeText head) {
            this.message = new DumpMessage(head) {
                @Override
                protected ProbeText modifyText(ProbeText text) {
                    if (text.getStyle().getHoverEvent() == null) {
                        return text.hover(HoverEvent.Action.SHOW_TEXT, text.unwrap());
                    }
                    return text;
                }
            };
        }

        @Override
        public void render(
            PoseStack matrixStack,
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

            font.draw(matrixStack, message.getHead().unwrap(), LIST_HORIZONTAL_PADDING, top, 0xffffff);

            var body = message.getBody();
            if (body != null) {
                font.draw(matrixStack, body.unwrap(), LIST_HORIZONTAL_PADDING + list.headWidth, top, 0xffffff);

                if (isMouseOver) {
                    list.screen.renderComponentHoverEffect(matrixStack, body.getStyle(), mouseX, mouseY);
                }
            }
        }
    }
}
