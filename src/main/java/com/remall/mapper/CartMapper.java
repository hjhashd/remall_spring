package com.remall.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.remall.entity.Cart;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface CartMapper extends BaseMapper<Cart> {
}
