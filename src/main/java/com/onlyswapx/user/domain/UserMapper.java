package com.onlyswapx.user.domain;

import com.onlyswapx.user.dto.UserDetailResponse;
import com.onlyswapx.user.dto.UserSummaryResponse;

public class UserMapper {

    private UserMapper() {}

    public static UserSummaryResponse toSummaryResponse(User user) {
        return UserSummaryResponse.builder()
                .id(user.getId())
                .fullName(user.getFullName())
                .university(user.getUniversity())
                .role(user.getRole())
                .profilePhotoUrl(user.getProfilePhotoUrl())
                .build();
    }

    public static UserDetailResponse toDetailResponse(User user) {
        return UserDetailResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .university(user.getUniversity())
                .career(user.getCareer())
                .creditsBalance(user.getCreditsBalance())
                .role(user.getRole())
                .profilePhotoUrl(user.getProfilePhotoUrl())
                .emailVerified(user.getEmailVerified())
                .build();
    }
}
