package com.px.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 用户列表查询入参（管理员后台）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class UserQueryDTO extends PageQueryDTO {

    private static final long serialVersionUID = 1L;

    /** 关键字：模糊匹配 username 或 nickname */
    private String keyword;

    /** 角色筛选：student / publisher / admin */
    private String role;

    /** 账号状态筛选：0 禁用，1 正常 */
    private Integer status;
}
