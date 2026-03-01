package com.remall.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.remall.entity.UserAddress;

import java.util.List;

/**
 * 用户地址服务接口
 */
public interface UserAddressService extends IService<UserAddress> {

    /**
     * 获取当前用的所有收货地址
     *
     * @param userId 当前用户ID
     * @return 地址列表
     */
    List<UserAddress> listByUserId(Long userId);

    /**
     * 创建新地址
     */
    UserAddress createAddress(Long userId, UserAddress address);

    /**
     * 更新地址
     */
    UserAddress updateAddress(Long userId, UserAddress address);

    /**
     * 删除地址（软删除）
     */
    boolean deleteAddress(Long userId, Integer addressId);

    /**
     * 设为默认地址
     */
    boolean setDefaultAddress(Long userId, Integer addressId);
}
