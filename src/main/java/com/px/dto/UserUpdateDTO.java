package com.px.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 用户信息修改入参（用户改自己）。
 *
 * 字段均为可选，只更新非空字段。这里刻意不包含 id、role、status：
 * 目标用户固定由后端从登录态取，角色和账号状态只有管理员通过
 * /api/user/admin/update 才能改，从数据结构上就堵死越权。
 */
@Data
public class UserUpdateDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 新昵称，最长 50 个字符 */
    private String nickname;

    /** 新密码（明文），为空表示不修改密码 */
    private String newPassword;

    /** 原密码：修改密码时必填，用于校验身份 */
    private String oldPassword;
}
