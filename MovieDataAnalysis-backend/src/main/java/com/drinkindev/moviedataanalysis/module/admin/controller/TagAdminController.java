package com.drinkindev.moviedataanalysis.module.admin.controller;

import com.drinkindev.moviedataanalysis.common.api.ApiResponse;
import com.drinkindev.moviedataanalysis.common.vo.IdVO;
import com.drinkindev.moviedataanalysis.module.admin.dto.TagUpsertRequest;
import com.drinkindev.moviedataanalysis.module.admin.service.TagAdminService;
import com.drinkindev.moviedataanalysis.module.admin.vo.TagVO;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/admin/tags")
public class TagAdminController {

    private final TagAdminService tagAdminService;

    @GetMapping
    public ApiResponse<List<TagVO>> listTags(@RequestParam(required = false) String tagType) {
        return ApiResponse.success(tagAdminService.listTags(tagType));
    }

    @PostMapping
    public ApiResponse<IdVO> createTag(@Valid @RequestBody TagUpsertRequest request) {
        return ApiResponse.success(tagAdminService.createTag(request));
    }

    @PutMapping("/{tagId}")
    public ApiResponse<Void> updateTag(
            @PathVariable Long tagId,
            @Valid @RequestBody TagUpsertRequest request) {
        tagAdminService.updateTag(tagId, request);
        return ApiResponse.success();
    }

    @DeleteMapping("/{tagId}")
    public ApiResponse<Void> deleteTag(@PathVariable Long tagId) {
        tagAdminService.deleteTag(tagId);
        return ApiResponse.success();
    }
}

