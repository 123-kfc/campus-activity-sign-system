package com.px.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 用户注册入参。
 *
 * 注意：role 不由前端传入，统一由后端置为 {@code student}，避免越权注册管理员。
 */
@Data
public class UserRegisterDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 登录账号（唯一） */
    private String username;

    /** 明文密码，入库前需 BCrypt 加密 */
    private String password;

    /** 确认密码，用于前后端双重校验 */
    private String confirmPassword;

    /** 昵称，为空时默认取 username */
    private String nickname;
}
