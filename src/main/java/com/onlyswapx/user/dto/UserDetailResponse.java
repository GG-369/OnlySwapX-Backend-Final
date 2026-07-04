package com.onlyswapx.user.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class UserDetailResponse {
    private Long id;
    private String email;
    private String fullName;
    private String university;
    private String career;
    private Integer creditsBalance;
    private String role;
    private String profilePhotoUrl;
    private Boolean emailVerified;
}
