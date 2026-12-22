package com.delivery.file.storage;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 저장 루트 안에서만 파일을 저장·읽기·삭제하는지 DB 없이 확인한다.
 */
class LocalFileStorageTest {

    private static final byte[] CONTENT = {1, 2, 3};

    @TempDir
    private Path tempDir;

    private LocalFileStorage storage;

    @BeforeEach
    void setUp() {
        storage = new LocalFileStorage(new FileProperties("local", tempDir.resolve("upload").toString()));
    }

    @Test
    void storeReadDelete_insideRoot() {
        storage.store("menu/2026/12/", "a.jpg", CONTENT);
        assertThat(storage.read("menu/2026/12/", "a.jpg")).isEqualTo(CONTENT);

        storage.delete("menu/2026/12/", "a.jpg");
        assertThat(tempDir.resolve("upload/menu/2026/12/a.jpg")).doesNotExist();
    }

    @Test
    void currentDirectoryRoot_isAllowed() {
        LocalFileStorage currentDirStorage = new LocalFileStorage(new FileProperties("local", "."));

        // 없는 파일이라 읽기는 실패하지만 경로 검증은 통과해야 한다
        assertThatThrownBy(() -> currentDirStorage.read("menu/", "no-such-file.jpg"))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void parentPath_rejected() throws IOException {
        assertOutsideRejected("../", "secret.txt");
        assertOutsideRejected("menu/", "../../secret.txt");
    }

    @Test
    void siblingDirectoryWithSamePrefix_rejected() throws IOException {
        assertOutsideRejected("../upload-other/", "secret.txt");
    }

    @Test
    void absolutePath_rejected() throws IOException {
        assertOutsideRejected(tempDir.toAbsolutePath().toString(), "secret.txt");
    }

    /** 루트 밖을 가리키면 저장·읽기·삭제가 모두 막히고 밖의 파일이 그대로인지 확인한다. */
    private void assertOutsideRejected(String dirPath, String fileName) throws IOException {
        Path outside = tempDir.resolve("upload").resolve(dirPath).resolve(fileName).normalize();
        Files.createDirectories(outside.getParent());
        Files.writeString(outside, "secret");

        assertThatThrownBy(() -> storage.store(dirPath, fileName, CONTENT))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> storage.read(dirPath, fileName)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> storage.delete(dirPath, fileName)).isInstanceOf(IllegalArgumentException.class);
        assertThat(outside).hasContent("secret");
    }
}
