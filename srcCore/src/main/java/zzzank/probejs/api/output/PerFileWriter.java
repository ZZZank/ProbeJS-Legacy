package zzzank.probejs.api.output;

import lombok.val;
import org.jetbrains.annotations.NotNull;
import zzzank.probejs.lang.typescript.TypeScriptFile;
import zzzank.probejs.utils.NameUtils;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * @author ZZZank
 */
public class PerFileWriter extends AbstractWriter {
    protected final List<TypeScriptFile> files = new ArrayList<>();

    @Override
    public void accept(@NotNull TypeScriptFile file) {
        this.files.add(file);
    }

    @Override
    protected void postWriting() {
        files.clear();
    }

    @Override
    public int countAcceptedFiles() {
        return files.size();
    }

    @Override
    protected void writeClasses(Path base) throws IOException {
        for (val file : files) {
            val filePath = base.resolve(file.path.getRemappedName() + suffix);
            try (val writer = writerProvider.apply(filePath)) {
                writeFile(file, writer);
            }
        }
    }

    @Override
    protected void writeIndex(Path base) throws IOException {
        try (val writer = writerProvider.apply(base.resolve(INDEX_FILE_NAME + suffix))) {
            for (val file : files) {
                writer.write(String.format(
                    "/// <reference path=%s />\n",
                    NameUtils.quote(file.path.getRemappedName() + suffix)
                ));
            }
        }
    }
}
