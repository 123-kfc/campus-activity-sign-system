package com.px.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 活动附件入参，随活动新增 / 修改一起提交。
 *
 * 文件本身先调上传接口拿到访问地址，这里只传元信息；
 * 服务端会校验地址前缀、扩展名白名单和大小，不直接信任前端。
 */
@Data
public class ActivityAttachmentDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 原始文件名 */
    private String fileName;

    /** 文件访问地址，由附件上传接口返回 */
    private String fileUrl;

    /** 文件大小（字节） */
    private Long fileSize;

    /** 扩展名（小写，不含点） */
    private String fileExt;
}
