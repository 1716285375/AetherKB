package com.aetherkb.common.dto;

import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * PageRequest 分页请求参数测试
 */
class PageRequestTest {

    @Test
    void testDefaultValues() {
        PageRequest pageRequest = new PageRequest();
        assertThat(pageRequest.getPage()).isEqualTo(1);
        assertThat(pageRequest.getSize()).isEqualTo(10);
        assertThat(pageRequest.getKeyword()).isNull();
    }

    @Test
    void testSettersAndGetters() {
        PageRequest pageRequest = new PageRequest();
        pageRequest.setPage(2);
        pageRequest.setSize(20);
        pageRequest.setKeyword("test");

        assertThat(pageRequest.getPage()).isEqualTo(2);
        assertThat(pageRequest.getSize()).isEqualTo(20);
        assertThat(pageRequest.getKeyword()).isEqualTo("test");
    }

    @Test
    void testConstructorWithValues() {
        PageRequest pageRequest = new PageRequest(3, 15, "search");
        assertThat(pageRequest.getPage()).isEqualTo(3);
        assertThat(pageRequest.getSize()).isEqualTo(15);
        assertThat(pageRequest.getKeyword()).isEqualTo("search");
    }

    @Test
    void testGetOffset() {
        PageRequest pageRequest = new PageRequest(1, 10);
        assertThat(pageRequest.getOffset()).isEqualTo(0);

        pageRequest.setPage(2);
        assertThat(pageRequest.getOffset()).isEqualTo(10);

        pageRequest.setPage(3);
        assertThat(pageRequest.getOffset()).isEqualTo(20);
    }
}
