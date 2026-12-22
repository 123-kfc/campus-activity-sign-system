package com.px.service;

import com.aliyun.oss.ClientException;
import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;
import com.aliyun.oss.OSSException;
import com.aliyun.oss.model.ObjectMetadata;
import com.px.exception.BusinessException;
import com.px.vo.ActivityAttachmentVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Set;
import java.util.UUID;

/**
 * 活动封面与附件的上传。
 *
 * 采用后端中转：前端把文件交给本服务，服务端校验后再传到阿里云 OSS。
 * 密钥不会下发到浏览器，也能复用登录拦截器和角色注解做权限控制。
 *
 * bucket 需要设置为公共读、私有写，否则返回的地址在页面里会 403。
 * 上传属于低频操作，每次请求新建一个客户端并在 finally 中释放，
 * 省去单例 Bean 的容器生命周期管理，这点开销可以接受。
 */
@Slf4j
@Service
public class OssService {

    /** 封面允许的图片扩展名 */
    private static final Set<String> ALLOWED_IMAGE_EXT = Set.of("jpg", "jpeg", "png", "webp");

    /** 附件允许的扩展名：pdf / doc / docx / xls / xlsx / ppt / pptx / zip */
    private static final Set<String> ALLOWED_ATTACHMENT_EXT =
            Set.of("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "zip");

    /** 封面单文件大小上限 5MB，与 Service 层校验保持一致 */
    private static final long MAX_IMAGE_SIZE = 5 * 1024 * 1024L;

    /** 附件单文件大小上限 10MB，与 spring.servlet.multipart.max-file-size 保持一致 */
    private static final long MAX_ATTACHMENT_SIZE = 10 * 1024 * 1024L;

    /** 附件原始文件名最大长度，对应 activity_attachment.file_name 列宽 */
    private static final int MAX_FILE_NAME_LENGTH = 255;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    @Value("${aliyun.oss.endpoint}")
    private String endpoint;

    @Value("${aliyun.oss.bucket-name}")
    private String bucketName;

    @Value("${aliyun.oss.access-key-id:}")
    private String accessKeyId;

    @Value("${aliyun.oss.access-key-secret:}")
    private String accessKeySecret;

    /**
     * 上传活动封面，返回可直接访问的 URL。
     *
     * 文件名按日期加 UUID 生成，避免不同活动的图片互相覆盖。
     * 更换封面时不删除 OSS 上的旧文件，旧对象成为孤儿，可按需在控制台配置生命周期规则清理。
     *
     * @param file 前端上传的图片
     * @return 图片访问地址
     */
    public String uploadCover(MultipartFile file) {
        // 1. 密钥检查：没配时给出明确提示，不要把 OSS 底层报错抛给用户
        checkKey("上传封面", "图片服务未配置密钥，请联系管理员");

        // 2. 文件校验，项目没有引入 validation 依赖，校验统一手写
        if (file == null || file.isEmpty()) {
            throw new BusinessException("请选择要上传的图片");
        }
        if (file.getSize() > MAX_IMAGE_SIZE) {
            throw new BusinessException("图片不能超过 5MB");
        }
        String ext = resolveExt(file.getOriginalFilename(), ALLOWED_IMAGE_EXT);
        if (ext == null) {
            throw new BusinessException("仅支持 jpg、jpeg、png、webp 格式的图片");
        }

        // 3. 生成对象名并上传
        String objectName = "activity/cover/" + LocalDate.now().format(DATE_FMT) + "/"
                + uuid() + "." + ext;
        putObject(objectName, file, imageContentType(ext), "图片上传失败，请稍后重试");
        return publicUrl(objectName);
    }

    /**
     * 上传活动附件。
     *
     * 文件名保留原始名称用于页面展示和下载，OSS 对象名仍按日期加 UUID 生成，避免重名覆盖。
     * 附件与封面共用同一个公共读 bucket，链接本身可直接访问。
     *
     * @param file 前端上传的附件
     * @return 附件信息（原始文件名、访问地址、大小、扩展名）
     */
    public ActivityAttachmentVO uploadAttachment(MultipartFile file) {
        checkKey("上传附件", "附件服务未配置密钥，请联系管理员");

        if (file == null || file.isEmpty()) {
            throw new BusinessException("请选择要上传的附件");
        }
        String fileName = sanitizeFileName(file.getOriginalFilename());
        if (fileName == null) {
            throw new BusinessException("附件文件名不能为空");
        }
        if (fileName.length() > MAX_FILE_NAME_LENGTH) {
            throw new BusinessException("附件文件名不能超过 " + MAX_FILE_NAME_LENGTH + " 个字符");
        }
        if (file.getSize() > MAX_ATTACHMENT_SIZE) {
            throw new BusinessException("附件不能超过 10MB");
        }
        String ext = resolveExt(fileName, ALLOWED_ATTACHMENT_EXT);
        if (ext == null) {
            throw new BusinessException("仅支持 pdf、doc、docx、xls、xlsx、ppt、pptx、zip 格式的附件");
        }

        String objectName = "activity/attachment/" + LocalDate.now().format(DATE_FMT) + "/"
                + uuid() + "." + ext;
        putObject(objectName, file, attachmentContentType(ext), "附件上传失败，请稍后重试");

        ActivityAttachmentVO vo = new ActivityAttachmentVO();
        vo.setFileName(fileName);
        vo.setFileUrl(publicUrl(objectName));
        vo.setFileSize(file.getSize());
        vo.setFileExt(ext);
        return vo;
    }

    /**
     * 密钥检查：没配时给出明确提示，不要把 OSS 底层报错抛给用户。
     *
     * @param scene       日志里的场景说明
     * @param errorMessage 返回给用户的提示
     */
    private void checkKey(String scene, String errorMessage) {
        if (!StringUtils.hasText(accessKeyId) || !StringUtils.hasText(accessKeySecret)) {
            log.warn("OSS 密钥未配置，拒绝{}", scene);
            throw new BusinessException(errorMessage);
        }
    }

    /**
     * 上传对象到 OSS，异常统一转成业务异常。
     *
     * @param objectName  对象名
     * @param file        上传的文件
     * @param contentType MIME 类型
     * @param failMessage 上传失败时的提示
     */
    private void putObject(String objectName, MultipartFile file, String contentType, String failMessage) {
        OSS client = new OSSClientBuilder().build(endpoint, accessKeyId, accessKeySecret);
        try (InputStream in = file.getInputStream()) {
            ObjectMetadata metadata = new ObjectMetadata();
            metadata.setContentType(contentType);
            metadata.setContentLength(file.getSize());
            client.putObject(bucketName, objectName, in, metadata);
        } catch (IOException | OSSException | ClientException e) {
            log.error("上传文件到 OSS 失败，objectName={}", objectName, e);
            throw new BusinessException(failMessage);
        } finally {
            client.shutdown();
        }
    }

    /**
     * 去掉原始文件名里的路径部分，只保留文件名本身。
     *
     * 部分浏览器会带上完整本地路径，直接入库既难看又会超过列宽。
     *
     * @param originalName 原始文件名
     * @return 清理后的文件名，无效时返回 null
     */
    private String sanitizeFileName(String originalName) {
        if (!StringUtils.hasText(originalName)) {
            return null;
        }
        String name = originalName.replace('\\', '/');
        int slash = name.lastIndexOf('/');
        if (slash >= 0) {
            name = name.substring(slash + 1);
        }
        name = name.trim();
        return name.isEmpty() ? null : name;
    }

    /**
     * 从原始文件名取小写扩展名，不在白名单里返回 null。
     *
     * @param originalName 原始文件名
     * @param allowed       允许的扩展名集合
     * @return 扩展名
     */
    private String resolveExt(String originalName, Set<String> allowed) {
        if (!StringUtils.hasText(originalName)) {
            return null;
        }
        int dot = originalName.lastIndexOf('.');
        if (dot < 0 || dot == originalName.length() - 1) {
            return null;
        }
        String ext = originalName.substring(dot + 1).toLowerCase();
        return allowed.contains(ext) ? ext : null;
    }

    /**
     * 按扩展名设置封面的 Content-Type，让浏览器直接按图片渲染而不是下载。
     *
     * @param ext 扩展名
     * @return MIME 类型
     */
    private String imageContentType(String ext) {
        return switch (ext) {
            case "png" -> "image/png";
            case "webp" -> "image/webp";
            default -> "image/jpeg";
        };
    }

    /**
     * 按扩展名设置附件的 Content-Type，让浏览器能直接预览 PDF 或触发下载。
     *
     * @param ext 扩展名
     * @return MIME 类型
     */
    private String attachmentContentType(String ext) {
        return switch (ext) {
            case "pdf" -> "application/pdf";
            case "doc" -> "application/msword";
            case "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            case "xls" -> "application/vnd.ms-excel";
            case "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
            case "ppt" -> "application/vnd.ms-powerpoint";
            case "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation";
            default -> "application/zip";
        };
    }

    /**
     * 拼接公网访问地址。
     *
     * @param objectName 对象名
     * @return 访问地址
     */
    private String publicUrl(String objectName) {
        return "https://" + bucketName + "." + endpoint + "/" + objectName;
    }

    private String uuid() {
        return UUID.randomUUID().toString().replace("-", "");
    }
}
