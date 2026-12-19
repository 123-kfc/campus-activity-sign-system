package com.px.entity;

import lombok.Data;
import lombok.ToString;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Set;

/**
 * 用户表实体（对应表 user）。
 *
 * 采用 delete_time 实现逻辑删除：NULL 表示未删除，非 NULL 表示已注销。
 * 唯一索引为 (username, delete_time)，因此同一账号注销后可以重新注册。
 */
@Data
@ToString(exclude = "password")
public class User implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 角色：学生 */
    public static final String ROLE_STUDENT = "student";
    /** 角色：活动发布者 */
    public static final String ROLE_PUBLISHER = "publisher";
    /** 角色：管理员 */
    public static final String ROLE_ADMIN = "admin";

    /** 账号状态：禁用 */
    public static final Integer STATUS_DISABLED = 0;
    /** 账号状态：正常 */
    public static final Integer STATUS_NORMAL = 1;

    /**
     * 全部合法角色，用于白名单校验。
     *
     * Set.of 生成的是不可变集合，线程安全且只初始化一次，适合作为常量使用。
     */
    private static final Set<String> VALID_ROLES = Set.of(ROLE_STUDENT, ROLE_PUBLISHER, ROLE_ADMIN);

    /**
     * 校验角色值是否合法（白名单：只放行已知角色，其余一律拒绝）。
     *
     * 注意不能直接写 VALID_ROLES.contains(role)：Set.of 生成的集合在 contains(null) 时
     * 会抛 NullPointerException，所以必须先判 null。
     *
     * @param role 角色值
     * @return true 表示是合法角色
     */
    public static boolean isValidRole(String role) {
        return role != null && VALID_ROLES.contains(role);
    }

    /**
     * 把角色值翻译成中文描述，供 VO 直接展示。
     *
     * @param role 角色值 student / publisher / admin
     * @return 中文描述，未知角色原样返回
     */
    public static String roleDesc(String role) {
        if (role == null) {
            return "";
        }
        return switch (role) {
            case ROLE_STUDENT -> "学生";
            case ROLE_PUBLISHER -> "活动发布者";
            case ROLE_ADMIN -> "管理员";
            default -> role;
        };
    }

    /** 主键 ID */
    private Long id;

    /** 登录账号 */
    private String username;

    /** 加密密码（BCrypt） */
    private String password;

    /** 用户昵称 */
    private String nickname;

    /** 角色：student 学生 / publisher 活动发布者 / admin 管理员 */
    private String role;

    /** 账号状态：0 禁用，1 正常 */
    private Integer status;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;

    /** 删除时间：NULL 代表未删除，非 NULL 代表已注销 */
    private LocalDateTime deleteTime;
}
