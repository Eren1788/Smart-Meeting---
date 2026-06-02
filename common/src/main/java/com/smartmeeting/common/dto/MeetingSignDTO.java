package com.smartmeeting.common.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 会议签到请求DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MeetingSignDTO {
    private Long meetingId;
}
