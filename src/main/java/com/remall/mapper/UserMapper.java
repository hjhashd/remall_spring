package com.remall.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.remall.entity.User;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface UserMapper extends BaseMapper<User> {
}
