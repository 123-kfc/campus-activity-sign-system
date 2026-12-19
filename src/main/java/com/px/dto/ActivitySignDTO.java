package com.px.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 活动报名 / 取消报名入参。
 *
 * userId 由后端从登录态中取，前端只需传活动 ID。
 */
@Data
public class ActivitySignDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 活动 ID */
    private Long activityId;
}
