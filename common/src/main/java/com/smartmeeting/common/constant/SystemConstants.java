package com.smartmeeting.common.constant;

/**
 * 系统常量定义
 */
public interface SystemConstants {

    /** 租户请求头 */
    String HEADER_TENANT_ID = "X-Tenant-Id";
    String HEADER_USER_ID = "X-User-Id";
    String HEADER_USER_ROLE = "X-User-Role";

    /** JWT相关 */
    String JWT_SECRET = "SmartMeetingSecretKey2026!@#$%^&*()VeryLongKeyForHS256";
    long JWT_EXPIRATION = 86400000L; // 24小时

    /** 资源类型 */
    String RESOURCE_TYPE_ROOM = "ROOM";
    String RESOURCE_TYPE_CAR = "CAR";
    String RESOURCE_TYPE_TRAINING = "TRAINING";
    String RESOURCE_TYPE_DESK = "DESK";

    /** 资源状态 */
    int RESOURCE_STATUS_AVAILABLE = 1;
    int RESOURCE_STATUS_MAINTENANCE = 0;

    /** 预约状态 */
    int BOOKING_STATUS_OCCUPIED = 0;
    int BOOKING_STATUS_ENDED = 1;
    int BOOKING_STATUS_RELEASED = 2;

    /** 业务类型 */
    String BIZ_TYPE_MEETING = "MEETING";
    String BIZ_TYPE_CAR = "CAR";
    String BIZ_TYPE_TRAINING = "TRAINING";

    /** 会议状态 */
    int MEETING_STATUS_PENDING = 0;
    int MEETING_STATUS_IN_PROGRESS = 1;
    int MEETING_STATUS_ENDED = 2;
    int MEETING_STATUS_RELEASED = 3;

    /** 签到状态 */
    int SIGN_STATUS_UNSIGNED = 0;
    int SIGN_STATUS_SIGNED = 1;

    /** 通知类型 */
    String NOTICE_TYPE_MEETING_INVITE = "MEETING_INVITE";
    String NOTICE_TYPE_MEETING_CANCEL = "MEETING_CANCEL";
    String NOTICE_TYPE_MEETING_UPDATE = "MEETING_UPDATE";
    String NOTICE_TYPE_MEETING_RELEASE = "MEETING_RELEASE";
    String NOTICE_TYPE_SYSTEM = "SYSTEM_NOTICE";

    /** 用户角色 */
    String ROLE_ADMIN = "ADMIN";
    String ROLE_USER = "USER";

    /** 租户状态 */
    int TENANT_STATUS_ACTIVE = 1;
    int TENANT_STATUS_FROZEN = 0;

    /** Redis Key前缀 */
    String REDIS_KEY_USER = "user:";
    String REDIS_KEY_JWT = "jwt:token:";
    String REDIS_KEY_MEETING = "meeting:";
    String REDIS_KEY_HOT_ROOM = "hot:room:ranking";
    String REDIS_LOCK_ROOM_PREFIX = "lock:room:";

    /** MQ配置 */
    String DELAY_EXCHANGE = "meeting.delay.exchange";
    String DELAY_QUEUE = "meeting.delay.queue";
    String DELAY_ROUTING_KEY = "meeting.release.key";
    long DELAY_RELEASE_MINUTES = 15;

    /** AI配置 */
    String AI_SYSTEM_PROMPT = "你是一名专业会议秘书。请提炼：\n1. 核心决议\n2. TODO事项\n3. 责任人\n4. 时间节点";
    int AI_MAX_CHARS = 5000;
}
