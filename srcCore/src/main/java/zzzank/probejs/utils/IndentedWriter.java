package zzzank.probejs.utils;

import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.io.Writer;
import java.util.Objects;

/// writer wrapper that can make written line indented based on the indent value set by [#setIndent(int)] and
/// [#pushIndent()] and [#popIndent()]
///
/// @author ZZZank
public class IndentedWriter<T extends Writer> extends Writer {

    /// create a [IndentedWriter] that uses 4 spaces as indentation
    ///
    /// @param writer writer to be wrapped
    public static <T extends Writer> IndentedWriter<T> space4(T writer) {
        return new IndentedWriter<>(writer, "    ");
    }

    /// create a [IndentedWriter] that uses 2 spaces as indentation
    ///
    /// @param writer writer to be wrapped
    public static <T extends Writer> IndentedWriter<T> space2(T writer) {
        return new IndentedWriter<>(writer, "  ");
    }

    /// create a [IndentedWriter] that uses 1 tab as indentation
    ///
    /// @param writer writer to be wrapped
    public static <T extends Writer> IndentedWriter<T> tab(T writer) {
        return new IndentedWriter<>(writer, "\t");
    }

    /// current indent level
    private int indent = 0;
    /// precompiled indentation
    private char[] indentChars = new char[0];
    private final Scope scope = new Scope();

    public final T out;
    public final String indentStr;

    public IndentedWriter(T out, String indentStr) {
        this.out = Objects.requireNonNull(out, "out == null");
        this.indentStr = Objects.requireNonNull(indentStr, "indent string == null");
    }

    public void setIndent(int indent) {
        if (indent < 0) {
            throw new IllegalArgumentException();
        }
        this.indent = indent;
        this.indentChars = indentStr.repeat(indent).toCharArray();
    }

    @Override
    public void write(char @NotNull [] chars, int off, int len) throws IOException {
        if (len == 0) {
            return;
        } else if (this.indent == 0) {
            out.write(chars, off, len);
            return;
        }

        var pos = off;
        final var end = off + len;

        while (pos < end) {
            var start = pos;
            pos = findNextLineBreak(chars, pos, end);

            if (pos < 0) {
                // no '\n'
                out.write(chars, start, end - start);
                break;
            } else {
                pos++; // +1 to include '\n' when computing write region
                out.write(chars, start, pos - start);
                out.write(this.indentChars);
            }
        }
    }

    @Override
    public void flush() throws IOException {
        out.flush();
    }

    @Override
    public void close() throws IOException {
        out.close();
    }

    private static int findNextLineBreak(final char[] chars, final int begin, final int end) {
        for (int i = begin; i < end; i++) {
            if (chars[i] == '\n') {
                return i;
            }
        }
        return -1;
    }

    /// Increase indent level by 1
    ///
    /// @see #setIndent(int)
    public void pushIndent() {
        setIndent(indent + 1);
    }

    /// Decrease indent level by 1
    ///
    /// @see #setIndent(int)
    public void popIndent() {
        setIndent(indent - 1);
    }

    /// A utility method for automatically pushing/popping indentation. By wrapping this method call in a
    /// `try-with-resources` block, indent level of this writer can be automatically increased/decreased.
    ///
    /// when this method is invoked, [#pushIndent()] will be called to increase indent level
    ///
    /// the return value of this method is a [AutoCloseable] that, when it's [Scope#close()] is
    /// invoked, will call [#popIndent()] of this writer to decrease indent level
    ///
    /// Example:
    /// ```
    /// IndentedWriter writer = ... ;
    /// writer.write("no indent\n");
    /// try (var ignored = writer.scope()) {
    ///     writer.write("have indent\n")
    /// }
    /// writer.write("no indent again\n");
    /// ```
    public Scope scope() {
        pushIndent();
        return scope;
    }

    public final class Scope implements AutoCloseable {
        @Override
        public void close() {
            popIndent();
        }
    }
}
