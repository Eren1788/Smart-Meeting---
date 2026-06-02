package com.smartmeeting.booking.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartmeeting.common.entity.UserEntity;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface BookingUserMapper extends BaseMapper<UserEntity> {
}
