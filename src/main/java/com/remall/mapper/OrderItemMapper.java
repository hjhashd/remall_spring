package com.remall.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.remall.entity.OrderItem;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface OrderItemMapper extends BaseMapper<OrderItem> {
}
