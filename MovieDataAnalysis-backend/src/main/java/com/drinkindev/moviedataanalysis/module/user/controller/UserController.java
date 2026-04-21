package com.drinkindev.moviedataanalysis.module.user.controller;

import com.drinkindev.moviedataanalysis.common.api.ApiResponse;
import com.drinkindev.moviedataanalysis.common.page.PageResponse;
import com.drinkindev.moviedataanalysis.module.user.dto.ChangePasswordRequest;
import com.drinkindev.moviedataanalysis.module.user.dto.UpdateProfileRequest;
import com.drinkindev.moviedataanalysis.module.user.service.UserCenterService;
import com.drinkindev.moviedataanalysis.module.user.vo.UserProfileVO;
import com.drinkindev.moviedataanalysis.module.user.vo.UserRatingVO;
import com.drinkindev.moviedataanalysis.module.user.vo.UserReviewVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/users/me")
public class UserController {

    private final UserCenterService userCenterService;

    @GetMapping("/profile")
    public ApiResponse<UserProfileVO> getProfile() {
        return ApiResponse.success(userCenterService.getProfile());
    }

    @PutMapping("/profile")
    public ApiResponse<UserProfileVO> updateProfile(@Valid @RequestBody UpdateProfileRequest request) {
        return ApiResponse.success(userCenterService.updateProfile(request));
    }

    @PutMapping("/password")
    public ApiResponse<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        userCenterService.changePassword(request);
        return ApiResponse.success();
    }

    @GetMapping("/reviews")
    public ApiResponse<PageResponse<UserReviewVO>> pageMyReviews(
            @RequestParam(required = false) String auditStatus,
            @RequestParam(required = false) Long pageNo,
            @RequestParam(required = false) Long pageSize) {
        return ApiResponse.success(userCenterService.pageMyReviews(auditStatus, pageNo, pageSize));
    }

    @GetMapping("/ratings")
    public ApiResponse<PageResponse<UserRatingVO>> pageMyRatings(
            @RequestParam(required = false) Long pageNo,
            @RequestParam(required = false) Long pageSize) {
        return ApiResponse.success(userCenterService.pageMyRatings(pageNo, pageSize));
    }
}
