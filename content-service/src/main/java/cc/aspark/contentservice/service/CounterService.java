package cc.aspark.contentservice.service;

import cc.aspark.contentservice.model.base.NoteStats;
import cc.aspark.contentservice.model.base.UserActions;

import java.util.List;
import java.util.Map;

public interface CounterService {
    boolean toggleLike(Long noteId, Long userId);
    boolean toggleCollect(Long noteId, Long userId);
    Map<Long, NoteStats> batchGetStats(List<Long> noteIds);
    Map<Long, UserActions> batchGetUserActions(List<Long> noteIds, Long userId);
}
