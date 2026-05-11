package cc.aspark.common.context;

import cc.aspark.common.model.dto.UserInfoDTO;

public class UserContext {

    private final static ThreadLocal<UserInfoDTO> context = new ThreadLocal<>();

    public static void set(UserInfoDTO userToken) {
        context.set(userToken);
    }

    public static UserInfoDTO get() {
        return context.get();
    }

    public static void remove() {
        context.remove();
    }
}
