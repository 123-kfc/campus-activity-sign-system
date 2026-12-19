package com.px.entity;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 活动报名表实体（对应表 activity_sign）。
 *
 * 唯一索引 uk_activity_user_valid (activity_id, user_id, valid_flag) 依赖数据库生成列 valid_flag：
 * sign_status = 1 时该列为 1，其余情况为 NULL，从而保证「同一用户对同一活动最多只有一条有效报名记录」，
 * 而取消过的记录可以保留历史并允许再次报名。
 */
@Data
public class ActivitySign implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 报名状态：已报名 */
    public static final Integer STATUS_SIGNED = 1;
    /** 报名状态：已取消 */
    public static final Integer STATUS_CANCELED = 2;
    /** 逻辑删除：否 */
    public static final Integer IS_DELETED_NO = 0;
    /** 逻辑删除：是 */
    public static final Integer IS_DELETED_YES = 1;

    /**
     * 把报名状态翻译成中文描述，供 VO 直接展示。
     *
     * @param signStatus 报名状态 1 / 2
     * @return 中文描述，未知状态返回空字符串
     */
    public static String signStatusDesc(Integer signStatus) {
        if (signStatus == null) {
            return "";
        }
        return switch (signStatus) {
            case 1 -> "已报名";
            case 2 -> "已取消";
            default -> "";
        };
    }

    /** 报名记录 ID */
    private Long id;

    /** 活动 ID，关联 activity.id */
    private Long activityId;

    /** 报名用户 ID，关联 user.id */
    private Long userId;

    /** 报名状态：1 已报名，2 已取消 */
    private Integer signStatus;

    /** 报名时间 */
    private LocalDateTime signTime;

    /** 取消报名时间 */
    private LocalDateTime cancelTime;

    /** 记录创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;

    /** 逻辑删除：0 未删，1 已删 */
    private Integer isDeleted;

    /**
     * 有效报名标记：数据库生成列（GENERATED ALWAYS AS ... STORED），只读。
     *
     * 该字段由数据库自动计算，<b>禁止出现在 insert / update 语句中</b>，仅用于查询返回，请勿手动赋值。
     */
    private Integer validFlag;
}
