package com.px.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 活动附件返回对象。
 *
 * 上传接口直接返回这四个字段供前端展示和后续提交；
 * 详情接口的附件列表额外带上主键 id。
 */
@Data
public class ActivityAttachmentVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 附件 ID，上传接口返回时为 null */
    private Long id;

    /** 原始文件名 */
    private String fileName;

    /** 文件访问地址 */
    private String fileUrl;

    /** 文件大小（字节） */
    private Long fileSize;

    /** 扩展名（小写，不含点） */
    private String fileExt;
}
