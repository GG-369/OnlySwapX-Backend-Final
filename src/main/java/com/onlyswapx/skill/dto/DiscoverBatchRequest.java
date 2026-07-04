package com.onlyswapx.skill.dto;

import lombok.Getter;

import java.util.List;

@Getter
public class DiscoverBatchRequest {
    private List<Long> skillIds;
}
