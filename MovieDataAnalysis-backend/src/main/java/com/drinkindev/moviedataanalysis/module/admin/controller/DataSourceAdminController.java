package com.drinkindev.moviedataanalysis.module.admin.controller;

import com.drinkindev.moviedataanalysis.common.api.ApiResponse;
import com.drinkindev.moviedataanalysis.common.page.PageResponse;
import com.drinkindev.moviedataanalysis.common.vo.IdVO;
import com.drinkindev.moviedataanalysis.module.admin.dto.DataSourceCreateRequest;
import com.drinkindev.moviedataanalysis.module.admin.dto.DataSourceUpdateRequest;
import com.drinkindev.moviedataanalysis.module.admin.service.DataSourceConfigService;
import com.drinkindev.moviedataanalysis.module.admin.vo.DataSourceVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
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
@RequestMapping("/api/v1/admin/data-sources")
public class DataSourceAdminController {

    private final DataSourceConfigService dataSourceConfigService;

    @GetMapping
    public ApiResponse<PageResponse<DataSourceVO>> pageDataSources(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long pageNo,
            @RequestParam(required = false) Long pageSize) {
        return ApiResponse.success(dataSourceConfigService.pageDataSources(keyword, status, pageNo, pageSize));
    }

    @PostMapping
    public ApiResponse<IdVO> createDataSource(@Valid @RequestBody DataSourceCreateRequest request) {
        return ApiResponse.success(new IdVO(dataSourceConfigService.createDataSource(request)));
    }

    @PutMapping("/{sourceId}")
    public ApiResponse<Void> updateDataSource(
            @PathVariable Long sourceId,
            @Valid @RequestBody DataSourceUpdateRequest request) {
        dataSourceConfigService.updateDataSource(sourceId, request);
        return ApiResponse.success();
    }

    @PostMapping("/{sourceId}/enable")
    public ApiResponse<Void> enableDataSource(@PathVariable Long sourceId) {
        dataSourceConfigService.enableDataSource(sourceId);
        return ApiResponse.success();
    }

    @PostMapping("/{sourceId}/disable")
    public ApiResponse<Void> disableDataSource(@PathVariable Long sourceId) {
        dataSourceConfigService.disableDataSource(sourceId);
        return ApiResponse.success();
    }
}
