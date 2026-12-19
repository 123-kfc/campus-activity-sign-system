package com.px.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 报名记录返回对象。
 *
 * activityTitle / username / nickname 需要由 SQL 关联 activity、user 表补充。
 */
@Data
public class ActivitySignVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 报名记录 ID */
    private Long id;

    /** 活动 ID */
    private Long activityId;

    /** 活动标题 */
    private String activityTitle;

    /** 报名用户 ID */
    private Long userId;

    /** 报名用户登录账号 */
    private String username;

    /** 报名用户昵称 */
    private String nickname;

    /** 报名状态：1 已报名，2 已取消 */
    private Integer signStatus;

    /** 报名状态中文描述 */
    private String signStatusDesc;

    /** 报名时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime signTime;

    /** 取消报名时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime cancelTime;

    /** 记录创建时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;
}
