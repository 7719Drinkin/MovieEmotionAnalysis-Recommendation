package com.drinkindev.moviedataanalysis.module.user.service;

import com.drinkindev.moviedataanalysis.common.page.PageResponse;
import com.drinkindev.moviedataanalysis.module.user.dto.ChangePasswordRequest;
import com.drinkindev.moviedataanalysis.module.user.dto.UpdateProfileRequest;
import com.drinkindev.moviedataanalysis.module.user.vo.UserProfileVO;
import com.drinkindev.moviedataanalysis.module.user.vo.UserRatingVO;
import com.drinkindev.moviedataanalysis.module.user.vo.UserReviewVO;

public interface UserCenterService {

    UserProfileVO getProfile();

    UserProfileVO updateProfile(UpdateProfileRequest request);

    void changePassword(ChangePasswordRequest request);

    PageResponse<UserReviewVO> pageMyReviews(String auditStatus, Long pageNo, Long pageSize);

    PageResponse<UserRatingVO> pageMyRatings(Long pageNo, Long pageSize);
}
