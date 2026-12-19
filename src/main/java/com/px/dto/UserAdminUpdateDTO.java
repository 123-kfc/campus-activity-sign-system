package com.px.dto;
import lombok.Data;

import java.io.Serializable;

/**
 * 管理员修改用户信息入参
 */

@Data
public class UserAdminUpdateDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 目标用户 ID */
    private Long id;

    /** 新昵称 */
    private String nickname;

    /** 新密码（明文），为空表示不修改密码 */
    private String newPassword;

    /** 角色：student / publisher / admin，仅管理员可改 */
    private String role;

    /** 账号状态：0 禁用，1 正常，仅管理员可改 */
    private Integer status;
}
