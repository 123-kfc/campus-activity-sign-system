package com.px.service;

import com.px.dto.UserAdminCancelDTO;
import com.px.dto.UserAdminUpdateDTO;
import com.px.dto.UserCancelDTO;
import com.px.dto.UserLoginDTO;
import com.px.dto.UserQueryDTO;
import com.px.dto.UserRegisterDTO;
import com.px.dto.UserUpdateDTO;
import com.px.exception.BusinessException;
import com.px.vo.LoginVO;
import com.px.vo.PageVO;
import com.px.vo.UserVO;

public interface UserService {

    /**
     * 注册用户
     *
     * 角色固定为 student、状态固定为正常，密码以 BCrypt 加密后入库；
     * 参数不合法或账号已存在时抛出 BusinessException，由全局异常处理器转成 Result.error 返回。
     *
     * @param userRegisterDTO 注册入参
     * @throws BusinessException 参数不合法或账号已存在
     */
    void register(UserRegisterDTO userRegisterDTO);

    /**
     * 登录，校验通过后签发 JWT 令牌
     *
     * @param userLoginDTO 登录入参
     * @return 令牌与当前登录用户信息
     * @throws BusinessException 账号或密码错误、账号被禁用
     */
    LoginVO login(UserLoginDTO userLoginDTO);

    /**
     * 获取当前登录用户信息，用户 ID 从 JWT 解析出的上下文里取
     *
     * @return 用户信息
     * @throws BusinessException 用户不存在
     */
    UserVO getCurrentUser();

    /**
     * 修改当前用户信息
     *
     * @param userUpdateDTO 修改入参
     * @throws BusinessException 用户不存在
     */
    void updateUser(UserUpdateDTO userUpdateDTO);

    /**
     * 管理员修改用户信息
     *
     * @param userAdminUpdateDTO 修改入参
     * @throws BusinessException 用户不存在
     */
    void adminUpdateUser(UserAdminUpdateDTO userAdminUpdateDTO);

    /**
     * 分页查询用户，仅管理员可用
     *
     * @param query 查询条件
     * @return 分页结果
     */
    PageVO<UserVO> pageUser(UserQueryDTO query);

    /**
     * 注销当前登录用户自己的账号（逻辑删除）。
     *
     * 需要提供登录密码二次确认，注销后账号无法登录，同名可重新注册。
     *
     * @param userCancelDTO 注销入参（密码）
     * @throws BusinessException 密码为空、密码错误、账号不存在、是最后一个可用管理员
     */
    void cancelUser(UserCancelDTO userCancelDTO);

    /**
     * 管理员注销指定用户的账号（逻辑删除）。
     *
     * 不能注销自己，也不能注销最后一个可用管理员。
     *
     * @param userAdminCancelDTO 注销入参（目标用户 ID）
     * @throws BusinessException 用户不存在、目标是本人、是最后一个可用管理员
     */
    void adminDeleteUser(UserAdminCancelDTO userAdminCancelDTO);
}
