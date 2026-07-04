package com.onlyswapx.user.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class UserSummaryResponse {
    private Long id;
    private String fullName;
    private String university;
    private String role;
    private String profilePhotoUrl;
}
