package com.aetherkb.common.dto;

import org.junit.jupiter.api.Test;
import java.util.Arrays;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * PageResponse 分页响应结果测试
 */
class PageResponseTest {

    @Test
    void testPageResponse() {
        List<String> data = Arrays.asList("item1", "item2", "item3");
        long total = 100;
        int page = 1;
        int size = 10;

        PageResponse<String> response = PageResponse.of(page, size, total, data);

        assertThat(response.getList()).isEqualTo(data);
        assertThat(response.getTotal()).isEqualTo(total);
        assertThat(response.getPage()).isEqualTo(page);
        assertThat(response.getSize()).isEqualTo(size);
        assertThat(response.getTotalPages()).isEqualTo(10);
        assertThat(response.getHasPrevious()).isFalse();
        assertThat(response.getHasNext()).isTrue();
    }

    @Test
    void testPageResponseWithEmptyData() {
        List<String> data = Arrays.asList();
        long total = 0;
        int page = 1;
        int size = 10;

        PageResponse<String> response = PageResponse.of(page, size, total, data);

        assertThat(response.getList()).isEmpty();
        assertThat(response.getTotal()).isEqualTo(total);
        assertThat(response.getTotalPages()).isEqualTo(0);
        assertThat(response.getHasPrevious()).isFalse();
        assertThat(response.getHasNext()).isFalse();
    }

    @Test
    void testPageResponseWithPartialPage() {
        List<String> data = Arrays.asList("item1", "item2");
        long total = 12;
        int page = 2;
        int size = 10;

        PageResponse<String> response = PageResponse.of(page, size, total, data);

        assertThat(response.getList()).isEqualTo(data);
        assertThat(response.getTotal()).isEqualTo(total);
        assertThat(response.getTotalPages()).isEqualTo(2);
        assertThat(response.getHasPrevious()).isTrue();
        assertThat(response.getHasNext()).isFalse();
    }

    @Test
    void testPageResponseLastPage() {
        List<String> data = Arrays.asList("item1");
        long total = 21;
        int page = 3;
        int size = 10;

        PageResponse<String> response = PageResponse.of(page, size, total, data);

        assertThat(response.getTotalPages()).isEqualTo(3);
        assertThat(response.getHasPrevious()).isTrue();
        assertThat(response.getHasNext()).isFalse();
    }
}
