package com.smartmeeting.notice.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartmeeting.common.entity.NoticeEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface NoticeMapper extends BaseMapper<NoticeEntity> {

    /**
     * 查询用户的未读通知
     */
    @Select("SELECT * FROM sys_notice WHERE target_user_id = #{userId} AND is_read = 0 ORDER BY create_time DESC")
    List<NoticeEntity> selectUnreadByUserId(@Param("userId") Long userId);

    /**
     * 标记所有通知为已读
     */
    @Update("UPDATE sys_notice SET is_read = 1 WHERE target_user_id = #{userId} AND is_read = 0")
    int readAllByUserId(@Param("userId") Long userId);
}
