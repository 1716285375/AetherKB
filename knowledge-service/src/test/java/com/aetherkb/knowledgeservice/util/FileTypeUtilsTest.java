package com.aetherkb.knowledgeservice.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * FileTypeUtils 单元测试
 */
class FileTypeUtilsTest {

    @Test
    void testIsAllowedType_PDF() {
        assertTrue(FileTypeUtils.isAllowedType("document.pdf"));
    }

    @Test
    void testIsAllowedType_DOCX() {
        assertTrue(FileTypeUtils.isAllowedType("document.docx"));
    }

    @Test
    void testIsAllowedType_TXT() {
        assertTrue(FileTypeUtils.isAllowedType("document.txt"));
    }

    @Test
    void testIsAllowedType_MD() {
        assertTrue(FileTypeUtils.isAllowedType("document.md"));
    }

    @Test
    void testIsAllowedType_XLSX() {
        assertTrue(FileTypeUtils.isAllowedType("document.xlsx"));
    }

    @Test
    void testIsAllowedType_PPTX() {
        assertTrue(FileTypeUtils.isAllowedType("document.pptx"));
    }

    @Test
    void testIsAllowedType_Unsupported_EXE() {
        assertFalse(FileTypeUtils.isAllowedType("document.exe"));
    }

    @Test
    void testIsAllowedType_Unsupported_ZIP() {
        assertFalse(FileTypeUtils.isAllowedType("document.zip"));
    }

    @Test
    void testIsAllowedType_CaseInsensitive() {
        assertTrue(FileTypeUtils.isAllowedType("document.PDF"));
        assertTrue(FileTypeUtils.isAllowedType("document.Docx"));
    }

    @Test
    void testGetExtension_PDF() {
        assertEquals("pdf", FileTypeUtils.getExtension("document.pdf"));
    }

    @Test
    void testGetExtension_DOCX() {
        assertEquals("docx", FileTypeUtils.getExtension("document.docx"));
    }

    @Test
    void testGetExtension_NoExtension() {
        assertEquals("", FileTypeUtils.getExtension("document"));
    }

    @Test
    void testGetExtension_Null() {
        assertEquals("", FileTypeUtils.getExtension(null));
    }

    @Test
    void testGetExtension_Empty() {
        assertEquals("", FileTypeUtils.getExtension(""));
    }

    @Test
    void testGenerateUniqueFileName_PDF() {
        String uniqueName = FileTypeUtils.generateUniqueFileName("test.pdf");
        assertTrue(uniqueName.endsWith(".pdf"));
        assertNotEquals("test.pdf", uniqueName);
    }

    @Test
    void testGenerateUniqueFileName_DOCX() {
        String uniqueName = FileTypeUtils.generateUniqueFileName("test.docx");
        assertTrue(uniqueName.endsWith(".docx"));
    }

    @Test
    void testGenerateUniqueFileName_NoExtension() {
        String uniqueName = FileTypeUtils.generateUniqueFileName("test");
        assertFalse(uniqueName.contains("."));
    }

    @Test
    void testGenerateUniqueFileName_Unique() {
        String name1 = FileTypeUtils.generateUniqueFileName("test.pdf");
        String name2 = FileTypeUtils.generateUniqueFileName("test.pdf");
        assertNotEquals(name1, name2);
    }
}
