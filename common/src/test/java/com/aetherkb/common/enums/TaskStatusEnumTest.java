package com.aetherkb.common.enums;

import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * TaskStatusEnum 任务状态枚举测试
 */
class TaskStatusEnumTest {

    @Test
    void testTaskStatusEnumValues() {
        assertThat(TaskStatusEnum.WAITING.getCode()).isEqualTo(0);
        assertThat(TaskStatusEnum.WAITING.getDescription()).isEqualTo("等待中");

        assertThat(TaskStatusEnum.RUNNING.getCode()).isEqualTo(1);
        assertThat(TaskStatusEnum.RUNNING.getDescription()).isEqualTo("执行中");

        assertThat(TaskStatusEnum.COMPLETED.getCode()).isEqualTo(2);
        assertThat(TaskStatusEnum.COMPLETED.getDescription()).isEqualTo("已完成");

        assertThat(TaskStatusEnum.FAILED.getCode()).isEqualTo(3);
        assertThat(TaskStatusEnum.FAILED.getDescription()).isEqualTo("失败");

        assertThat(TaskStatusEnum.CANCELLED.getCode()).isEqualTo(4);
        assertThat(TaskStatusEnum.CANCELLED.getDescription()).isEqualTo("已取消");

        assertThat(TaskStatusEnum.TIMEOUT.getCode()).isEqualTo(5);
        assertThat(TaskStatusEnum.TIMEOUT.getDescription()).isEqualTo("超时");
    }

    @Test
    void testGetByCode() {
        assertThat(TaskStatusEnum.getByCode(0)).isEqualTo(TaskStatusEnum.WAITING);
        assertThat(TaskStatusEnum.getByCode(1)).isEqualTo(TaskStatusEnum.RUNNING);
        assertThat(TaskStatusEnum.getByCode(2)).isEqualTo(TaskStatusEnum.COMPLETED);
    }

    @Test
    void testGetByCodeWithInvalidCode() {
        assertThat(TaskStatusEnum.getByCode(99)).isNull();
    }
}
