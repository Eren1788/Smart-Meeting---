package com.smartmeeting.common.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 会议详情DTO（供前端展示）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MeetingDetailDTO {
    private Long id;
    private String title;
    private String content;
    private Long organizerId;
    private String organizerName;
    private String organizerDepartment;
    private Long roomId;
    private String roomName;
    private String roomLocation;
    private Integer roomCapacity;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime startTime;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime endTime;
    private Integer checkInStatus;
    private Integer status;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    /** 参会人列表 */
    private List<AttendeeInfo> attendees;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AttendeeInfo {
        private Long id;
        private Long userId;
        private String nickname;
        private String department;
        private Integer signStatus;
    }
}
