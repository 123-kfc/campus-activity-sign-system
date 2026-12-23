package com.px.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 我的活动统计返回对象，供发布者工作台的统计卡展示。
 *
 * 四个数字都按当前登录用户实时聚合，不做缓存：
 * 统计卡只在「我的活动」页出现，频次低，缓存收益可以忽略。
 */
@Data
public class ActivityMineStatsVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 上架（进行中）活动数 */
    private Long ongoingCount;

    /** 草稿活动数 */
    private Long draftCount;

    /** 下架活动数 */
    private Long offlineCount;

    /** 累计报名人次：当前用户全部活动下的有效报名记录数 */
    private Long totalSigns;
}
