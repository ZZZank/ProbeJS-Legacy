package zzzank.probejs.features.minecraft;

import lombok.Getter;
import zzzank.probejs.utils.Asser;
import zzzank.probejs.utils.ProbeText;

import java.util.function.Supplier;

/// A single dump message: immutable head + body that may be updated while the dump is running.
///
/// Implementations may display the message immediately (GUI), or buffer it and emit the final result on
/// [#close()] (non-interactive dump, where intermediate updates cannot be observed).
public class DumpMessage implements AutoCloseable {
    @Getter
    private final ProbeText head;
    @Getter
    private ProbeText body = ProbeText.literal("");
    private Supplier<ProbeText> bodySupplier;

    public DumpMessage(ProbeText head) {
        this.head = Asser.tNotNull(head, "head");
    }

    public void provideBody(ProbeText text) {
        body = modifyText(Asser.tNotNull(text, "body"));
        bodySupplier = null;
    }

    /// Replace current body with a lazily evaluated text provider, so that implementations can poll the latest
    /// progress.
    public void provideBody(Supplier<ProbeText> text) {
        body = null;
        bodySupplier = Asser.tNotNull(text, "bodySupplier");
    }

    public void updateBody() {
        if (bodySupplier != null) {
            body = modifyText(bodySupplier.get());
        }
    }

    protected ProbeText modifyText(ProbeText text) {
        return text;
    }

    /// Marks the end of this message's lifecycle. Called once the content of this entry will no longer be updated.
    @Override
    public void close() {
        // no-op, reserved for non-interactive dump, where message cannot be updated dynamically.
    }

    /// Creates messages to be filled in by the dump pipeline.
    public interface Factory {
        DumpMessage addEntry(ProbeText text);

        default DumpMessage addEntry(String text) {
            return addEntry(ProbeText.literal(text).gray());
        }
    }
}
