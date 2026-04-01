package com.aetherkb.common.constant;

import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * CommonConstants 通用常量测试
 */
class CommonConstantsTest {

    @Test
    void testCommonConstants() {
        // 数字常量
        assertThat(CommonConstants.ZERO).isEqualTo(0);
        assertThat(CommonConstants.ONE).isEqualTo(1);
        assertThat(CommonConstants.DEFAULT_PAGE).isEqualTo(1);
        assertThat(CommonConstants.DEFAULT_PAGE_SIZE).isEqualTo(10);
        assertThat(CommonConstants.MAX_PAGE_SIZE).isEqualTo(100);
        
        // 字符串常量
        assertThat(CommonConstants.EMPTY).isEqualTo("");
        assertThat(CommonConstants.COMMA).isEqualTo(",");
        assertThat(CommonConstants.SEMICOLON).isEqualTo(";");
        assertThat(CommonConstants.COLON).isEqualTo(":");
        assertThat(CommonConstants.SPACE).isEqualTo(" ");
        assertThat(CommonConstants.DASH).isEqualTo("-");
        assertThat(CommonConstants.UNDERSCORE).isEqualTo("_");
        
        // 布尔常量
        assertThat(CommonConstants.YES).isEqualTo(1);
        assertThat(CommonConstants.NO).isEqualTo(0);
        
        // 状态常量
        assertThat(CommonConstants.STATUS_ENABLE).isEqualTo(1);
        assertThat(CommonConstants.STATUS_DISABLE).isEqualTo(0);
        
        // 删除标记常量
        assertThat(CommonConstants.DELETED_NO).isEqualTo(0);
        assertThat(CommonConstants.DELETED_YES).isEqualTo(1);
    }
}
