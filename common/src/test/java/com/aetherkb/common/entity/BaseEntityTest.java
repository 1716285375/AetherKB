package com.aetherkb.common.entity;

import org.junit.jupiter.api.Test;
import java.time.LocalDateTime;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * BaseEntity 基础实体类测试
 */
class BaseEntityTest {

    @Test
    void testBaseEntity() {
        TestEntity entity = new TestEntity();
        Long id = 1L;
        LocalDateTime now = LocalDateTime.now();

        entity.setId(id);
        entity.setCreateTime(now);
        entity.setUpdateTime(now);

        assertThat(entity.getId()).isEqualTo(id);
        assertThat(entity.getCreateTime()).isEqualTo(now);
        assertThat(entity.getUpdateTime()).isEqualTo(now);
    }

    @Test
    void testBaseEntityWithNullValues() {
        TestEntity entity = new TestEntity();
        assertThat(entity.getId()).isNull();
        assertThat(entity.getCreateTime()).isNull();
        assertThat(entity.getUpdateTime()).isNull();
    }

    // 用于测试的子类
    static class TestEntity extends BaseEntity {
        private String name;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }
    }
}
