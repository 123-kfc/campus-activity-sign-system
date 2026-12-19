package com.px.mapper;

import com.px.dto.ActivitySignQueryDTO;
import com.px.entity.ActivitySign;
import com.px.vo.ActivitySignVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface ActivitySignMapper {

    /**
     * 统计某个活动当前的有效报名人数。
     * @param activityId 活动 ID
     * @return 有效报名人数
     */
    @Select("SELECT COUNT(1) FROM `activity_sign` "
            + "WHERE activity_id = #{activityId} AND sign_status = 1 AND is_deleted = 0")
    int countSignedByActivityId(@Param("activityId") Long activityId);

    /**
     * 统计某个用户在某活动下的有效报名记录数，用于判断"我是否已报名"。
     *
     * @param activityId 活动 ID
     * @param userId     用户 ID
     * @return 命中条数，大于 0 表示已报名
     */
    @Select("SELECT COUNT(1) FROM `activity_sign` "
            + "WHERE activity_id = #{activityId} AND user_id = #{userId} "
            + "AND sign_status = 1 AND is_deleted = 0")
    int countSignedByUser(@Param("activityId") Long activityId, @Param("userId") Long userId);

    /**
     * 新增报名记录。
     *
     * valid_flag 是数据库生成列，绝不能出现在 insert 语句里。
     *
     * @param sign 报名实体
     * @return 影响行数
     */
    int insert(ActivitySign sign);

    /**
     * 按主键查询报名记录（含已取消的）。
     *
     * @param id 报名记录 ID
     * @return 报名实体，不存在时返回 null
     */
    ActivitySign selectById(@Param("id") Long id);

    /**
     * 查询某用户对某活动的报名记录，不限状态。
     *
     * 取消过再报名时要复用这条记录，直接新增会撞唯一索引 uk_activity_user_valid。
     *
     * @param activityId 活动 ID
     * @param userId     用户 ID
     * @return 报名实体，从未报名过时返回 null
     */
    ActivitySign selectByActivityAndUser(@Param("activityId") Long activityId,
                                        @Param("userId") Long userId);

    /**
     * 把已取消的记录改回已报名，同时清空取消时间。
     *
     * @param id      报名记录 ID
     * @param signTime 本次报名时间
     * @return 影响行数
     */
    int updateToSigned(@Param("id") Long id, @Param("signTime") LocalDateTime signTime);

    /**
     * 取消报名。
     *
     * where 带 sign_status = 1，重复取消时影响 0 行，调用方据此判断状态已变更。
     *
     * @param id         报名记录 ID
     * @param cancelTime 取消时间
     * @return 影响行数
     */
    int updateToCanceled(@Param("id") Long id, @Param("cancelTime") LocalDateTime cancelTime);

    /**
     * 按条件分页查询报名记录，关联活动标题和报名人信息。
     *
     * @param query    查询条件
     * @param offset   偏移量
     * @param pageSize 每页条数
     * @return 报名记录列表
     */
    List<ActivitySignVO> selectByCondition(@Param("query") ActivitySignQueryDTO query,
                                           @Param("offset") int offset,
                                           @Param("pageSize") int pageSize);

    /**
     * 按条件统计报名记录总数，条件与 selectByCondition 一致。
     *
     * @param query 查询条件
     * @return 总记录数
     */
    long countByCondition(@Param("query") ActivitySignQueryDTO query);
}
