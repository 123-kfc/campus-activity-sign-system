package com.px.service.impl;

import com.px.common.UserContext;
import com.px.dto.UserAdminCancelDTO;
import com.px.dto.UserAdminUpdateDTO;
import com.px.dto.UserCancelDTO;
import com.px.dto.UserLoginDTO;
import com.px.dto.UserQueryDTO;
import com.px.dto.UserRegisterDTO;
import com.px.dto.UserUpdateDTO;
import com.px.entity.User;
import com.px.exception.BusinessException;
import com.px.mapper.UserMapper;
import com.px.service.UserService;
import com.px.utils.JwtUtil;
import com.px.vo.LoginVO;
import com.px.vo.PageVO;
import com.px.vo.UserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    /** 账号最大长度， */
    private static final int USERNAME_MAX_LENGTH = 50;

    /** 昵称最大长度，*/
    private static final int NICKNAME_MAX_LENGTH = 50;

    /** 密码最小长度 */
    private static final int PASSWORD_MIN_LENGTH = 6;

    /** 密码最大长度 */
    private static final int PASSWORD_MAX_LENGTH = 50;

    /** 密码最大字节数，BCrypt 算法上限是 72 字节，超了会抛 IllegalArgumentException */
    private static final int PASSWORD_MAX_BYTES = 72;

    private final UserMapper userMapper;

    private final PasswordEncoder passwordEncoder;

    private final JwtUtil jwtUtil;

    /**
     * 注册用户
     * 流程：参数校验 → 账号查重 → DTO 转实体并加密密码 → 入库。
     *
     * @param userRegisterDTO 注册入参
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void register(UserRegisterDTO userRegisterDTO) {
        // 1. 参数校验，
        String username = validateAndNormalize(userRegisterDTO);

        // 2. 账号查重：唯一索引拦不住未注销账号重名，必须由应用层兜底
        if (userMapper.countByUsername(username) > 0) {
            throw new BusinessException("账号已存在");
        }

        // 3. DTO 转实体，密码必须加密后再入库
        User user = new User();
        BeanUtils.copyProperties(userRegisterDTO, user);
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(userRegisterDTO.getPassword()));
        // 昵称为空时默认取账号
        //trim()去掉字符串首尾的空白字符
        user.setNickname(StringUtils.hasText(user.getNickname())
                ? user.getNickname().trim()
                : username);
        // 角色由后端固定为学生
        user.setRole(User.ROLE_STUDENT);
        user.setStatus(User.STATUS_NORMAL);
        user.setCreateTime(LocalDateTime.now());

        // 4. 入库
        userMapper.insert(user);
    }

    /**
     * 注册参数校验，同时规范化账号与昵称。
     *
     * @param dto 注册入参
     * @return trim 后的账号
     */
    private String validateAndNormalize(UserRegisterDTO dto) {
        if (dto == null) {
            throw new BusinessException("注册信息不能为空");
        }

        String username = dto.getUsername() == null ? "" : dto.getUsername().trim();
        if (!StringUtils.hasText(username)) {
            throw new BusinessException("账号不能为空");
        }
        if (username.length() > USERNAME_MAX_LENGTH) {
            throw new BusinessException("账号长度不能超过 " + USERNAME_MAX_LENGTH + " 个字符");
        }

        // 密码不 trim，首尾空格也是密码的一部分
        String password = dto.getPassword();
        checkPasswordStrength(password);

        // confirmPassword 目前保留在 DTO 中做接口层兜底校验
        if (!StringUtils.hasText(dto.getConfirmPassword())) {
            throw new BusinessException("确认密码不能为空");
        }
        if (!password.equals(dto.getConfirmPassword())) {
            throw new BusinessException("两次输入的密码不一致");
        }

        if (StringUtils.hasText(dto.getNickname())
                && dto.getNickname().trim().length() > NICKNAME_MAX_LENGTH) {
            throw new BusinessException("昵称长度不能超过 " + NICKNAME_MAX_LENGTH + " 个字符");
        }

        return username;
    }

    /**
     * 登录，校验通过后签发 JWT 令牌。
     *
     * 登录不能复用注册的 validateAndNormalize，那个方法要求 confirmPassword 必填，
     * 而登录只需要账号和密码。
     *
     * @param userLoginDTO 登录入参
     * @return 令牌与当前登录用户信息
     */
    @Override
    public LoginVO login(UserLoginDTO userLoginDTO) {
        // 1. 参数校验
        if (userLoginDTO == null
                || !StringUtils.hasText(userLoginDTO.getUsername())
                || !StringUtils.hasText(userLoginDTO.getPassword())) {
            throw new BusinessException("账号和密码不能为空");
        }
        String username = userLoginDTO.getUsername().trim();

        // 2. 按账号查用户
        User user = userMapper.selectByUsername(username);

        // 3. 账号不存在与密码错误返回同一提示，避免被用来探测账号是否存在
        if (user == null || !passwordEncoder.matches(userLoginDTO.getPassword(), user.getPassword())) {
            throw new BusinessException("账号或密码错误");
        }

        // 4. 身份确认后再校验状态，避免未通过密码验证就泄露账号状态
        if (!User.STATUS_NORMAL.equals(user.getStatus())) {
            throw new BusinessException("账号已被禁用，请联系管理员");
        }

        // 5. 签发令牌并返回用户信息
        LoginVO loginVO = new LoginVO();
        loginVO.setToken(jwtUtil.generateToken(user));
        loginVO.setUserInfo(toUserVO(user));
        return loginVO;
    }

    /**
     * 获取当前登录用户信息。
     * 用户 ID 来自拦截器解析 JWT 后写入的上下文
     * @return 用户信息
     */
    @Override
    public UserVO getCurrentUser() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BusinessException("未登录或登录已失效，请先登录");
        }
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException("账号不存在");
        }
        return toUserVO(user);
    }

    /**
     * 修改当前登录用户的昵称或密码。
     *
     * 目标用户固定为当前登录用户，id 从上下文取，不接受前端传入，避免越权改他人信息；
     * role / status 一律忽略，普通用户无权修改自己的角色和账号状态。
     *
     * @param userUpdateDTO 修改入参
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateUser(UserUpdateDTO userUpdateDTO) {
        // 1. 确定要改的是谁
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BusinessException("未登录或登录已失效，请先登录");
        }
        if (userUpdateDTO == null) {
            throw new BusinessException("修改内容不能为空");
        }
        User current = userMapper.selectById(userId);
        if (current == null) {
            throw new BusinessException("账号不存在");
        }

        // 2. 只把允许修改的字段放进实体，role / status 不参与更新
        User update = new User();
        update.setId(userId);
        boolean changed = false;

        // 昵称：空白视为不修改，避免前端不传就被清空
        if (StringUtils.hasText(userUpdateDTO.getNickname())) {
            String nickname = userUpdateDTO.getNickname().trim();
            if (nickname.length() > NICKNAME_MAX_LENGTH) {
                throw new BusinessException("昵称长度不能超过 " + NICKNAME_MAX_LENGTH + " 个字符");
            }
            update.setNickname(nickname);
            changed = true;
        }

        // 密码：传了新密码才走改密码流程
        if (StringUtils.hasText(userUpdateDTO.getNewPassword())) {
            // 2.1 先做格式校验，避免超长密码把 BCrypt 打成 500
            checkPasswordStrength(userUpdateDTO.getNewPassword());
            // 2.2 改密码必须先验原密码，否则令牌被盗就能直接改密码
            if (!StringUtils.hasText(userUpdateDTO.getOldPassword())) {
                throw new BusinessException("修改密码时原密码不能为空");
            }
            if (!passwordEncoder.matches(userUpdateDTO.getOldPassword(), current.getPassword())) {
                throw new BusinessException("原密码错误");
            }
            if (passwordEncoder.matches(userUpdateDTO.getNewPassword(), current.getPassword())) {
                throw new BusinessException("新密码不能与原密码相同");
            }
            // 2.3 加密后入库，绝不能存明文
            update.setPassword(passwordEncoder.encode(userUpdateDTO.getNewPassword()));
            changed = true;
        }

        if (!changed) {
            throw new BusinessException("没有需要修改的内容");
        }

        // 3. 更新
        userMapper.updateById(update);
    }

    /**
     * 密码强度校验，注册和修改密码共用。
     *
     * 除了字符数还要校验字节数：BCrypt 上限 72 字节，34 个中文字符只有 34 个字符但已经是 102 字节，
     * 只校验字符数会让 encode 抛 IllegalArgumentException，最终变成"系统繁忙"。
     *
     * @param password 明文密码
     */
    private void checkPasswordStrength(String password) {
        if (!StringUtils.hasText(password)) {
            throw new BusinessException("密码不能为空");
        }
        if (password.length() < PASSWORD_MIN_LENGTH || password.length() > PASSWORD_MAX_LENGTH) {
            throw new BusinessException(
                    "密码长度需在 " + PASSWORD_MIN_LENGTH + "~" + PASSWORD_MAX_LENGTH + " 个字符之间");
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > PASSWORD_MAX_BYTES) {
            throw new BusinessException("密码过长，请控制在 " + PASSWORD_MAX_BYTES + " 字节以内");
        }
    }

    /**
     * 用户实体转 VO
     * @param user 用户实体
     * @return 用户 VO
     */
    private UserVO toUserVO(User user) {
        UserVO userVO = new UserVO();
        BeanUtils.copyProperties(user, userVO);
        userVO.setRoleDesc(User.roleDesc(user.getRole()));
        return userVO;
    }

    /**
     * 管理员修改指定用户的信息。
     *
     * 与 updateUser 的区别：目标用户来自请求体、可以改角色和状态、重置密码不需要原密码。
     * 但不允许改自己，否则管理员能把自己降级或禁用，导致系统失去管理入口。
     *
     * @param dto 修改入参
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void adminUpdateUser(UserAdminUpdateDTO dto) {
        // 1. 目标用户校验
        if (dto == null || dto.getId() == null) {
            throw new BusinessException("用户ID不能为空");
        }
        // 改自己是接口用错了，放在字段校验之前拒绝
        if (dto.getId().equals(UserContext.getUserId())) {
            throw new BusinessException("请使用个人信息修改接口修改自己的信息");
        }
        User target = userMapper.selectById(dto.getId());
        if (target == null) {
            throw new BusinessException("用户不存在");
        }

        // 1.1 目标是管理员，且本次要把他降级或禁用时，先确认系统里还有别的可用管理员
        boolean demoteOrDisableAdmin = User.ROLE_ADMIN.equals(target.getRole())
                && ((StringUtils.hasText(dto.getRole()) && !User.ROLE_ADMIN.equals(dto.getRole()))
                || User.STATUS_DISABLED.equals(dto.getStatus()));
        if (demoteOrDisableAdmin && userMapper.countActiveByRole(User.ROLE_ADMIN) <= 1) {
            throw new BusinessException("系统至少需要保留一名可用管理员");
        }

        // 2. 只把允许修改的字段放进新实体，不去污染查出来的 target 对象
        User update = new User();
        update.setId(dto.getId());
        boolean changed = false;

        // 3. 昵称：空白视为不修改
        if (StringUtils.hasText(dto.getNickname())) {
            String nickname = dto.getNickname().trim();
            if (nickname.length() > NICKNAME_MAX_LENGTH) {
                throw new BusinessException("昵称长度不能超过 " + NICKNAME_MAX_LENGTH + " 个字符");
            }
            update.setNickname(nickname);
            changed = true;
        }

        // 4. 角色：白名单校验，只认三种已知角色
        if (StringUtils.hasText(dto.getRole())) {
            if (!User.isValidRole(dto.getRole())) {
                throw new BusinessException("角色值不合法，只能是 student / publisher / admin");
            }
            update.setRole(dto.getRole());
            changed = true;
        }

        // 5. 状态：只允许 0（禁用）和 1（正常），用 equals 比较避免 Integer 引用比较的坑
        if (dto.getStatus() != null) {
            if (!User.STATUS_DISABLED.equals(dto.getStatus())
                    && !User.STATUS_NORMAL.equals(dto.getStatus())) {
                throw new BusinessException("账号状态只能是 0（禁用）或 1（正常）");
            }
            update.setStatus(dto.getStatus());
            changed = true;
        }

        // 6. 密码
        if (StringUtils.hasText(dto.getNewPassword())) {
            checkPasswordStrength(dto.getNewPassword());
            update.setPassword(passwordEncoder.encode(dto.getNewPassword()));
            changed = true;
        }

        // 7. 一个字段都没传时直接拒绝，否则 <set> 为空会拼出非法 SQL
        if (!changed) {
            throw new BusinessException("没有需要修改的内容");
        }

        // 8. 更新
        if (userMapper.updateByIdForAdmin(update) == 0) {
            throw new BusinessException("修改失败，用户可能已被删除");
        }
    }

    /**
     * 分页查询用户，仅管理员可用。
     *
     * @param query 查询条件
     * @return 分页结果
     */
    @Override
    public PageVO<UserVO> pageUser(UserQueryDTO query) {
        UserQueryDTO condition = (query == null) ? new UserQueryDTO() : query;
        // 关键字去空格
        condition.setKeyword(StringUtils.hasText(condition.getKeyword())
                ? condition.getKeyword().trim()
                : null);

        long total = userMapper.countByCondition(condition);
        if (total == 0) {
            return PageVO.of(Collections.emptyList(), 0, condition);
        }

        List<UserVO> list = userMapper
                .selectByCondition(condition, condition.getOffset(), condition.resolvePageSize())
                .stream()
                .map(this::toUserVO)
                .toList();
        return PageVO.of(list, total, condition);
    }

    /**
     * 注销当前登录用户账号。
     *
     * @param userCancelDTO 注销入参
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelUser(UserCancelDTO userCancelDTO) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BusinessException("未登录或登录已失效，请先登录");
        }
        if (userCancelDTO == null || !StringUtils.hasText(userCancelDTO.getPassword())) {
            throw new BusinessException("密码不能为空");
        }

        // 2. 密码二次确认
        User current = userMapper.selectById(userId);
        if (current == null) {
            throw new BusinessException("账号不存在");
        }
        if (!passwordEncoder.matches(userCancelDTO.getPassword(), current.getPassword())) {
            throw new BusinessException("密码错误");
        }

        // 3. 注销后系统不能没有管理员
        cancelAccount(current);
    }

    /**
     * 管理员注销指定用户的账号。
     *
     * 管理员代替别人操作，不需要对方密码，但必须防止把自己或最后一个管理员删掉。
     * @param userAdminCancelDTO 注销入参
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void adminDeleteUser(UserAdminCancelDTO userAdminCancelDTO) {
        // 1. 目标用户校验
        if (userAdminCancelDTO == null || userAdminCancelDTO.getId() == null) {
            throw new BusinessException("用户ID不能为空");
        }
        if (userAdminCancelDTO.getId().equals(UserContext.getUserId())) {
            throw new BusinessException("请使用注销账号接口注销自己的账号");
        }
        User target = userMapper.selectById(userAdminCancelDTO.getId());
        if (target == null) {
            throw new BusinessException("用户不存在");
        }

        // 2. 注销
        cancelAccount(target);
    }

    /**
     * 注销账号的公共逻辑：保护最后一个可用管理员 + 逻辑删除。
     * 两个注销入口都走这里，规则只要改一处就同时生效。
     * @param target 要注销的用户
     */
    private void cancelAccount(User target) {
        // 注销管理员等于让系统少一个管理入口，必须保证还有人能管
        if (User.ROLE_ADMIN.equals(target.getRole())
                && userMapper.countActiveByRole(User.ROLE_ADMIN) <= 1) {
            throw new BusinessException("系统至少需要保留一名可用管理员，请先转移管理员权限");
        }
        // 条件带 delete_time is null，影响 0 行说明已经被注销过了
        if (userMapper.logicDeleteById(target.getId(), LocalDateTime.now()) == 0) {
            throw new BusinessException("账号不存在或已被注销");
        }
        //TODO: 取消有效报名
    }
}
