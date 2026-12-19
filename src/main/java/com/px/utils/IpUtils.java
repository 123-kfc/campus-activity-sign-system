package com.px.utils;

import jakarta.servlet.http.HttpServletRequest;

/**
 * 取客户端真实 IP。
 *
 * 直接 request.getRemoteAddr() 在配置了反向代理（比如前端 Nginx）后会拿到代理的 IP，
 * 所以优先读 X-Forwarded-For 的第一个地址。
 */
public final class IpUtils {

    private static final String UNKNOWN = "unknown";

    private static final String[] HEADERS = {
            "X-Forwarded-For",
            "X-Real-IP",
            "Proxy-Client-IP",
            "WL-Proxy-Client-IP"
    };

    private IpUtils() {
    }

    /**
     * 取客户端 IP，取不到时返回 "unknown"。
     *
     * @param request 当前请求
     * @return IP 字符串
     */
    public static String getIp(HttpServletRequest request) {
        if (request == null) {
            return UNKNOWN;
        }
        for (String header : HEADERS) {
            String value = request.getHeader(header);
            if (value != null && !value.isBlank() && !UNKNOWN.equalsIgnoreCase(value)) {
                // X-Forwarded-For 可能是 "客户端IP, 代理1, 代理2"，第一个才是真实来源
                int comma = value.indexOf(',');
                return comma > 0 ? value.substring(0, comma).trim() : value.trim();
            }
        }
        return request.getRemoteAddr();
    }
}
