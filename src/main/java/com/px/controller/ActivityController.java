package com.px.controller;

import com.px.annotation.PublicApi;
import com.px.annotation.RateLimit;
import com.px.annotation.RequireRole;
import com.px.common.Result;
import com.px.common.UserContext;
import com.px.dto.ActivityQueryDTO;
import com.px.dto.ActivitySaveDTO;
import com.px.entity.User;
import com.px.service.ActivityService;
import com.px.service.OssService;
import com.px.vo.ActivityAttachmentVO;
import com.px.vo.ActivityDetailVO;
import com.px.vo.ActivityMineStatsVO;
import com.px.vo.ActivityVO;
import com.px.vo.PageVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/**
 * 活动管理
 */
@RestController
@RequestMapping("/api/activity")
@Slf4j
@RequiredArgsConstructor
public class ActivityController {

    private final ActivityService activityService;

    private final OssService ossService;

    /**
     * 上传活动封面图。
     *
     * 只有发布者和管理员能上传，返回图片地址；前端拿到地址后放进活动表单的 coverUrl 一起提交。
     * 单独开一个上传接口而不是让活动表单直接带文件，是为了不改动现有的 JSON 提交链路，
     * 也方便在表单里先预览再决定要不要保存。
     *
     * @param file 图片文件
     * @return 图片访问地址
     */
    @RequireRole({User.ROLE_PUBLISHER, User.ROLE_ADMIN})
    @RateLimit(permits = 10, seconds = 60)
    @PostMapping("/cover")
    public Result<String> uploadCover(@RequestParam("file") MultipartFile file) {
        log.info("上传活动封面，operatorId={}，size={}", UserContext.getUserId(), file.getSize());
        return Result.success(ossService.uploadCover(file));
    }

    /**
     * 上传活动附件。
     *
     * 只有发布者和管理员能上传，返回附件元信息；前端把返回的文件名、地址、大小
     * 放进活动表单的 attachments 列表一起提交。附件列表最多 3 个，单个不超过 10MB，
     * 支持 pdf / doc / docx / xls / xlsx / ppt / pptx / zip。
     *
     * @param file 附件文件
     * @return 附件信息
     */
    @RequireRole({User.ROLE_PUBLISHER, User.ROLE_ADMIN})
    @RateLimit(permits = 10, seconds = 60)
    @PostMapping("/attachment")
    public Result<ActivityAttachmentVO> uploadAttachment(@RequestParam("file") MultipartFile file) {
        log.info("上传活动附件，operatorId={}，size={}", UserContext.getUserId(), file.getSize());
        return Result.success(ossService.uploadAttachment(file));
    }

    /**
     * 发布活动，新活动默认是草稿
     *
     * 只有发布者和管理员能发活动，学生调这个接口会被拦截器拒绝。
     * @param activitySaveDTO 活动信息
     * @return 新建活动的 ID
     */
    @RequireRole({User.ROLE_PUBLISHER, User.ROLE_ADMIN})
    @PostMapping
    public Result<Long> publishActivity(@RequestBody ActivitySaveDTO activitySaveDTO) {
        log.info("发布活动，publisherId={}，title={}",
                UserContext.getUserId(), activitySaveDTO.getTitle());
        return Result.success(activityService.publishActivity(activitySaveDTO));
    }

    /**
     * 修改活动
     *
     * 允许修改的前提：活动未下架，且当前用户是发布者本人或管理员。
     * 已有人报名时名额不能调小到低于已报名人数。
     *
     * @param activitySaveDTO 活动信息，id 必填
     * @return 空结果
     */
    @RequireRole({User.ROLE_PUBLISHER, User.ROLE_ADMIN})
    @PutMapping
    public Result<Void> updateActivity(@RequestBody ActivitySaveDTO activitySaveDTO) {
        log.info("修改活动，operatorId={}，activityId={}，title={}",
                UserContext.getUserId(), activitySaveDTO.getId(), activitySaveDTO.getTitle());
        activityService.updateActivity(activitySaveDTO);
        return Result.success();
    }

    /**
     * 活动上架 / 下架
     *
     * @param id             活动 ID
     * @param activityStatus 目标状态：1 上架，2 下架
     * @return 空结果
     */
    @RequireRole({User.ROLE_PUBLISHER, User.ROLE_ADMIN})
    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable("id") Long id,
                                     // 目标状态，不是必传
                                     @RequestParam(value = "activityStatus", required = false) Integer activityStatus) {
        log.info("活动上下架，operatorId={}，activityId={}，目标状态={}",
                UserContext.getUserId(), id, activityStatus);
        activityService.updateActivityStatus(id, activityStatus);
        return Result.success();
    }

    /**
     * 删除活动（逻辑删除）
     *
     * 已有用户报名的活动不能删除，报名记录会保留。
     *
     * @param id 活动 ID
     * @return 空结果
     */
    @RequireRole({User.ROLE_PUBLISHER, User.ROLE_ADMIN})
    @DeleteMapping("/{id}")
    public Result<Void> deleteActivity(@PathVariable("id") Long id) {
        log.info("删除活动，operatorId={}，activityId={}", UserContext.getUserId(), id);
        activityService.deleteActivity(id);
        return Result.success();
    }

    /**
     * 活动分页列表，无需登录即可访问
     *
     * 管理员看全部，登录用户看上架活动 + 自己发布的，未登录只能看上架活动。
     *
     * @param query 查询条件，来自 query string
     * @return 分页结果
     */
    @PublicApi
    @GetMapping("/page")
    public Result<PageVO<ActivityVO>> page(ActivityQueryDTO query) {
        return Result.success(activityService.pageActivity(query));
    }

    /**
     * 活动详情，无需登录即可访问
     *
     * 登录后额外返回当前用户是否已报名；草稿和下架活动只有发布者本人和管理员能看。
     *
     * @param id 活动 ID
     * @return 活动详情
     */
    @PublicApi
    @GetMapping("/{id}")
    public Result<ActivityDetailVO> detail(@PathVariable("id") Long id) {
        return Result.success(activityService.getActivityDetail(id));
    }

    /**
     * 我发布的活动，分页
     *
     * publisherId 由后端取当前登录用户，前端传了也会被忽略。
     *
     * @param query 查询条件
     * @return 分页结果
     */
    @RequireRole({User.ROLE_PUBLISHER, User.ROLE_ADMIN})
    @GetMapping("/mine")
    public Result<PageVO<ActivityVO>> mine(ActivityQueryDTO query) {
        return Result.success(activityService.pageMyActivity(query));
    }

    /**
     * 我的活动统计。
     *
     * 返回进行中 / 草稿 / 下架场次与全部活动的累计报名人次，供「我的活动」页统计卡展示。
     * 数字按当前登录用户实时聚合，不参与详情缓存。
     *
     * @return 统计结果
     */
    @RequireRole({User.ROLE_PUBLISHER, User.ROLE_ADMIN})
    @GetMapping("/mine/stats")
    public Result<ActivityMineStatsVO> mineStats() {
        return Result.success(activityService.getMineStats());
    }
}
