package test;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import zzzank.probejs.utils.IndentedWriter;

import java.io.IOException;
import java.io.StringWriter;
import java.io.Writer;
import java.util.function.Function;

/// @see IndentedWriter
public class IndentedWriterTest {

    @Test
    public void singleLine() throws IOException {
        var original = "single line example";
        var result = withWriter(writer -> {
            writer.write(original);
        });
        Assertions.assertEquals(original, result);
    }

    @Test
    public void multiLine() throws IOException {
        var original = "multi\nline\nexample";
        var result = withWriter(writer -> {
            writer.write(original);
        });
        Assertions.assertEquals(original, result);
    }

    @Test
    public void setIndent() throws IOException {
        var original = "multi\nline\nexample";
        var result = withWriter(writer -> {
            writer.setIndent(1);
            writer.write(original);
        });
        Assertions.assertEquals("multi\n\tline\n\texample", result);
    }

    @Test
    public void scope() throws IOException {
        var original = "multi\nline\nexample";
        var result = withWriter(writer -> {
            try (var ignored = writer.scope()) {
                writer.write(original);
            }
        });
        Assertions.assertEquals("multi\n\tline\n\texample", result);
    }

    @Test
    public void nestedScope() throws IOException {
        var result = withWriter(writer -> {
            writer.write("\nlevel0");
            try (var ignored1 = writer.scope()) {
                writer.write("\nlevel1");
                try (var ignored2 = writer.scope()) {
                    writer.write("\nlevel2");
                }
                writer.write("\nlevel1");
            }
        });
        Assertions.assertEquals("\nlevel0\n\tlevel1\n\t\tlevel2\n\tlevel1", result);
    }

    private static String withWriter(WriterAction action) throws IOException {
        return withWriter(IndentedWriter::tab, action);
    }

    private static String withWriter(Function<Writer, IndentedWriter<?>> toIndented, WriterAction action) throws IOException {
        var stringWriter = new StringWriter();
        var indentedWriter = toIndented.apply(stringWriter);
        action.apply(indentedWriter);
        return stringWriter.toString();
    }

    private interface WriterAction {
        void apply(IndentedWriter<?> writer) throws IOException;
    }
}
