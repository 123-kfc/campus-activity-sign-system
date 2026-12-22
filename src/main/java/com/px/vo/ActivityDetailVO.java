package com.px.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 活动详情返回对象，在列表字段基础上补充详情页专属信息。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ActivityDetailVO extends ActivityVO {

    private static final long serialVersionUID = 1L;

    /** 活动详情描述 */
    private String description;

    /** 当前登录用户是否已报名（未登录时为 false） */
    private Boolean signed;

    /** 当前是否处于报名时间区间内（后端按 signStartTime / signEndTime 计算，避免前端时间不准） */
    private Boolean signTimeAvailable;

    /** 活动附件列表，无附件时为空列表；属于活动快照字段，随详情一起缓存 */
    private List<ActivityAttachmentVO> attachments;
}
