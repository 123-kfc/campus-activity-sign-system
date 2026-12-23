package com.px.service;

import com.px.dto.ActivityQueryDTO;
import com.px.dto.ActivitySaveDTO;
import com.px.exception.BusinessException;
import com.px.vo.ActivityDetailVO;
import com.px.vo.ActivityMineStatsVO;
import com.px.vo.ActivityVO;
import com.px.vo.PageVO;

public interface ActivityService {

    /**
     * 发布活动，新活动默认是草稿状态。
     *
     * @param activitySaveDTO 活动信息
     * @return 新建活动的 ID
     * @throws BusinessException 参数不合法
     */
    Long publishActivity(ActivitySaveDTO activitySaveDTO);

    /**
     * 修改活动。
     *
     * 前提：活动存在、操作人是发布者本人或管理员、且活动未下架。
     * 已有人报名时，修改后的名额不能小于已报名人数。
     *
     * @param activitySaveDTO 活动信息，id 必填
     * @throws BusinessException 活动不存在、无权限、已下架、名额小于已报名人数
     */
    void updateActivity(ActivitySaveDTO activitySaveDTO);

    /**
     * 活动上架 / 下架。
     *
     * 只能设置成 1（上架）或 2（下架）；上架前校验报名是否已结束。
     * 目标状态与当前状态相同时直接返回成功，符合 PUT 的幂等语义。
     *
     * @param activityId     活动 ID
     * @param activityStatus 目标状态：1 上架，2 下架
     * @throws BusinessException 活动不存在、无权限、状态值非法、报名已结束、草稿不能直接下架
     */
    void updateActivityStatus(Long activityId, Integer activityStatus);

    /**
     * 删除活动（逻辑删除）。
     *
     * 已有有效报名记录的活动不允许删除，避免学生报过名的活动凭空消失。
     * 报名记录本身保留，活动通过 is_deleted 标记为已删除。
     *
     * @param activityId 活动 ID
     * @throws BusinessException 活动不存在、无权限、已有用户报名
     */
    void deleteActivity(Long activityId);

    /**
     * 活动分页列表，公开接口。
     *
     * 可见性：管理员看全部，登录用户看上架活动 + 自己发布的，未登录只能看上架活动。
     *
     * @param query 查询条件
     * @return 分页结果
     */
    PageVO<ActivityVO> pageActivity(ActivityQueryDTO query);

    /**
     * 活动详情，公开接口。
     *
     * 非上架活动（草稿 / 下架）只有发布者本人和管理员能看到，其他人一律按"活动不存在"处理。
     *
     * @param activityId 活动 ID
     * @return 详情，登录后额外返回是否已报名
     * @throws BusinessException 活动不存在或不可见
     */
    ActivityDetailVO getActivityDetail(Long activityId);

    /**
     * 我发布的活动，分页。
     *
     * 发布者 ID 由后端取当前登录用户，前端传了也会被覆盖，所以能看到自己的全部状态。
     *
     * @param query 查询条件
     * @return 分页结果
     */
    PageVO<ActivityVO> pageMyActivity(ActivityQueryDTO query);

    /**
     * 我的活动统计。
     *
     * 返回进行中 / 草稿 / 下架场次与全部活动的累计报名人次，供「我的活动」页统计卡展示。
     * 数字按当前登录用户实时聚合，频次低不做缓存。
     *
     * @return 统计结果
     */
    ActivityMineStatsVO getMineStats();
}
