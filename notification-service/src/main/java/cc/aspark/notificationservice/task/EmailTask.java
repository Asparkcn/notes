package cc.aspark.notificationservice.task;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
public class EmailTask {
    private String email;
    private String code;
    private OperationType operationType;
    private long timestamp;

    @AllArgsConstructor
    public enum OperationType {
        LOGIN("登录"),
        REGISTER("注册"),
        MODIFY_PASSWORD("修改密码");

        public final String name;
    }
}
