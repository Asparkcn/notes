package cc.aspark.userservice.controller.admin;

import cc.aspark.common.model.base.ApiResponse;
import cc.aspark.userservice.model.dto.UserQueryParam;
import cc.aspark.userservice.model.entity.User;
import cc.aspark.userservice.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;

@RestController("adminUserController")
@RequestMapping("/admin/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    /**
     * 管理员获取用户信息列表的接口
     * 该接口允许管理员查询系统的用户列表，支持分页和条件查询
     *
     * @param queryParam 查询参数对r象，封装了用户查询条件和分页信息，通过验证确保参数有效性
     * @return 返回一个包含用户列表的ApiResponse对象，响应中包含用户数据
     */
    @GetMapping
    public ApiResponse<List<User>> adminGetUser(
            @Valid UserQueryParam queryParam) {
        return userService.getUserList(queryParam);
    }
}
