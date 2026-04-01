package com.aetherkb.common.utils;

import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * FileUtils 文件工具类测试
 */
class FileUtilsTest {

    @Test
    void testGetFileNameWithoutExtension() {
        assertThat(FileUtils.getFileNameWithoutExtension("test.txt")).isEqualTo("test");
        assertThat(FileUtils.getFileNameWithoutExtension("document.pdf")).isEqualTo("document");
        assertThat(FileUtils.getFileNameWithoutExtension("file.with.dots.docx")).isEqualTo("file.with.dots");
        assertThat(FileUtils.getFileNameWithoutExtension("file")).isEqualTo("file");
        assertThat(FileUtils.getFileNameWithoutExtension(null)).isEqualTo("");
        assertThat(FileUtils.getFileNameWithoutExtension("")).isEqualTo("");
    }

    @Test
    void testGetFileExtension() {
        assertThat(FileUtils.getFileExtension("test.txt")).isEqualTo(".txt");
        assertThat(FileUtils.getFileExtension("document.PDF")).isEqualTo(".pdf");
        assertThat(FileUtils.getFileExtension("file.with.dots.docx")).isEqualTo(".docx");
        assertThat(FileUtils.getFileExtension("file")).isEqualTo("");
        assertThat(FileUtils.getFileExtension(null)).isEqualTo("");
        assertThat(FileUtils.getFileExtension("")).isEqualTo("");
    }

    @Test
    void testIsImageFile() {
        assertThat(FileUtils.isImageFile("photo.jpg")).isTrue();
        assertThat(FileUtils.isImageFile("image.PNG")).isTrue();
        assertThat(FileUtils.isImageFile("picture.gif")).isTrue();
        assertThat(FileUtils.isImageFile("document.pdf")).isFalse();
        assertThat(FileUtils.isImageFile("file.txt")).isFalse();
        assertThat(FileUtils.isImageFile(null)).isFalse();
    }

    @Test
    void testIsDocumentFile() {
        assertThat(FileUtils.isDocumentFile("document.pdf")).isTrue();
        assertThat(FileUtils.isDocumentFile("report.docx")).isTrue();
        assertThat(FileUtils.isDocumentFile("data.xlsx")).isTrue();
        assertThat(FileUtils.isDocumentFile("notes.txt")).isTrue();
        assertThat(FileUtils.isDocumentFile("photo.jpg")).isFalse();
        assertThat(FileUtils.isDocumentFile(null)).isFalse();
    }

    @Test
    void testIsValidFileSize() {
        long validSize = 1024 * 1024; // 1MB
        long invalidSize = 20 * 1024 * 1024; // 20MB
        
        assertThat(FileUtils.isValidFileSize(validSize)).isTrue();
        assertThat(FileUtils.isValidFileSize(invalidSize)).isFalse();
    }

    @Test
    void testFormatFileSize() {
        assertThat(FileUtils.formatFileSize(0)).isEqualTo("0.00 B");
        assertThat(FileUtils.formatFileSize(1024)).isEqualTo("1.00 KB");
        assertThat(FileUtils.formatFileSize(1024 * 1024)).isEqualTo("1.00 MB");
        assertThat(FileUtils.formatFileSize(1024 * 1024 * 1024)).isEqualTo("1.00 GB");
        assertThat(FileUtils.formatFileSize(1024L * 1024 * 1024 * 1024)).isEqualTo("1.00 TB");
    }

    @Test
    void testGenerateUniqueFileName() {
        String uniqueName1 = FileUtils.generateUniqueFileName("test.txt");
        String uniqueName2 = FileUtils.generateUniqueFileName("test.txt");
        
        assertThat(uniqueName1).endsWith(".txt");
        assertThat(uniqueName2).endsWith(".txt");
        assertThat(uniqueName1).isNotEqualTo(uniqueName2);
    }

    @Test
    void testExists() {
        assertThat(FileUtils.exists(null)).isFalse();
        assertThat(FileUtils.exists("")).isFalse();
        assertThat(FileUtils.exists("nonexistent-file.txt")).isFalse();
    }
}
