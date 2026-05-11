package cc.aspark.userservice.service.impl;

import cc.aspark.api.client.UploadClient;
import cc.aspark.api.dto.statistic.DailyStatistics4User;
import cc.aspark.api.dto.upload.ImageDTO;
import cc.aspark.api.dto.user.SimpleUserDTO;
import cc.aspark.common.context.UserContext;
import cc.aspark.common.model.base.ApiResponse;
import cc.aspark.common.model.base.EmptyVO;
import cc.aspark.common.model.base.Pagination;
import cc.aspark.common.utils.ApiResponseUtil;
import cc.aspark.userservice.mapper.UserMapper;
import cc.aspark.userservice.model.dto.LoginRequest;
import cc.aspark.userservice.model.dto.RegisterRequest;
import cc.aspark.userservice.model.dto.UpdateUserRequest;
import cc.aspark.userservice.model.dto.UserQueryParam;
import cc.aspark.userservice.model.entity.User;
import cc.aspark.userservice.model.enums.UserBanned;
import cc.aspark.userservice.model.enums.UserRole;
import cc.aspark.userservice.model.vo.AvatarVO;
import cc.aspark.userservice.model.vo.LoginUserVO;
import cc.aspark.userservice.model.vo.RegisterVO;
import cc.aspark.userservice.model.vo.UserVO;
import cc.aspark.userservice.service.UserService;
import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.lang.UUID;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.redisson.api.RBatch;
import org.redisson.api.RBuckets;
import org.redisson.api.RedissonClient;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;


@Log4j2
@Service
@RequiredArgsConstructor
public class UserServiceImpl extends ServiceImpl<UserMapper, User>
        implements UserService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final StringRedisTemplate stringRedisTemplate;
    private final UploadClient uploadClient;
    private final static String USER_VCODE_KEY = "user:vcode:";
    private final static String USER_VCODE_TTL_KEY = "user:vcode:ttl:";
    private final static String USER_LOGIN_KEY = "user:login:";
    private final static Long TOKEN_TTL = 30L;
    private final RedissonClient redissonClient;
    private final static String USER_DETAIL = "user:detail:";
    private final static Long USER_DETAIL_TTL_SECONDS = 3600L;


    @Override
    @Transactional(rollbackFor = Exception.class)
    public ApiResponse<RegisterVO> register(RegisterRequest request) {
        // 检查账号是否已存在
        User existingUser = lambdaQuery().eq(User::getAccount, request.getAccount()).one();

        if (existingUser != null) {
            return ApiResponseUtil.error("账号重复");
        }

        // 如果提供了邮箱，则进行邮箱相关验证
        if (request.getEmail() != null && !request.getEmail().isEmpty()) {
            // 检查邮箱是否已存在
            existingUser = lambdaQuery().eq(User::getEmail, request.getEmail()).one();
            if (existingUser != null) {
                return ApiResponseUtil.error("邮箱已被使用");
            }

            // 如果提供了邮箱但没有提供验证码
            if (request.getVerifyCode() == null || request.getVerifyCode().isEmpty()) {
                return ApiResponseUtil.error("请提供邮箱验证码");
            }

            // 验证邮箱验证码
            if (!checkVerificationCode(request.getEmail(), request.getVerifyCode())) {
                return ApiResponseUtil.error("验证码无效或已过期");
            }
        }

        // 创建新用户
        User user = BeanUtil.copyProperties(request, User.class);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setIsBanned(UserBanned.NOT_BANNED);
        user.setIsAdmin(UserRole.NOT_ADMIN);
        user.setLastLoginAt(LocalDateTime.now());
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());

        try {
            // 保存用户
            userMapper.insert(user);
            String token = genAndSaveToken(user.getUserId());

            RegisterVO registerVO = BeanUtil.copyProperties(user, RegisterVO.class);
            user.setLastLoginAt(LocalDateTime.now());

            return ApiResponseUtil.success("注册成功", registerVO, token);
        } catch (Exception e) {
            log.error("注册失败", e);
            return ApiResponseUtil.error("注册失败，请稍后再试");
        }
    }

    private boolean checkVerificationCode(String email, String verifyCode) {
        String key  = USER_VCODE_KEY + email;
        boolean pass = verifyCode.equals(stringRedisTemplate.opsForValue().get(key));
        if (pass) {
            stringRedisTemplate.delete(key);
        }
        return pass;
    }

    @Override
    public ApiResponse<LoginUserVO> login(LoginRequest request) {
        User user;

        // 根据账号或邮箱查找用户
        if (request.getAccount() != null && !request.getAccount().isEmpty()) {
            user = lambdaQuery().eq(User::getAccount, request.getAccount()).one();
        } else if (request.getEmail() != null && !request.getEmail().isEmpty()) {
            user = lambdaQuery().eq(User::getEmail, request.getEmail()).one();
        } else {
            return ApiResponseUtil.error("请提供账号或邮箱");
        }

        // 验证账号以及密码
        if (user == null) {
            return ApiResponseUtil.error("用户不存在");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            return ApiResponseUtil.error("密码错误");
        }

        // 生成 token
        String token = genAndSaveToken(user.getUserId());

        LoginUserVO userVO = BeanUtil.copyProperties(user, LoginUserVO.class);

        // 更新登录时间
        user.setLastLoginAt(LocalDateTime.now());
        userMapper.updateById(user);

        return ApiResponseUtil.success("登录成功", userVO, token);
    }

    private String genAndSaveToken(Long userId) {
        String token = UUID.randomUUID().toString();
        if (UserContext.get() != null && UserContext.get().getToken() != null) {
            String key = USER_LOGIN_KEY + UserContext.get().getToken();
            stringRedisTemplate.delete(key);
        }
        String tokenKey = USER_LOGIN_KEY + token;
        stringRedisTemplate.opsForValue().set(tokenKey, userId.toString(), TOKEN_TTL, TimeUnit.MINUTES);
        return token;
    }


    @Override
    public ApiResponse<LoginUserVO> whoami() {
        Long userId = UserContext.get().getUserId();

        if (userId == null) {
            return ApiResponseUtil.error("用户 ID 异常");
        }

        try {
            // 查询用户信息
            User user = userMapper.selectById(userId);
            if (user == null) {
                return ApiResponseUtil.error("用户不存在");
            }

            // 生成新的 token
            String newToken = genAndSaveToken(user.getUserId());
            // 映射用户信息到 VO
            LoginUserVO userVO = BeanUtil.copyProperties(user, LoginUserVO.class);

            // 更新登录时间并返回响应
            user.setLastLoginAt(LocalDateTime.now());
            userMapper.updateById(user);
            return ApiResponseUtil.success("自动登录成功", userVO, newToken);
        } catch (Exception e) {
            return ApiResponseUtil.error("系统错误");
        }
    }

    @Override
    public ApiResponse<UserVO> getUserInfo(Long userId) {

        User user = userMapper.selectById(userId);

        if (user == null) {
            return ApiResponseUtil.error("用户不存在");
        }

        UserVO userVO = BeanUtil.copyProperties(user, UserVO.class);

        return ApiResponseUtil.success("获取用户信息成功", userVO);
    }

    @Override
    @Transactional
    public ApiResponse<LoginUserVO> updateUserInfo(UpdateUserRequest request) {
        Long userId = UserContext.get().getUserId();

        User user = BeanUtil.copyProperties(request, User.class);
        user.setUpdatedAt(LocalDateTime.now());
        user.setUserId(userId);

        try {
            userMapper.updateById(user);
            return ApiResponseUtil.success("更新成功");
        } catch (Exception e) {
            return ApiResponseUtil.error("更新失败");
        }
    }

    @Override
    public ApiResponse<Map<Long, SimpleUserDTO>> getUserMapByIds(List<Long> authorIds) {

        // 处理空数组的情况
        if (authorIds.isEmpty()) {
            return ApiResponseUtil.success("获取用户信息成功", Collections.emptyMap());
        }

        // 查询用户列表
        Map<Long, User> users = getUsersFromCache(authorIds);

        Map<Long, SimpleUserDTO> userDTOMap = new HashMap<>();
        users.forEach((userId, user) -> {
            SimpleUserDTO userDTO = BeanUtil.copyProperties(user, SimpleUserDTO.class);
            userDTOMap.put(userId, userDTO);
        });
        return ApiResponseUtil.success("获取用户信息成功",  userDTOMap);
    }

    private Map<Long, User> getUsersFromCache(List<Long> authorIds) {
        HashMap<Long, User> result = new HashMap<>();
        List<Long> uncachedIds = new ArrayList<>();

        Map<String, Long> keyToIdMap = authorIds.stream().collect(Collectors.toMap(id -> USER_DETAIL + id, id -> id));
        try {
            RBuckets buckets = redissonClient.getBuckets();
            Map<String, User> cache = buckets.get(keyToIdMap.keySet().toArray(new String[0]));
            keyToIdMap.forEach((key, value) -> {
                User user = cache.get(key);
                if (user != null) {
                    result.put(user.getUserId(), user);
                } else {
                    if (redissonClient.getBucket(key).isExists()) {
                        result.put(keyToIdMap.get(key), null);
                    }
                    uncachedIds.add(value);
                }
            });

            RBatch batch = redissonClient.createBatch();
            // 查询未命中的缓存
            if (CollectionUtil.isNotEmpty(uncachedIds)) {
                Set<Long> foundIds = new HashSet<>();
                userMapper.selectByIds(uncachedIds).forEach(user -> {
                    result.put(user.getUserId(), user);
                    foundIds.add(user.getUserId());
                    batch.getBucket(USER_DETAIL + user.getUserId()).setAsync(user, USER_DETAIL_TTL_SECONDS, TimeUnit.SECONDS);
                });

                // 缓存空值
                uncachedIds.forEach(id -> {
                    if (!foundIds.contains(id)) {
                        batch.getBucket(USER_DETAIL + id).setAsync(null, USER_DETAIL_TTL_SECONDS, TimeUnit.SECONDS);

                    }
                });

                batch.execute();
            }
        } catch (Exception e) {
            log.warn(e.getMessage(), e);
            // 缓存失败，直接查数据库
            List<User> questions = userMapper.selectByIds(authorIds);
            return questions.stream().collect(Collectors.toMap(User::getUserId, user -> user));
        }
        return result;
    }

    @Override
    public ApiResponse<List<User>> getUserList(UserQueryParam userQueryParam) {
        Page<User> page = new Page<>(userQueryParam.getPage(), userQueryParam.getPageSize());
        page = lambdaQuery()
                .eq(userQueryParam.getUserId() != null, User::getUserId, userQueryParam.getUserId())
                .eq(userQueryParam.getAccount() != null, User::getAccount, userQueryParam.getAccount())
                .eq(userQueryParam.getUsername() != null, User::getUsername, userQueryParam.getUsername())
                .eq(userQueryParam.getIsBanned() != null, User::getIsBanned, userQueryParam.getIsBanned())
                .eq(userQueryParam.getIsAdmin() != null, User::getIsAdmin, userQueryParam.getIsAdmin())
                .page(page);
        Pagination pagination = new Pagination(userQueryParam.getPage(), userQueryParam.getPageSize(), page.getTotal());
        return ApiResponseUtil.success("获取用户列表成功", page.getRecords(), pagination);

    }

    @Override
    public ApiResponse<AvatarVO> uploadAvatar(MultipartFile file) {
        try {
            ApiResponse<ImageDTO> response = uploadClient.uploadImage(file);
            if (response.getCode() != HttpStatus.OK.value()) {
                return ApiResponseUtil.error(response.getMessage());
            }
            String url = response.getData().getUrl();
            return ApiResponseUtil.success("上传成功", new AvatarVO(url));
        } catch (Exception e) {
            return ApiResponseUtil.error(e.getMessage());
        }
    }

    @Override
    public ApiResponse<EmptyVO> logout() {
        String tokenKey = USER_LOGIN_KEY + UserContext.get().getToken();
        stringRedisTemplate.delete(tokenKey);
        return ApiResponseUtil.success("登出成功");
    }

    @Override
    public ApiResponse<DailyStatistics4User> getUserStatistics() {
        LocalDateTime todayStart = LocalDateTime.of(LocalDate.now(), LocalTime.MIN);
        LocalDateTime todayEnd = LocalDateTime.of(LocalDate.now(), LocalTime.MAX);
        Long totalRegisterCount = lambdaQuery().count();
        Long todayRegisterCount = lambdaQuery()
                .ge(User::getCreatedAt, todayStart)
                .le(User::getCreatedAt, todayEnd)
                .count();
        Long todayLoginCount = lambdaQuery()
                .ge(User::getCreatedAt, todayStart)
                .le(User::getCreatedAt, todayEnd)
                .count();
        DailyStatistics4User dailyStatistics4User = DailyStatistics4User.builder()
                .todayLoginCount(todayLoginCount)
                .todayRegisterCount(todayRegisterCount)
                .totalRegisterCount(totalRegisterCount)
                .build();
        return ApiResponseUtil.success("success",  dailyStatistics4User);
    }
}
