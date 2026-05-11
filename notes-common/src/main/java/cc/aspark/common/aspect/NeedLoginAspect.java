package cc.aspark.common.aspect;

import cc.aspark.common.context.UserContext;
import cc.aspark.common.utils.ApiResponseUtil;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;

@Aspect
public class NeedLoginAspect {

    @Around("@annotation(cc.aspark.common.anno.NeedLogin)")
    public Object around(ProceedingJoinPoint joinPoint) throws Throwable {

        if (!UserContext.get().isLogin()) {
            return ApiResponseUtil.error("用户未登录");
        }

        if (UserContext.get().getUserId() == null) {
            return ApiResponseUtil.error("用户 ID 异常");
        }
        return joinPoint.proceed();
    }
}
