package com.px.service;

import com.aliyun.oss.ClientException;
import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;
import com.aliyun.oss.OSSException;
import com.aliyun.oss.model.ObjectMetadata;
import com.px.exception.BusinessException;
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
 * 活动封面图片上传。
 *
 * 采用后端中转：前端把文件交给本服务，服务端校验后再传到阿里云 OSS。
 * 密钥不会下发到浏览器，也能复用登录拦截器和角色注解做权限控制。
 *
 * bucket 需要设置为公共读、私有写，否则返回的地址在页面里会 403。
 * 封面上传属于低频操作，每次请求新建一个客户端并在 finally 中释放，
 * 省去单例 Bean 的容器生命周期管理，这点开销可以接受。
 */
@Slf4j
@Service
public class OssService {

    /** 允许的图片扩展名 */
    private static final Set<String> ALLOWED_EXT = Set.of("jpg", "jpeg", "png", "webp");

    /** 单文件大小上限 5MB，与 spring.servlet.multipart.max-file-size 保持一致 */
    private static final long MAX_SIZE = 5 * 1024 * 1024L;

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
        if (!StringUtils.hasText(accessKeyId) || !StringUtils.hasText(accessKeySecret)) {
            log.warn("OSS 密钥未配置，拒绝上传封面");
            throw new BusinessException("图片服务未配置密钥，请联系管理员");
        }

        // 2. 文件校验，项目没有引入 validation 依赖，校验统一手写
        if (file == null || file.isEmpty()) {
            throw new BusinessException("请选择要上传的图片");
        }
        if (file.getSize() > MAX_SIZE) {
            throw new BusinessException("图片不能超过 5MB");
        }
        String ext = resolveExt(file.getOriginalFilename());
        if (ext == null) {
            throw new BusinessException("仅支持 jpg、jpeg、png、webp 格式的图片");
        }

        // 3. 生成对象名并上传
        String objectName = "activity/cover/" + LocalDate.now().format(DATE_FMT) + "/"
                + UUID.randomUUID().toString().replace("-", "") + "." + ext;
        OSS client = new OSSClientBuilder().build(endpoint, accessKeyId, accessKeySecret);
        try (InputStream in = file.getInputStream()) {
            ObjectMetadata metadata = new ObjectMetadata();
            metadata.setContentType(contentType(ext));
            metadata.setContentLength(file.getSize());
            client.putObject(bucketName, objectName, in, metadata);
        } catch (IOException | OSSException | ClientException e) {
            log.error("封面上传失败，objectName={}", objectName, e);
            throw new BusinessException("图片上传失败，请稍后重试");
        } finally {
            client.shutdown();
        }

        return "https://" + bucketName + "." + endpoint + "/" + objectName;
    }

    /**
     * 从原始文件名取小写扩展名，不在白名单里返回 null。
     *
     * @param originalName 原始文件名
     * @return 扩展名
     */
    private String resolveExt(String originalName) {
        if (!StringUtils.hasText(originalName)) {
            return null;
        }
        int dot = originalName.lastIndexOf('.');
        if (dot < 0 || dot == originalName.length() - 1) {
            return null;
        }
        String ext = originalName.substring(dot + 1).toLowerCase();
        return ALLOWED_EXT.contains(ext) ? ext : null;
    }

    /**
     * 按扩展名设置 Content-Type，让浏览器直接按图片渲染而不是下载。
     *
     * @param ext 扩展名
     * @return MIME 类型
     */
    private String contentType(String ext) {
        return switch (ext) {
            case "png" -> "image/png";
            case "webp" -> "image/webp";
            default -> "image/jpeg";
        };
    }
}
