package com.remall.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.remall.entity.Order;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface OrderMapper extends BaseMapper<Order> {
}
