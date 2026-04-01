package com.aetherkb.common.constant;

import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * HttpHeaderConstants HTTP 头常量测试
 */
class HttpHeaderConstantsTest {

    @Test
    void testHttpHeaderConstants() {
        // Header 名称
        assertThat(HttpHeaderConstants.AUTHORIZATION).isEqualTo("Authorization");
        assertThat(HttpHeaderConstants.CONTENT_TYPE).isEqualTo("Content-Type");
        assertThat(HttpHeaderConstants.ACCEPT).isEqualTo("Accept");
        assertThat(HttpHeaderConstants.USER_AGENT).isEqualTo("User-Agent");
        assertThat(HttpHeaderConstants.X_REQUEST_ID).isEqualTo("X-Request-ID");
        
        // Token 前缀
        assertThat(HttpHeaderConstants.BEARER_PREFIX).isEqualTo("Bearer ");
        assertThat(HttpHeaderConstants.BASIC_PREFIX).isEqualTo("Basic ");
        
        // Content-Type 值
        assertThat(HttpHeaderConstants.APPLICATION_JSON).isEqualTo("application/json");
        assertThat(HttpHeaderConstants.APPLICATION_XML).isEqualTo("application/xml");
        assertThat(HttpHeaderConstants.TEXT_HTML).isEqualTo("text/html");
        assertThat(HttpHeaderConstants.MULTIPART_FORM_DATA).isEqualTo("multipart/form-data");
        assertThat(HttpHeaderConstants.APPLICATION_FORM_URLENCODED).isEqualTo("application/x-www-form-urlencoded");
    }
}
