package cc.aspark.organizationservice.controller;

import cc.aspark.common.model.base.ApiResponse;
import cc.aspark.organizationservice.service.CollectionNoteService;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Positive;
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/collections/note")
@RequiredArgsConstructor
@Validated
public class CollectionNoteController {

    private final CollectionNoteService collectionNoteService;

    @GetMapping
    public ApiResponse<Set<Long>> findUserCollectedNoteIds(
            @NotNull @RequestParam @Positive(message = "userId非法") Long userId,
            @NotNull @RequestParam @Valid List<@Positive(message = "noteIds非法") Long> noteIds) {
        return collectionNoteService.findUserCollectedNoteIds(userId, noteIds);
    }
}
