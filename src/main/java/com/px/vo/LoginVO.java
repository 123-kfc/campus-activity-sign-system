package com.px.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 登录成功返回对象。
 */
@Data
public class LoginVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 登录令牌 JWT */
    private String token;

    /** 当前登录用户信息 */
    private UserVO userInfo;
}
