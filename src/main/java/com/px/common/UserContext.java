package com.px.common;

/**
 * 当前登录用户上下文。
 * 拦截器解析 JWT 成功后把用户信息放进 ThreadLocal，Controller / Service 里直接取，
 * 不必再让前端传 userId、也不用手动传参。请求结束时必须在拦截器里清理，否则线程池复用时会造成数据串号。
 */
public class UserContext {

    private static final ThreadLocal<LoginUser> HOLDER = new ThreadLocal<>();

    private UserContext() {
    }

    /**
     * 登录用户信息，字段与 JWT 里的声明一一对应。
     *
     * @param id       用户 ID
     * @param username 登录账号
     * @param role     角色值 student / publisher / admin
     */
    public record LoginUser(Long id, String username, String role) {
    }

    /**
     * 保存当前登录用户，由拦截器调用。
     *
     * @param loginUser 登录用户
     */
    public static void set(LoginUser loginUser) {
        HOLDER.set(loginUser);
    }

    /**
     * 获取当前登录用户。
     *
     * @return 登录用户，未登录时为 null
     */
    public static LoginUser get() {
        return HOLDER.get();
    }

    /**
     * 获取当前登录用户 ID。
     *
     * @return 用户 ID，未登录时为 null
     */
    public static Long getUserId() {
        LoginUser loginUser = HOLDER.get();
        return loginUser == null ? null : loginUser.id();
    }

    /**
     * 获取当前登录用户的角色。
     *
     * @return 角色值，未登录时为 null
     */
    public static String getRole() {
        LoginUser loginUser = HOLDER.get();
        return loginUser == null ? null : loginUser.role();
    }

    /**
     * 清理上下文，必须放在拦截器的 afterCompletion 里。
     */
    public static void clear() {
        HOLDER.remove();
    }
}
