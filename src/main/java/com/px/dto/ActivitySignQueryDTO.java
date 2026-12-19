package com.px.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 报名记录查询入参。
 *
 * 学生查自己的报名记录时传 userId，发布者查看某活动报名名单时传 activityId。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ActivitySignQueryDTO extends PageQueryDTO {

    private static final long serialVersionUID = 1L;

    /** 活动 ID 筛选 */
    private Long activityId;

    /** 用户 ID 筛选 */
    private Long userId;

    /** 报名状态筛选：1 已报名，2 已取消 */
    private Integer signStatus;
}
