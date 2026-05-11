package cc.aspark.notificationservice.model.dto;

import lombok.Data;

import java.util.List;

@Data
public class ReadMessageBatchRequest {
    private List<Long> messageIds;
}
