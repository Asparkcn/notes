package cc.aspark.userservice.controller.user;

import cc.aspark.api.dto.statistic.DailyStatistics4User;
import cc.aspark.api.dto.user.SimpleUserDTO;
import cc.aspark.common.model.base.ApiResponse;
import cc.aspark.common.model.base.EmptyVO;
import cc.aspark.userservice.model.dto.LoginRequest;
import cc.aspark.userservice.model.dto.RegisterRequest;
import cc.aspark.userservice.model.dto.UpdateUserRequest;
import cc.aspark.userservice.model.vo.AvatarVO;
import cc.aspark.userservice.model.vo.LoginUserVO;
import cc.aspark.userservice.model.vo.RegisterVO;
import cc.aspark.userservice.model.vo.UserVO;
import cc.aspark.userservice.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.validation.Valid;
import javax.validation.constraints.Pattern;
import java.util.List;
import java.util.Map;


@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    /**
     * 用户注册接口
     * 处理用户注册请求，验证请求体并调用 userService 进行注册
     *
     * @param request 用户注册请求对象，包含用户注册所需信息
     * @return 返回注册结果，包括用户信息等
     */
    @PostMapping
    public ApiResponse<RegisterVO> register(
            @Valid
            @RequestBody
            RegisterRequest request) {
        return userService.register(request);
    }

    /**
     * 用户登录接口
     * 处理用户登录请求，验证请求体并调用userService进行登录
     *
     * @param request 用户登录请求对象，包含用户登录所需信息
     * @return 返回登录结果，包括用户信息和认证令牌等
     */
    @PostMapping("/login")
    public ApiResponse<LoginUserVO> login(
            @Valid
            @RequestBody
            LoginRequest request) {
        return userService.login(request);
    }

    /**
     * 自动登录接口
     * 当用户已登录并请求自动登录时，调用userService获取当前用户信息
     *
     * @return 返回当前用户信息
     */
    @PostMapping("/whoami")
    public ApiResponse<LoginUserVO> whoami() {
        return userService.whoami();
    }

    /**
     * 用户退出登录接口
     * @return null
     */
    @PostMapping("/logout")
    public ApiResponse<EmptyVO> logout() {
        return userService.logout();
    }

    /**
     * 查询用户信息接口
     * 根据用户ID查询用户信息，验证ID格式并调用userService获取用户详情
     *
     * @param userId 用户ID，需为数字格式
     * @return 返回指定用户的详细信息
     */
    @GetMapping("/{userId}")
    public ApiResponse<UserVO> getUserInfo(
            @PathVariable
            @Pattern(regexp = "\\d+", message = "ID 格式错误")
            Long userId) {
        return userService.getUserInfo(userId);
    }

    /**
     * 批量查询用户信息接口
     * 根据用户ID查询用户信息，验证ID格式并调用userService获取用户详情
     *
     * @param userIds 用户ID，需为数字格式
     * @return 返回指定用户的详细信息
     */
    @GetMapping
    public ApiResponse<Map<Long, SimpleUserDTO>> getUserMapByIds(
            @RequestParam
            List<Long> userIds) {
        return userService.getUserMapByIds(userIds);
    }

    /**
     * 更新用户信息接口
     * 处理更新用户信息请求，验证请求体并调用userService更新用户详情
     *
     * @param request 更新用户请求对象，包含需要更新的用户信息
     * @return 返回更新后的用户信息
     */
    @PatchMapping("/me")
    public ApiResponse<LoginUserVO> updateUserInfo(
            @Valid
            @RequestBody
            UpdateUserRequest request) {
        return userService.updateUserInfo(request);
    }

    /**
     * 上传用户头像接口
     *
     * @param file 头像文件
     * @return 返回上传结果，包括头像URL等
     */
    @PostMapping("/avatar")
    public ApiResponse<AvatarVO> uploadAvatar(
            @RequestParam("file") MultipartFile file) {
        return userService.uploadAvatar(file);
    }

    /**
     * 获取当日用户统计数据
     *
     * @return 当日活跃数、当日新增用户数、总用户数
     */
    @GetMapping("/statistics")
    public ApiResponse<DailyStatistics4User> getUserStatistics() {
        return userService.getUserStatistics();
    }

}
