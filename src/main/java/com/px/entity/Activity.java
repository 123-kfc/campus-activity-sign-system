package com.px.entity;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 活动表实体（对应表 activity）。
 *
 * 采用 is_deleted 做逻辑删除：0 未删除，1 已删除。
 */
@Data
public class Activity implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 活动状态：草稿 */
    public static final Integer STATUS_DRAFT = 0;
    /** 活动状态：上架 */
    public static final Integer STATUS_PUBLISHED = 1;
    /** 活动状态：下架 */
    public static final Integer STATUS_OFFLINE = 2;
    /** 逻辑删除：否 */
    public static final Integer IS_DELETED_NO = 0;
    /** 逻辑删除：是 */
    public static final Integer IS_DELETED_YES = 1;

    /**
     * 把活动状态翻译成中文描述，供 VO 直接展示。
     *
     * @param activityStatus 活动状态 0 / 1 / 2
     * @return 中文描述，未知状态返回空字符串
     */
    public static String statusDesc(Integer activityStatus) {
        if (activityStatus == null) {
            return "";
        }
        return switch (activityStatus) {
            case 0 -> "草稿";
            case 1 -> "上架";
            case 2 -> "下架";
            default -> "";
        };
    }

    /** 活动 ID */
    private Long id;

    /** 活动标题 */
    private String title;

    /** 活动封面图片地址（阿里云 OSS），为空时前端按 ID 取色展示渐变色块 */
    private String coverUrl;

    /** 活动详情描述 */
    private String description;

    /** 活动总名额 */
    private Integer totalQuota;

    /** 报名开始时间 */
    private LocalDateTime signStartTime;

    /** 报名结束时间 */
    private LocalDateTime signEndTime;

    /** 发布者 ID，关联 user.id */
    private Long publisherId;

    /** 活动状态：0 草稿，1 上架，2 下架 */
    private Integer activityStatus;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;

    /** 逻辑删除：0 未删，1 已删 */
    private Integer isDeleted;
}
