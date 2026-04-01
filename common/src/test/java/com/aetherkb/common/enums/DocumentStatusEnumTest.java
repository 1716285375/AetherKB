package com.aetherkb.common.enums;

import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * DocumentStatusEnum 文档状态枚举测试
 */
class DocumentStatusEnumTest {

    @Test
    void testDocumentStatusEnumValues() {
        assertThat(DocumentStatusEnum.PENDING.getCode()).isEqualTo(0);
        assertThat(DocumentStatusEnum.PENDING.getDescription()).isEqualTo("待处理");

        assertThat(DocumentStatusEnum.PROCESSING.getCode()).isEqualTo(1);
        assertThat(DocumentStatusEnum.PROCESSING.getDescription()).isEqualTo("处理中");

        assertThat(DocumentStatusEnum.COMPLETED.getCode()).isEqualTo(2);
        assertThat(DocumentStatusEnum.COMPLETED.getDescription()).isEqualTo("已完成");

        assertThat(DocumentStatusEnum.FAILED.getCode()).isEqualTo(3);
        assertThat(DocumentStatusEnum.FAILED.getDescription()).isEqualTo("失败");

        assertThat(DocumentStatusEnum.DELETED.getCode()).isEqualTo(4);
        assertThat(DocumentStatusEnum.DELETED.getDescription()).isEqualTo("已删除");
    }

    @Test
    void testGetByCode() {
        assertThat(DocumentStatusEnum.getByCode(0)).isEqualTo(DocumentStatusEnum.PENDING);
        assertThat(DocumentStatusEnum.getByCode(1)).isEqualTo(DocumentStatusEnum.PROCESSING);
        assertThat(DocumentStatusEnum.getByCode(2)).isEqualTo(DocumentStatusEnum.COMPLETED);
    }

    @Test
    void testGetByCodeWithInvalidCode() {
        assertThat(DocumentStatusEnum.getByCode(99)).isNull();
    }
}
