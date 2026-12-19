package com.px.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 用户注销自己的入参。
 *
 * 只有密码一个字段：注销不可逆，必须用密码再确认一次身份，
 * 避免令牌被盗后被直接注销账号。目标用户由后端从登录态取，这里不接收 id。
 */
@Data
public class UserCancelDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 当前账号的登录密码，用于注销前二次确认身份 */
    private String password;
}
