package com.px.mapper;

import com.px.dto.ActivityQueryDTO;
import com.px.entity.Activity;
import com.px.vo.ActivityDetailVO;
import com.px.vo.ActivityVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface ActivityMapper {

    /**
     * 新增活动。
     *
     * 自增主键会回填到 activity.id，调用方从入参对象上取 ID，
     * 不要用方法的返回值当 ID——INSERT 返回的影响行数（1），不是主键。
     *
     * @param activity 活动实体
     * @return 影响行数
     */
    int insert(Activity activity);

    /**
     * 按主键查询未删除的活动。
     *
     * @param id 活动 ID
     * @return 活动实体，不存在或已删除时返回 null
     */
    Activity selectById(@Param("id") Long id);

    /**
     * 按主键更新活动内容。
     *
     * 只更新标题、描述、名额、报名时间这几个业务字段，发布者、状态、逻辑删除标记一律不动。
     * where 里带了状态条件，避免"查的时候还能改、改的时候已经下架"的并发问题。
     *
     * @param activity 至少包含 id，以及要更新的字段
     * @return 影响行数，0 表示记录已不存在、已删除或已下架
     */
    int updateById(Activity activity);

    /**
     * 更新活动状态。
     *
     * where 里带了 fromStatus，只有库中状态还是读出来的那个值时才更新，
     * 相当于一次乐观锁，防止两个人同时上下架导致状态互相覆盖。
     *
     * @param id             活动 ID
     * @param fromStatus     读到的原状态
     * @param activityStatus 目标状态
     * @param updateTime     更新时间
     * @return 影响行数，0 表示状态已被别人改掉
     */
    int updateStatus(@Param("id") Long id,
                     @Param("fromStatus") Integer fromStatus,
                     @Param("activityStatus") Integer activityStatus,
                     @Param("updateTime") LocalDateTime updateTime);

    /**
     * 逻辑删除活动：把 is_deleted 置 1，不物理删除。
     *
     * 报名记录不动，历史可追溯；所以外部查询必须自己带 is_deleted = 0。
     *
     * @param id         活动 ID
     * @param updateTime 更新时间
     * @return 影响行数，0 表示记录不存在或已被删除
     */
    int deleteById(@Param("id") Long id, @Param("updateTime") LocalDateTime updateTime);

    /**
     * 按条件分页查询活动列表，同时带出发布者昵称和已报名人数。
     *
     * @param query    查询条件（keyword / activityStatus / publisherId / 分页）
     * @param viewerId 当前登录用户 ID，未登录为 null
     * @param viewAll  true 表示不做可见性限制（管理员，或已经按发布者过滤过的"我的活动"）
     * @param offset   偏移量
     * @param pageSize 每页条数
     * @return 活动列表
     */
    List<ActivityVO> selectByCondition(@Param("query") ActivityQueryDTO query,
                                       @Param("viewerId") Long viewerId,
                                       @Param("viewAll") boolean viewAll,
                                       @Param("offset") int offset,
                                       @Param("pageSize") int pageSize);

    /**
     * 按条件统计活动总数，条件与 selectByCondition 完全一致。
     *
     * @param query    查询条件
     * @param viewerId 当前登录用户 ID，未登录为 null
     * @param viewAll  是否不做可见性限制
     * @return 总记录数
     */
    long countByCondition(@Param("query") ActivityQueryDTO query,
                          @Param("viewerId") Long viewerId,
                          @Param("viewAll") boolean viewAll);

    /**
     * 查询活动详情，带出发布者昵称、已报名人数和活动描述。
     *
     * @param id 活动 ID
     * @return 详情，不存在或已删除时返回 null
     */
    ActivityDetailVO selectDetailById(@Param("id") Long id);

    /**
     * 按主键查询并锁定活动行（SELECT ... FOR UPDATE）。
     *
     * 报名时用它锁住活动，同一活动的并发报名会在数据库层面排队，
     * 避免多个事务都读到同一个旧报名人数而超卖。必须在事务里调用，事务提交后才释放锁。
     *
     * @param id 活动 ID
     * @return 活动实体，不存在或已删除时返回 null
     */
    Activity selectByIdForUpdate(@Param("id") Long id);

    /**
     * 统计某个发布者在指定状态下的活动数，用于「我的活动」统计卡。
     *
     * @param publisherId    发布者 ID
     * @param activityStatus 活动状态：0 草稿，1 上架，2 下架
     * @return 活动数
     */
    long countByPublisherAndStatus(@Param("publisherId") Long publisherId,
                                   @Param("activityStatus") Integer activityStatus);

    /**
     * 统计某个发布者全部活动下的有效报名人次，用于「我的活动」统计卡。
     *
     * 只统计未删除活动的有效报名（sign_status = 1），与详情页的 signedCount 口径一致。
     *
     * @param publisherId 发布者 ID
     * @return 报名人次
     */
    long countValidSignsByPublisher(@Param("publisherId") Long publisherId);
}
