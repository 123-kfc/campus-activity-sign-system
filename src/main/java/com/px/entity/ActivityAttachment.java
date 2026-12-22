package com.px.entity;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 活动附件实体，对应 activity_attachment 表。
 *
 * 一个活动最多挂 3 个附件。每次保存活动时全量覆盖：旧记录逻辑删除，新记录重新插入，
 * 历史记录保留在表里方便追溯。
 */
@Data
public class ActivityAttachment implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 附件 ID */
    private Long id;

    /** 所属活动 ID */
    private Long activityId;

    /** 原始文件名，用于页面展示和下载另存名 */
    private String fileName;

    /** 文件访问地址（阿里云 OSS） */
    private String fileUrl;

    /** 文件大小（字节） */
    private Long fileSize;

    /** 扩展名（小写，不含点） */
    private String fileExt;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;

    /** 逻辑删除标记：0 未删，1 已删 */
    private Integer isDeleted;
}
