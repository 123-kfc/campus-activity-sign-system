package com.px.mapper;

import com.px.dto.UserQueryDTO;
import com.px.entity.User;
import org.apache.ibatis.annotations.*;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface UserMapper {
    /**
     * 注册用户
     * @param user
     */
    @Insert("INSERT INTO `user` (username, password, nickname, role, status, create_time) VALUES (#{username}, #{password}, #{nickname}, #{role}, #{status}, #{createTime})")
    void insert(User user);

    /**
     * 统计同名且未注销的账号数量，供注册接口做应用层查重。
     *
     * @param username 登录账号
     * @return 匹配的记录数，0 表示可注册
     */
    @Select("SELECT COUNT(1) FROM `user` WHERE username = #{username} AND delete_time IS NULL")
    int countByUsername(@Param("username") String username);

    /**
     * 根据账号查询未注销的用户，供登录使用。
     *
     * @param username 登录账号
     * @return 用户实体，不存在时返回 null
     */
    @Select("SELECT * FROM `user` WHERE username = #{username} AND delete_time IS NULL")
    User selectByUsername(@Param("username") String username);

    /**
     * 根据主键查询未注销的用户。
     *
     * @param id 用户 ID
     * @return 用户实体，不存在时返回 null
     */
    @Select("SELECT * FROM `user` WHERE id = #{id} AND delete_time IS NULL")
    User selectById(@Param("id") Long id);

    /**
     * 按ID更新用户字段。
     *
     * @param user
     * @return 影响行数
     */
    int updateById(User user);

    /**
     * 管理员按 ID 修改用户信息。
     *
     * @param user
     * @return 影响行数
     */
    int updateByIdForAdmin(User user);

    /**
     * 按条件分页查询未注销的用户。
     *
     *
     * @param query    查询条件（keyword / role / status）
     * @param offset   偏移量
     * @param pageSize 每页条数
     * @return 用户列表
     */
    List<User> selectByCondition(@Param("query") UserQueryDTO query,
                                 @Param("offset") int offset,
                                 @Param("pageSize") int pageSize);

    /**
     * 按条件统计未注销的用户总数。
     *
     * @param query 查询条件（keyword / role / status）
     * @return 总记录数
     */
    long countByCondition(@Param("query") UserQueryDTO query);

    /**
     * 统计指定角色且状态正常的未注销用户数量。
     *
     * 用于保护最后一个可用管理员：降级或禁用管理员前先看还剩几个。
     *
     * @param role 角色值
     * @return 数量
     */
    int countActiveByRole(@Param("role") String role);

    /**
     * 逻辑注销用户：把 delete_time 置为当前时间，不物理删除数据。
     *
     * 条件里带 delete_time is null，保证同一记录只注销一次（幂等 + 并发安全），
     * 调用方用返回的影响行数判断是否真的改动了记录。
     * @param id         用户 ID
     * @param deleteTime 注销时间
     * @return 影响行数
     */
    int logicDeleteById(@Param("id") Long id, @Param("deleteTime") LocalDateTime deleteTime);
}
