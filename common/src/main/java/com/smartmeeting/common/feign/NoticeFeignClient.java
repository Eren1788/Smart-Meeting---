package com.smartmeeting.common.feign;

import com.smartmeeting.common.dto.NoticeDTO;
import com.smartmeeting.common.dto.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * 通知服务 Feign 客户端
 */
@FeignClient(name = "smart-meeting-notice", contextId = "noticeClient")
public interface NoticeFeignClient {

    @PostMapping("/api/notice/inner/send")
    Result<Void> sendNotice(@RequestBody NoticeDTO dto);
}
