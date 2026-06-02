package com.smartmeeting.common.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 智能推荐结果DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RecommendResultDTO {
    private Long id;
    private String name;
    private Integer capacity;
    private String location;
    private Integer status;
    private boolean available;
}
