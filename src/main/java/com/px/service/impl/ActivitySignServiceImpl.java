package com.px.service.impl;

import com.px.common.UserContext;
import com.px.dto.ActivitySignDTO;
import com.px.dto.ActivitySignQueryDTO;
import com.px.entity.Activity;
import com.px.entity.ActivitySign;
import com.px.entity.User;
import com.px.exception.BusinessException;
import com.px.mapper.ActivityMapper;
import com.px.mapper.ActivitySignMapper;
import com.px.service.ActivityCacheService;
import com.px.service.ActivitySignService;
import com.px.vo.ActivitySignVO;
import com.px.vo.PageVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ActivitySignServiceImpl implements ActivitySignService {

    /** 活动被删除后关联不到标题时的兜底文案 */
    private static final String ACTIVITY_DELETED_TITLE = "活动已删除";

    private final ActivitySignMapper activitySignMapper;

    private final ActivityMapper activityMapper;

    private final ActivityCacheService activityCacheService;

    /**
     * 活动报名。
     *
     * 关键点：先用 SELECT ... FOR UPDATE 锁住活动行再做校验，同一个活动的并发报名会排队，
     * 因此"查人数"和"插入记录"之间不会插进别人的报名，避免超卖。
     *
     * @param activitySignDTO 报名入参
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void signActivity(ActivitySignDTO activitySignDTO) {
        // 1. 参数校验
        if (activitySignDTO == null || activitySignDTO.getActivityId() == null) {
            throw new BusinessException("活动ID不能为空");
        }
        Long userId = currentUserId();

        // 2. 锁住活动行（事务提交后才释放），活动不存在或已删除时直接返回 null
        Activity activity = activityMapper.selectByIdForUpdate(activitySignDTO.getActivityId());
        if (activity == null) {
            throw new BusinessException("活动不存在");
        }

        // 3. 状态与报名时间窗口
        checkActivityStatus(activity);
        checkSignTime(activity);

        // 4. 重复报名校验：查该用户对这个活动的记录
        ActivitySign exist = activitySignMapper.selectByActivityAndUser(activity.getId(), userId);
        if (exist != null && ActivitySign.STATUS_SIGNED.equals(exist.getSignStatus())) {
            throw new BusinessException("请勿重复报名");
        }

        // 5. 名额校验：此时活动行被锁，人数不会在读到之后又被别人改大
        checkQuota(activity);

        // 6. 落库：有取消过的记录就复用，否则新增
        LocalDateTime now = LocalDateTime.now();
        if (exist != null) {
            activitySignMapper.updateToSigned(exist.getId(), now);
            // 报名人数变了，详情缓存里的剩余名额要失效
            activityCacheService.evictAfterCommit(activity.getId());
            return;
        }
        ActivitySign sign = new ActivitySign();
        sign.setActivityId(activity.getId());
        sign.setUserId(userId);
        sign.setSignStatus(ActivitySign.STATUS_SIGNED);
        sign.setSignTime(now);
        sign.setCreateTime(now);
        sign.setUpdateTime(now);
        sign.setIsDeleted(ActivitySign.IS_DELETED_NO);
        try {
            activitySignMapper.insert(sign);
        } catch (DuplicateKeyException e) {
            // 唯一索引 uk_activity_user_valid 兜底：极端并发下仍当作重复报名处理
            log.warn("重复报名被唯一索引拦下，activityId={}, userId={}", activity.getId(), userId);
            throw new BusinessException("请勿重复报名");
        }
        // 事务提交后清缓存，保证详情页的已报名人数能及时刷新
        activityCacheService.evictAfterCommit(activity.getId());
    }

    /**
     * 取消报名。
     *
     * 活动已被删除时跳过时间窗口校验，保证学生仍然能取消自己的报名。
     *
     * @param signId 报名记录 ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelSign(Long signId) {
        if (signId == null) {
            throw new BusinessException("报名ID不能为空");
        }
        Long userId = currentUserId();

        // 1. 记录存在 + 归属校验，别人的记录一律按不存在处理
        ActivitySign sign = activitySignMapper.selectById(signId);
        if (sign == null || !sign.getUserId().equals(userId)) {
            throw new BusinessException("报名记录不存在");
        }
        if (ActivitySign.STATUS_CANCELED.equals(sign.getSignStatus())) {
            throw new BusinessException("该报名已取消");
        }

        // 2. 报名结束后不允许取消；活动被删则不校验，否则学生就取消不了了
        Activity activity = activityMapper.selectById(sign.getActivityId());
        if (activity != null && activity.getSignEndTime().isBefore(LocalDateTime.now())) {
            throw new BusinessException("报名已结束，无法取消报名");
        }

        // 3. 条件更新，影响 0 行说明刚好被取消过
        if (activitySignMapper.updateToCanceled(signId, LocalDateTime.now()) == 0) {
            throw new BusinessException("该报名已取消");
        }

        // 4. 已报名人数减少，详情缓存失效
        activityCacheService.evictAfterCommit(sign.getActivityId());
    }

    /**
     * 我的报名记录。
     *
     * @param query 查询条件
     * @return 分页结果
     */
    @Override
    public PageVO<ActivitySignVO> pageMySign(ActivitySignQueryDTO query) {
        ActivitySignQueryDTO condition = (query == null) ? new ActivitySignQueryDTO() : query;
        // 只能查自己的
        condition.setUserId(currentUserId());
        return doPage(condition);
    }

    /**
     * 某个活动的报名名单。
     *
     * @param query 查询条件
     * @return 分页结果
     */
    @Override
    public PageVO<ActivitySignVO> pageActivitySign(ActivitySignQueryDTO query) {
        if (query == null || query.getActivityId() == null) {
            throw new BusinessException("活动ID不能为空");
        }
        Activity activity = activityMapper.selectById(query.getActivityId());
        if (activity == null) {
            throw new BusinessException("活动不存在");
        }
        // 只有该活动的发布者本人和管理员能看名单
        boolean isAdmin = User.ROLE_ADMIN.equals(UserContext.getRole());
        if (!isAdmin && !activity.getPublisherId().equals(currentUserId())) {
            throw new BusinessException("无权限执行该操作");
        }
        // 名单默认只看已报名的，取消的不出现在名单里
        if (query.getSignStatus() == null) {
            query.setSignStatus(ActivitySign.STATUS_SIGNED);
        }
        return doPage(query);
    }

    /**
     * 校验活动状态是否允许报名。
     *
     * @param activity 活动
     */
    private void checkActivityStatus(Activity activity) {
        if (!Activity.STATUS_PUBLISHED.equals(activity.getActivityStatus())) {
            throw new BusinessException("活动已下架，无法报名");
        }
    }

    /**
     * 校验当前是否在报名时间窗口内。
     *
     * @param activity 活动
     */
    private void checkSignTime(Activity activity) {
        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(activity.getSignStartTime())) {
            throw new BusinessException("报名尚未开始");
        }
        if (now.isAfter(activity.getSignEndTime())) {
            throw new BusinessException("报名已结束");
        }
    }

    /**
     * 校验名额是否已满。
     *
     * @param activity 活动
     */
    private void checkQuota(Activity activity) {
        int signedCount = activitySignMapper.countSignedByActivityId(activity.getId());
        if (signedCount >= activity.getTotalQuota()) {
            throw new BusinessException("活动名额已满");
        }
    }

    /**
     * 分页查询的公共逻辑。
     *
     * @param condition 查询条件
     * @return 分页结果
     */
    private PageVO<ActivitySignVO> doPage(ActivitySignQueryDTO condition) {
        long total = activitySignMapper.countByCondition(condition);
        if (total == 0) {
            return PageVO.of(Collections.emptyList(), 0, condition);
        }
        List<ActivitySignVO> list = activitySignMapper.selectByCondition(condition,
                condition.getOffset(), condition.resolvePageSize());
        list.forEach(this::fillSignFields);
        return PageVO.of(list, total, condition);
    }

    /**
     * 补算 VO 里的展示字段。
     *
     * @param vo 报名记录 VO
     */
    private void fillSignFields(ActivitySignVO vo) {
        vo.setSignStatusDesc(ActivitySign.signStatusDesc(vo.getSignStatus()));
        // 活动被逻辑删除后 LEFT JOIN 不到标题，兜底文案避免前端显示空白
        if (!StringUtils.hasText(vo.getActivityTitle())) {
            vo.setActivityTitle(ACTIVITY_DELETED_TITLE);
        }
    }

    /**
     * 取当前登录用户 ID
     *
     * @return 用户 ID
     */
    private Long currentUserId() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BusinessException("未登录或登录已失效，请先登录");
        }
        return userId;
    }
}
