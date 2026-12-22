package com.px.mapper;

import com.px.entity.ActivityAttachment;
import com.px.vo.ActivityAttachmentVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface ActivityAttachmentMapper {

    /**
     * 新增一条活动附件记录。
     *
     * 自增主键会回填到 attachment.id。
     *
     * @param attachment 附件实体
     * @return 影响行数
     */
    int insert(ActivityAttachment attachment);

    /**
     * 查询某个活动下全部有效附件，按主键升序。
     *
     * @param activityId 活动 ID
     * @return 附件列表，没有附件时返回空列表
     */
    List<ActivityAttachmentVO> selectByActivityId(@Param("activityId") Long activityId);

    /**
     * 逻辑删除某个活动下的全部附件，用于保存活动时的全量覆盖。
     *
     * @param activityId 活动 ID
     * @param updateTime 更新时间
     * @return 影响行数
     */
    int deleteByActivityId(@Param("activityId") Long activityId,
                           @Param("updateTime") LocalDateTime updateTime);
}
