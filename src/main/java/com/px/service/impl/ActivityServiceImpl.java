package com.px.service.impl;

import com.px.common.UserContext;
import com.px.dto.ActivityAttachmentDTO;
import com.px.dto.ActivityQueryDTO;
import com.px.dto.ActivitySaveDTO;
import com.px.entity.Activity;
import com.px.entity.ActivityAttachment;
import com.px.entity.User;
import com.px.exception.BusinessException;
import com.px.mapper.ActivityAttachmentMapper;
import com.px.mapper.ActivityMapper;
import com.px.mapper.ActivitySignMapper;
import com.px.service.ActivityCacheService;
import com.px.service.ActivityService;
import com.px.vo.ActivityAttachmentVO;
import com.px.vo.ActivityDetailVO;
import com.px.vo.ActivityMineStatsVO;
import com.px.vo.ActivityVO;
import com.px.vo.PageVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class ActivityServiceImpl implements ActivityService {

    /** 标题最大长度 */
    private static final int TITLE_MAX_LENGTH = 100;

    /** 单个活动最多附件数 */
    private static final int ATTACHMENT_MAX_COUNT = 3;

    /** 单个附件大小上限 10MB，与 OssService 保持一致 */
    private static final long ATTACHMENT_MAX_SIZE = 10 * 1024 * 1024L;

    /** 附件扩展名白名单 */
    private static final Set<String> ATTACHMENT_ALLOWED_EXT =
            Set.of("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "zip");

    private final ActivityMapper activityMapper;

    private final ActivitySignMapper activitySignMapper;

    private final ActivityAttachmentMapper activityAttachmentMapper;

    private final ActivityCacheService activityCacheService;

    /** OSS bucket 名称，用于校验附件地址确实来自本系统上传的文件 */
    @Value("${aliyun.oss.bucket-name}")
    private String ossBucketName;

    /** OSS endpoint，用于拼接附件地址前缀 */
    @Value("${aliyun.oss.endpoint}")
    private String ossEndpoint;

    /**
     * 发布活动。
     * @param activitySaveDTO 活动信息
     * @return 新建活动的 ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long publishActivity(ActivitySaveDTO activitySaveDTO) {
        // 1. 参数校验
        validateSaveDTO(activitySaveDTO);

        // 2. DTO 转实体
        Activity activity = new Activity();
        BeanUtils.copyProperties(activitySaveDTO, activity);
        // 发布就是新增，前端误传了 id 也不能影响主键生成
        activity.setId(null);
        activity.setPublisherId(UserContext.getUserId());
        activity.setActivityStatus(Activity.STATUS_DRAFT);
        activity.setCreateTime(LocalDateTime.now());
        activity.setUpdateTime(LocalDateTime.now());
        activity.setIsDeleted(Activity.IS_DELETED_NO);

        // 3. 入库，主键会回填到 activity.id
        activityMapper.insert(activity);
        // 4. 附件和活动在同一个事务里落库，任何一个失败整体回滚
        saveAttachments(activity.getId(), activitySaveDTO.getAttachments(), activity.getCreateTime());
        // 新活动的主键可能是别人之前查过的"不存在的活动"，清掉空值占位符
        activityCacheService.evictAfterCommit(activity.getId());
        return activity.getId();
    }

    /**
     * 发布 / 修改活动的参数校验。
     *
     * 项目没有引入 validation 依赖，校验统一手写在 Service 层。
     *
     * @param dto 活动入参
     */
    private void validateSaveDTO(ActivitySaveDTO dto) {
        if (dto == null) {
            throw new BusinessException("活动信息不能为空");
        }

        String title = dto.getTitle() == null ? "" : dto.getTitle().trim();
        if (!StringUtils.hasText(title)) {
            throw new BusinessException("活动标题不能为空");
        }
        if (title.length() > TITLE_MAX_LENGTH) {
            throw new BusinessException("活动标题不能超过 " + TITLE_MAX_LENGTH + " 个字符");
        }
        dto.setTitle(title);

        if (dto.getTotalQuota() == null) {
            throw new BusinessException("活动名额不能为空");
        }
        if (dto.getTotalQuota() < 1) {
            throw new BusinessException("活动名额必须大于 0");
        }

        if (dto.getSignStartTime() == null || dto.getSignEndTime() == null) {
            throw new BusinessException("报名时间不能为空");
        }
        if (!dto.getSignEndTime().isAfter(dto.getSignStartTime())) {
            throw new BusinessException("报名结束时间必须晚于开始时间");
        }

        validateAttachments(dto);
    }

    /**
     * 校验并规整活动附件列表。
     *
     * 数量、格式、大小和地址前缀都在这里把关，防止把任意外部链接塞进活动详情。
     * 扩展名以地址后缀为准，不采用前端传入的 fileExt。
     *
     * @param dto 活动入参
     */
    private void validateAttachments(ActivitySaveDTO dto) {
        List<ActivityAttachmentDTO> list = dto.getAttachments();
        if (list == null || list.isEmpty()) {
            dto.setAttachments(Collections.emptyList());
            return;
        }
        if (list.size() > ATTACHMENT_MAX_COUNT) {
            throw new BusinessException("活动附件最多 " + ATTACHMENT_MAX_COUNT + " 个");
        }
        String urlPrefix = "https://" + ossBucketName + "." + ossEndpoint + "/activity/attachment/";
        for (ActivityAttachmentDTO item : list) {
            if (item == null) {
                throw new BusinessException("附件信息不能为空");
            }
            String fileName = item.getFileName() == null ? "" : item.getFileName().trim();
            if (!StringUtils.hasText(fileName)) {
                throw new BusinessException("附件文件名不能为空");
            }
            if (fileName.length() > 255) {
                throw new BusinessException("附件文件名不能超过 255 个字符");
            }
            String fileUrl = item.getFileUrl() == null ? "" : item.getFileUrl().trim();
            if (!StringUtils.hasText(fileUrl)) {
                throw new BusinessException("附件地址不能为空");
            }
            if (fileUrl.length() > 512) {
                throw new BusinessException("附件地址过长");
            }
            if (!fileUrl.startsWith(urlPrefix)) {
                throw new BusinessException("附件地址不合法，请重新上传附件");
            }
            int dot = fileUrl.lastIndexOf('.');
            String ext = dot > 0 ? fileUrl.substring(dot + 1).toLowerCase() : "";
            if (!ATTACHMENT_ALLOWED_EXT.contains(ext)) {
                throw new BusinessException("附件格式不支持，仅支持 pdf、doc、docx、xls、xlsx、ppt、pptx、zip");
            }
            Long fileSize = item.getFileSize();
            if (fileSize == null || fileSize <= 0) {
                throw new BusinessException("附件大小不合法");
            }
            if (fileSize > ATTACHMENT_MAX_SIZE) {
                throw new BusinessException("附件不能超过 10MB");
            }
            item.setFileName(fileName);
            item.setFileUrl(fileUrl);
            item.setFileExt(ext);
        }
    }

    /**
     * 写入活动附件记录。
     *
     * 调用方负责先把旧记录逻辑删除，这里只负责插入新的。
     *
     * @param activityId  活动 ID
     * @param attachments 附件列表
     * @param now         当前时间
     */
    private void saveAttachments(Long activityId, List<ActivityAttachmentDTO> attachments, LocalDateTime now) {
        if (attachments == null || attachments.isEmpty()) {
            return;
        }
        for (ActivityAttachmentDTO item : attachments) {
            ActivityAttachment entity = new ActivityAttachment();
            entity.setActivityId(activityId);
            entity.setFileName(item.getFileName());
            entity.setFileUrl(item.getFileUrl());
            entity.setFileSize(item.getFileSize());
            entity.setFileExt(item.getFileExt());
            entity.setCreateTime(now);
            entity.setUpdateTime(now);
            entity.setIsDeleted(Activity.IS_DELETED_NO);
            activityAttachmentMapper.insert(entity);
        }
    }

    /**
     * 修改活动。
     *
     * 允许修改的前提是活动存在、归属合法（本人或管理员）、且未下架；
     * 已有人报名时名额不能调小，否则会出现在线报名人数超过名额的情况。
     *
     * @param activitySaveDTO 活动信息
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateActivity(ActivitySaveDTO activitySaveDTO) {
        // 1. id 必填 + 字段校验，校验规则和发布共用一套
        if (activitySaveDTO == null || activitySaveDTO.getId() == null) {
            throw new BusinessException("活动ID不能为空");
        }
        validateSaveDTO(activitySaveDTO);

        // 2. 查库：确认活动存在，并校验当前用户有没有权限改
        Activity current = checkOwnership(activitySaveDTO.getId());

        // 3. 已下架的活动不允许修改
        if (Activity.STATUS_OFFLINE.equals(current.getActivityStatus())) {
            throw new BusinessException("活动已下架，无法修改");
        }

        // 4. 名额只能调大不能调小到低于已报名人数
        int signedCount = activitySignMapper.countSignedByActivityId(current.getId());
        if (activitySaveDTO.getTotalQuota() < signedCount) {
            throw new BusinessException("修改后的名额不能小于已报名人数");
        }

        // 5. 更新业务字段
        LocalDateTime now = LocalDateTime.now();
        Activity update = new Activity();
        BeanUtils.copyProperties(activitySaveDTO, update);
        update.setUpdateTime(now);
        if (activityMapper.updateById(update) == 0) {
            // 查完之后活动被别人下架或删除了，条件更新会命中 0 行
            throw new BusinessException("活动状态已变更，请刷新后重试");
        }

        // 6. 附件全量覆盖：旧的逻辑删除，新的重新插入
        activityAttachmentMapper.deleteByActivityId(activitySaveDTO.getId(), now);
        saveAttachments(activitySaveDTO.getId(), activitySaveDTO.getAttachments(), now);

        // 7. 事务提交后删缓存，下次查询重新回源
        activityCacheService.evictAfterCommit(activitySaveDTO.getId());
    }

    /**
     * 活动上架 / 下架。
     *
     * 状态机：草稿(0) → 上架(1) → 下架(2) → 上架(1)。
     * 目标状态与当前状态相同时直接返回成功，所以重复点击"上架"不会报错。
     *
     * @param activityId     活动 ID
     * @param activityStatus 目标状态：1 上架，2 下架
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateActivityStatus(Long activityId, Integer activityStatus) {
        // 1. 参数校验
        if (activityId == null) {
            throw new BusinessException("活动ID不能为空");
        }
        if (activityStatus == null) {
            throw new BusinessException("活动状态不能为空");
        }
        if (!Activity.STATUS_PUBLISHED.equals(activityStatus)
                && !Activity.STATUS_OFFLINE.equals(activityStatus)) {
            throw new BusinessException("活动状态只能是 1（上架）或 2（下架）");
        }

        // 2. 查库 + 归属校验
        Activity current = checkOwnership(activityId);
        Integer fromStatus = current.getActivityStatus();

        // 3. 目标状态与当前一致，直接返回，保证接口幂等
        if (activityStatus.equals(fromStatus)) {
            return;
        }

        // 4. 方向相关的业务校验
        if (Activity.STATUS_PUBLISHED.equals(activityStatus)) {
            // 上架：报名已经结束的活动挂上去也没人能看到，直接拦住
            if (current.getSignEndTime().isBefore(LocalDateTime.now())) {
                throw new BusinessException("报名已结束，无法上架");
            }
        } else if (Activity.STATUS_DRAFT.equals(fromStatus)) {
            // 下架：草稿本来就没上架，先上架再下架没有意义
            throw new BusinessException("草稿活动无需下架，请先上架");
        }

        // 5. 带原状态的条件更新，防止并发下互相覆盖
        if (activityMapper.updateStatus(activityId, fromStatus, activityStatus, LocalDateTime.now()) == 0) {
            throw new BusinessException("活动状态已变更，请刷新后重试");
        }

        // 6. 状态变了，缓存里的可见性判断也要跟着失效
        activityCacheService.evictAfterCommit(activityId);
    }

    /**
     * 删除活动（逻辑删除）。
     *
     * 已有有效报名的活动不允许删除：学生的报名记录会保留，但活动本身还可以查到才说得通，
     *
     * @param activityId 活动 ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteActivity(Long activityId) {
        if (activityId == null) {
            throw new BusinessException("活动ID不能为空");
        }
        // 1. 存在性 + 归属校验
        checkOwnership(activityId);

        // 2. 有有效报名就不允许删
        if (activitySignMapper.countSignedByActivityId(activityId) > 0) {
            throw new BusinessException("该活动已有用户报名，无法删除");
        }

        // 3. 逻辑删除，影响 0 行说明刚好被别人删掉了
        if (activityMapper.deleteById(activityId, LocalDateTime.now()) == 0) {
            throw new BusinessException("活动不存在或已被删除");
        }

        // 4. 事务提交后删缓存，避免详情页还能看到已删除的活动
        activityCacheService.evictAfterCommit(activityId);
    }

    /**
     * 活动分页列表。
     *
     * @param query 查询条件
     * @return 分页结果
     */
    @Override
    public PageVO<ActivityVO> pageActivity(ActivityQueryDTO query) {
        return doPage(query, isAdmin());
    }

    /**
     * 我发布的活动，分页。
     *
     * 强制用当前登录用户覆盖 publisherId，同时跳过可见性限制，
     * 这样发布者能看到自己草稿和已下架的活动。
     *
     * @param query 查询条件
     * @return 分页结果
     */
    @Override
    public PageVO<ActivityVO> pageMyActivity(ActivityQueryDTO query) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BusinessException("未登录或登录已失效，请先登录");
        }
        ActivityQueryDTO condition = (query == null) ? new ActivityQueryDTO() : query;
        // 前端传的 publisherId 一律忽略，只能查自己的
        condition.setPublisherId(userId);
        return doPage(condition, true);
    }

    /**
     * 我的活动统计。
     *
     * 四个数字按当前登录用户实时聚合；只在「我的活动」页出现，频次低不做缓存。
     *
     * @return 统计结果
     */
    @Override
    public ActivityMineStatsVO getMineStats() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BusinessException("未登录或登录已失效，请先登录");
        }
        ActivityMineStatsVO stats = new ActivityMineStatsVO();
        stats.setOngoingCount(activityMapper.countByPublisherAndStatus(userId, Activity.STATUS_PUBLISHED));
        stats.setDraftCount(activityMapper.countByPublisherAndStatus(userId, Activity.STATUS_DRAFT));
        stats.setOfflineCount(activityMapper.countByPublisherAndStatus(userId, Activity.STATUS_OFFLINE));
        stats.setTotalSigns(activityMapper.countValidSignsByPublisher(userId));
        return stats;
    }

    /**
     * 活动详情。
     *
     * 读路径是 Cache Aside：先查 Redis，未命中再查数据库并回填缓存。
     * 缓存里只放数据库快照，"当前用户是否已报名"和"是否在报名时间内"每次重新计算，
     * 不能把这两个字段缓存起来，否则会串用户、并且时间窗口也会被冻在写入缓存的那一刻。
     *
     * 非上架活动对无关人员按"活动不存在"处理，不暴露草稿活动的存在性。
     *
     * @param activityId 活动 ID
     * @return 详情
     */
    @Override
    public ActivityDetailVO getActivityDetail(Long activityId) {
        if (activityId == null) {
            throw new BusinessException("活动ID不能为空");
        }

        ActivityDetailVO detail = loadDetail(activityId);

        Long viewerId = UserContext.getUserId();
        // 草稿和下架活动只有发布者本人和管理员能看
        if (!Activity.STATUS_PUBLISHED.equals(detail.getActivityStatus())) {
            boolean isOwner = viewerId != null && viewerId.equals(detail.getPublisherId());
            if (!isAdmin() && !isOwner) {
                throw new BusinessException("活动不存在");
            }
        }

        fillComputedFields(detail);

        // 未登录时 signed 固定 false
        detail.setSigned(viewerId != null
                && activitySignMapper.countSignedByUser(activityId, viewerId) > 0);

        // 能不能报名由后端算，避免前端时钟不准
        LocalDateTime now = LocalDateTime.now();
        detail.setSignTimeAvailable(Activity.STATUS_PUBLISHED.equals(detail.getActivityStatus())
                && !now.isBefore(detail.getSignStartTime())
                && !now.isAfter(detail.getSignEndTime()));

        return detail;
    }

    /**
     * 取活动详情：先查缓存，未命中（或缓存不可用）再查数据库。
     *
     * 查不到时往缓存写一个短过期的空值占位符，同一个不存在的 ID 短期内不会再打到数据库。
     *
     * @param activityId 活动 ID
     * @return 数据库快照（不含与登录用户相关、与当前时间相关的字段）
     */
    private ActivityDetailVO loadDetail(Long activityId) {
        ActivityCacheService.CacheResult cached = activityCacheService.getDetail(activityId);
        if (cached.status() == ActivityCacheService.CacheStatus.HIT) {
            return cached.detail();
        }
        if (cached.status() == ActivityCacheService.CacheStatus.NULL_HIT) {
            throw new BusinessException("活动不存在");
        }

        ActivityDetailVO detail = activityMapper.selectDetailById(activityId);
        if (detail == null) {
            activityCacheService.putNull(activityId);
            throw new BusinessException("活动不存在");
        }

        // 附件列表属于活动静态快照，和详情一起写入缓存
        List<ActivityAttachmentVO> attachments = activityAttachmentMapper.selectByActivityId(activityId);
        detail.setAttachments(attachments == null ? Collections.emptyList() : attachments);

        // 剩余名额、状态描述只由快照字段决定，可以先算好再缓存
        fillComputedFields(detail);
        ActivityDetailVO snapshot = new ActivityDetailVO();
        BeanUtils.copyProperties(detail, snapshot);
        // 这两个字段跟着登录用户和当前时间走，绝对不能进缓存
        snapshot.setSigned(null);
        snapshot.setSignTimeAvailable(null);
        activityCacheService.putDetail(snapshot);

        return detail;
    }

    /**
     * 分页查询的公共逻辑：条件清洗 → 统计 → 查列表 → 补算字段。
     *
     * @param query   查询条件
     * @param viewAll 是否跳过可见性限制
     * @return 分页结果
     */
    private PageVO<ActivityVO> doPage(ActivityQueryDTO query, boolean viewAll) {
        ActivityQueryDTO condition = (query == null) ? new ActivityQueryDTO() : query;
        // 关键字去空格，全空白置空，避免 like '%%' 全表扫描
        condition.setKeyword(StringUtils.hasText(condition.getKeyword())
                ? condition.getKeyword().trim()
                : null);

        Long viewerId = UserContext.getUserId();
        long total = activityMapper.countByCondition(condition, viewerId, viewAll);
        if (total == 0) {
            return PageVO.of(Collections.emptyList(), 0, condition);
        }

        List<ActivityVO> list = activityMapper.selectByCondition(condition, viewerId, viewAll,
                condition.getOffset(), condition.resolvePageSize());
        list.forEach(this::fillComputedFields);
        return PageVO.of(list, total, condition);
    }

    /**
     * 补算 SQL 里不便算的展示字段：剩余名额和状态中文名。
     *
     * @param vo 活动 VO
     */
    private void fillComputedFields(ActivityVO vo) {
        int signedCount = vo.getSignedCount() == null ? 0 : vo.getSignedCount();
        int totalQuota = vo.getTotalQuota() == null ? 0 : vo.getTotalQuota();
        // 剩余名额最小为 0，历史数据名额被调小过也不会出现负数
        vo.setRemainingQuota(Math.max(0, totalQuota - signedCount));
        vo.setActivityStatusDesc(Activity.statusDesc(vo.getActivityStatus()));
    }

    /**
     * 当前登录用户是不是管理员。
     *
     * @return true 表示管理员
     */
    private boolean isAdmin() {
        return User.ROLE_ADMIN.equals(UserContext.getRole());
    }

    /**
     * 查询活动并校验操作权限。
     *
     * 管理员可以操作任意活动，发布者只能操作自己发布的
     * 修改、上下架、删除、查看报名名单都要先过这个方法。
     * @param activityId 活动 ID
     * @return 数据库中的活动（含原状态，供调用方做业务判断）
     */
    private Activity checkOwnership(Long activityId) {
        Activity activity = activityMapper.selectById(activityId);
        if (activity == null) {
            throw new BusinessException("活动不存在");
        }
        if (!isAdmin() && !activity.getPublisherId().equals(UserContext.getUserId())) {
            throw new BusinessException("无权限执行该操作");
        }
        return activity;
    }
}