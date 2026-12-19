package com.px.controller;

import com.px.annotation.PublicApi;
import com.px.annotation.RateLimit;
import com.px.annotation.RequireRole;
import com.px.common.Result;
import com.px.common.UserContext;
import com.px.dto.UserAdminCancelDTO;
import com.px.dto.UserAdminUpdateDTO;
import com.px.dto.UserCancelDTO;
import com.px.dto.UserLoginDTO;
import com.px.dto.UserQueryDTO;
import com.px.dto.UserRegisterDTO;
import com.px.dto.UserUpdateDTO;
import com.px.entity.User;
import com.px.service.UserService;
import com.px.vo.LoginVO;
import com.px.vo.PageVO;
import com.px.vo.UserVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户管理
 */
@RestController
@RequestMapping("/api/user")
@Slf4j
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    /**
     * 注册用户
     *
     * 同一 IP 每分钟最多 5 次，挡批量注册脚本。
     *
     * @param userRegisterDTO 注册入参
     * @return 注册结果
     */
    @RateLimit(permits = 5, seconds = 60, dimension = RateLimit.Dimension.IP)
    @PublicApi
    @PostMapping("/register")
    public Result<Void> register(@RequestBody UserRegisterDTO userRegisterDTO) {
        log.info("注册用户，username={}", userRegisterDTO.getUsername());
        userService.register(userRegisterDTO);
        return Result.success();
    }

    /**
     * 登录，成功后返回 JWT 令牌，后续请求带 Authorization: Bearer {token}
     *
     * 同一 IP 每分钟最多 10 次，挡密码撞库。此时还没有用户身份，只能按 IP 限。
     *
     * @param userLoginDTO 登录入参
     * @return 令牌与当前登录用户信息
     */
    @RateLimit(permits = 10, seconds = 60, dimension = RateLimit.Dimension.IP)
    @PublicApi
    @PostMapping("/login")
    public Result<LoginVO> login(@RequestBody UserLoginDTO userLoginDTO) {
        log.info("用户登录，username={}", userLoginDTO.getUsername());
        return Result.success(userService.login(userLoginDTO));
    }

    /**
     * 退出登录
     * JWT 是无状态的，服务端不保存会话，这里只做接口占位，前端删除本地令牌即可。
     * @return 空结果
     */
    @PostMapping("/logout")
    public Result<Void> logout() {
        return Result.success();
    }

     /**
     * 获取当前登录用户信息
     * 不需要限制角色，任何登录用户都能查自己的信息。
     * @return 用户信息
     */
    @GetMapping("/info")
    public Result<UserVO> info() {
        return Result.success(userService.getCurrentUser());
    }

    /**
     * 修改当前用户信息
     *
     * 只允许改昵称和密码；改密码需要带原密码，role / status 由后端忽略。
     *
     * @param userUpdateDTO 修改入参
     * @return 空结果
     */
    @PostMapping("/update")
    public Result<Void> update(@RequestBody UserUpdateDTO userUpdateDTO) {
        // 日志只记"谁在改、是否改密码"
        log.info("修改用户信息，userId={}，昵称={}，是否修改密码={}",
                UserContext.getUserId(),
                userUpdateDTO.getNickname(),
                userUpdateDTO.getNewPassword() != null);
        userService.updateUser(userUpdateDTO);
        return Result.success();
    }

    /**
     * 管理员修改指定用户信息
     * 可改昵称、密码、角色、状态；不能改自己，自己的信息请用 /api/user/update。
     *
     * @param dto 修改入参
     * @return 空结果
     */
    @RequireRole(User.ROLE_ADMIN)
    @PostMapping("/admin/update")
    public Result<Void> adminUpdate(@RequestBody UserAdminUpdateDTO dto) {
        // 只记操作人、目标用户和改了什么，绝不打印密码
        log.info("管理员修改用户，operatorId={}，targetId={}，角色={}，状态={}，是否重置密码={}",
                UserContext.getUserId(), dto.getId(), dto.getRole(), dto.getStatus(),
                dto.getNewPassword() != null);
        userService.adminUpdateUser(dto);
        return Result.success();
    }

    /**
     * 用户分页查询，仅管理员可用
     * 支持按账号/昵称关键字、角色、状态筛选，自动过滤已注销账号。
     *
     * @param query 查询条件，来自 query string
     * @return 分页结果
     */
    @RequireRole(User.ROLE_ADMIN)
    @GetMapping("/page")
    public Result<PageVO<UserVO>> page(UserQueryDTO query) {
        return Result.success(userService.pageUser(query));
    }

    /**
     * 注销自己的账号
     *
     * 注销不可逆，需要带登录密码做二次确认；同名账号注销后可重新注册。
     *
     * @param userCancelDTO 注销入参
     * @return 空结果
     */
    @PostMapping("/cancel")
    public Result<Void> cancel(@RequestBody UserCancelDTO userCancelDTO) {
        log.info("用户注销账号，userId={}", UserContext.getUserId());
        userService.cancelUser(userCancelDTO);
        return Result.success();
    }

    /**
     * 管理员注销指定账号
     *
     * 不能注销自己（请走 /api/user/cancel），也不能注销最后一个可用管理员。
     *
     * @param userAdminCancelDTO 注销入参
     * @return 空结果
     */
    @RequireRole(User.ROLE_ADMIN)
    @PostMapping("/admin/delete")
    public Result<Void> adminDelete(@RequestBody UserAdminCancelDTO userAdminCancelDTO) {
        log.info("管理员注销账号，operatorId={}，targetId={}",
                UserContext.getUserId(), userAdminCancelDTO.getId());
        userService.adminDeleteUser(userAdminCancelDTO);
        return Result.success();
    }
}
