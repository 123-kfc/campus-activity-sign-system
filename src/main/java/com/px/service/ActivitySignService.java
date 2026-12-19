package com.px.service;

import com.px.dto.ActivitySignDTO;
import com.px.dto.ActivitySignQueryDTO;
import com.px.exception.BusinessException;
import com.px.vo.ActivitySignVO;
import com.px.vo.PageVO;

public interface ActivitySignService {

    /**
     * 活动报名。
     *
     * 校验顺序：活动存在 → 上架状态 → 报名开始时间 → 报名结束时间 → 是否已报名 → 名额是否已满。
     * 用 SELECT ... FOR UPDATE 锁住活动行，保证并发报名不会超卖。
     *
     * @param activitySignDTO 报名入参（活动 ID）
     * @throws BusinessException 活动不存在、已下架、不在报名时间内、重复报名、名额已满
     */
    void signActivity(ActivitySignDTO activitySignDTO);

    /**
     * 取消报名，只能取消自己的记录。
     *
     * 取消后名额自动释放（报名人数是实时 count 出来的），再次报名会复用原记录。
     *
     * @param signId 报名记录 ID
     * @throws BusinessException 记录不存在或不属于当前用户、已取消、报名已结束
     */
    void cancelSign(Long signId);

    /**
     * 我的报名记录，分页。
     *
     * 用户 ID 由后端取当前登录用户，前端传了也会被覆盖。
     *
     * @param query 查询条件
     * @return 分页结果
     */
    PageVO<ActivitySignVO> pageMySign(ActivitySignQueryDTO query);

    /**
     * 某个活动的报名名单，分页，仅该活动的发布者和管理员可用。
     *
     * @param query 查询条件，activityId 必填
     * @return 分页结果
     * @throws BusinessException 未传活动 ID、活动不存在、无权限
     */
    PageVO<ActivitySignVO> pageActivitySign(ActivitySignQueryDTO query);
}
