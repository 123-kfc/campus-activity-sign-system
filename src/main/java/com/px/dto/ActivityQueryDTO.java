package com.px.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 活动列表查询入参。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ActivityQueryDTO extends PageQueryDTO {

    private static final long serialVersionUID = 1L;

    /** 关键字：模糊匹配活动标题 */
    private String keyword;

    /** 活动状态筛选：0 草稿，1 上架，2 下架 */
    private Integer activityStatus;

    /** 发布者 ID 筛选：发布者查看自己发布的活动时使用 */
    private Long publisherId;
}
