package com.smartmeeting.common.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 智能推荐查询条件DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SmartRecommendDTO {
    private Integer requiredCapacity;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime startTime;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime endTime;
    private List<Long> requiredDeviceIds;
}
