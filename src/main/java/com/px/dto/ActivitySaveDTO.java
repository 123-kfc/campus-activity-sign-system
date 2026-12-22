package com.px.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 活动新增 / 修改入参。
 *
 * id 为 null 表示新增，非 null 表示修改；publisherId 由后端从当前登录用户中取，不由前端传入。
 */
@Data
public class ActivitySaveDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 活动 ID：null 新增，非 null 修改 */
    private Long id;

    /** 活动标题 */
    private String title;

    /** 活动封面图片地址，由上传接口返回；不传或传空表示不设置封面 */
    private String coverUrl;

    /** 活动详情描述 */
    private String description;

    /** 活动总名额，必须大于等于 0 */
    private Integer totalQuota;

    /** 报名开始时间，格式 yyyy-MM-dd HH:mm:ss */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime signStartTime;

    /** 报名结束时间，格式 yyyy-MM-dd HH:mm:ss，必须晚于报名开始时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime signEndTime;

    /** 活动附件列表，最多 3 个；每次保存全量覆盖，不传或传空数组表示清空附件 */
    private List<ActivityAttachmentDTO> attachments;
}
