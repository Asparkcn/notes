package cc.aspark.contentservice.model.base;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class NoteStats {
    private Integer likeCount;
    private Integer collectCount;
    private Integer commentCount;
}