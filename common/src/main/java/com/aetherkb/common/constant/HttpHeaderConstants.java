package com.aetherkb.common.constant;

/**
 * HTTP 头常量
 */
public final class HttpHeaderConstants {

    private HttpHeaderConstants() {
        throw new IllegalStateException("Constant class");
    }

    /**
     * Authorization header
     */
    public static final String AUTHORIZATION = "Authorization";

    /**
     * Bearer token 前缀
     */
    public static final String BEARER_PREFIX = "Bearer ";

    /**
     * Basic auth 前缀
     */
    public static final String BASIC_PREFIX = "Basic ";

    /**
     * Content-Type
     */
    public static final String CONTENT_TYPE = "Content-Type";

    /**
     * Accept
     */
    public static final String ACCEPT = "Accept";

    /**
     * User-Agent
     */
    public static final String USER_AGENT = "User-Agent";

    /**
     * X-Request-ID（用于链路追踪）
     */
    public static final String X_REQUEST_ID = "X-Request-ID";

    /**
     * X-Forwarded-For（获取客户端真实 IP）
     */
    public static final String X_FORWARDED_FOR = "X-Forwarded-For";

    /**
     * X-Real-IP（获取客户端真实 IP）
     */
    public static final String X_REAL_IP = "X-Real-IP";

    /**
     * Origin（跨域请求源）
     */
    public static final String ORIGIN = "Origin";

    /**
     * Access-Control-Allow-Origin
     */
    public static final String ACCESS_CONTROL_ALLOW_ORIGIN = "Access-Control-Allow-Origin";

    /**
     * Access-Control-Allow-Methods
     */
    public static final String ACCESS_CONTROL_ALLOW_METHODS = "Access-Control-Allow-Methods";

    /**
     * Access-Control-Allow-Headers
     */
    public static final String ACCESS_CONTROL_ALLOW_HEADERS = "Access-Control-Allow-Headers";

    /**
     * Application/JSON
     */
    public static final String APPLICATION_JSON = "application/json";

    /**
     * Application/XML
     */
    public static final String APPLICATION_XML = "application/xml";

    /**
     * Text/HTML
     */
    public static final String TEXT_HTML = "text/html";

    /**
     * Multipart/Form-Data
     */
    public static final String MULTIPART_FORM_DATA = "multipart/form-data";

    /**
     * Application/X-WWW-Form-Urlencoded
     */
    public static final String APPLICATION_FORM_URLENCODED = "application/x-www-form-urlencoded";
}
