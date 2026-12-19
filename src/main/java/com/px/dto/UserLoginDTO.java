package com.px.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 用户登录入参。
 */
@Data
public class UserLoginDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 登录账号 */
    private String username;

    /** 明文密码，与库中 BCrypt 密文比对 */
    private String password;
}
