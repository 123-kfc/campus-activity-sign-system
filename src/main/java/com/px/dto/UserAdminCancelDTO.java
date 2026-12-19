package com.px.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 管理员注销指定用户的入参。
 *
 * 只有目标用户 id 一个字段：管理员不知道别人密码，身份由角色权限保证。
 */
@Data
public class UserAdminCancelDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 要注销的目标用户 ID */
    private Long id;
}
