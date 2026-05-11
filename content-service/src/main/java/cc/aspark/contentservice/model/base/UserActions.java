package cc.aspark.contentservice.model.base;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserActions {
    private boolean isLiked;
    private boolean isCollected;
}