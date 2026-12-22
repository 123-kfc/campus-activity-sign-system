package com.px.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 活动列表返回对象。
 *
 * signedCount / publisherName 等字段需要由 SQL 关联查询补充（见 Mapper 的 resultMap）。
 */
@Data
public class ActivityVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 活动 ID */
    private Long id;

    /** 活动标题 */
    private String title;

    /** 活动封面图片地址（阿里云 OSS），为 null 时前端展示渐变色块 */
    private String coverUrl;

    /** 活动总名额 */
    private Integer totalQuota;

    /** 已报名人数（sign_status = 1 且未删除的记录数） */
    private Integer signedCount;

    /** 剩余名额 = totalQuota - signedCount */
    private Integer remainingQuota;

    /** 报名开始时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime signStartTime;

    /** 报名结束时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime signEndTime;

    /** 发布者 ID */
    private Long publisherId;

    /** 发布者昵称 */
    private String publisherName;

    /** 活动状态：0 草稿，1 上架，2 下架 */
    private Integer activityStatus;

    /** 活动状态中文描述 */
    private String activityStatusDesc;

    /** 创建时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    /** 更新时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;
}
