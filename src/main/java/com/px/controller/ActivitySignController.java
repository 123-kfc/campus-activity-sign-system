package com.px.controller;

import com.px.annotation.RateLimit;
import com.px.annotation.RequireRole;
import com.px.common.Result;
import com.px.common.UserContext;
import com.px.dto.ActivitySignDTO;
import com.px.dto.ActivitySignQueryDTO;
import com.px.entity.User;
import com.px.service.ActivitySignService;
import com.px.vo.ActivitySignVO;
import com.px.vo.PageVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 报名管理
 */
@RestController
@RequestMapping("/api/sign")
@Slf4j
@RequiredArgsConstructor
public class ActivitySignController {

    private final ActivitySignService activitySignService;

    /**
     * 活动报名
     *
     * 一人 60 秒内最多提交 5 次：正常报名点一次就够，连点或脚本会被挡住，
     * 避免大量请求压到 SELECT ... FOR UPDATE 上把连接池占满。
     *
     * @param activitySignDTO 报名入参（活动 ID）
     * @return 空结果
     */
    @RateLimit(permits = 5, seconds = 60)
    @RequireRole({User.ROLE_STUDENT, User.ROLE_PUBLISHER})
    @PostMapping
    public Result<Void> signActivity(@RequestBody ActivitySignDTO activitySignDTO) {
        log.info("活动报名，userId={}，activityId={}",
                UserContext.getUserId(), activitySignDTO.getActivityId());
        activitySignService.signActivity(activitySignDTO);
        return Result.success();
    }

    /**
     * 取消报名
     *
     * @param id 报名记录 ID
     * @return 空结果
     */
    @PutMapping("/{id}/cancel")
    public Result<Void> cancelSign(@PathVariable("id") Long id) {
        log.info("取消报名，userId={}，signId={}", UserContext.getUserId(), id);
        activitySignService.cancelSign(id);
        return Result.success();
    }

    /**
     * 我的报名记录
     *
     * @param query 查询条件
     * @return 分页结果
     */
    @GetMapping("/mine")
    public Result<PageVO<ActivitySignVO>> pageMySign(ActivitySignQueryDTO query) {
        return Result.success(activitySignService.pageMySign(query));
    }

    /**
     * 活动报名名单
     *
     * 只有该活动的发布者本人和管理员能看，归属校验在 Service 层做。
     *
     * @param query 查询条件，activityId 必填
     * @return 分页结果
     */
    @RequireRole({User.ROLE_PUBLISHER, User.ROLE_ADMIN})
    @GetMapping("/page")
    public Result<PageVO<ActivitySignVO>> pageActivitySign(ActivitySignQueryDTO query) {
        return Result.success(activitySignService.pageActivitySign(query));
    }
}
