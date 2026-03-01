package com.remall.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.remall.entity.UserAddress;
import com.remall.mapper.UserAddressMapper;
import com.remall.service.UserAddressService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UserAddressServiceImpl extends ServiceImpl<UserAddressMapper, UserAddress> implements UserAddressService {

    @Override
    public List<UserAddress> listByUserId(Long userId) {
        return this.list(new LambdaQueryWrapper<UserAddress>()
                .eq(UserAddress::getUserId, userId)
                .eq(UserAddress::getIsDeleted, 0)
                .orderByDesc(UserAddress::getIsDefault)
                .orderByDesc(UserAddress::getCreatedAt));
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public UserAddress createAddress(Long userId, UserAddress address) {
        address.setUserId(userId);
        address.setIsDeleted(0);

        // If it's set as default or it's the first address, we make it default
        long count = this.count(new LambdaQueryWrapper<UserAddress>()
                .eq(UserAddress::getUserId, userId)
                .eq(UserAddress::getIsDeleted, 0));

        if (count == 0) {
            address.setIsDefault(1);
        } else if (address.getIsDefault() != null && address.getIsDefault() == 1) {
            // Need to clear other defaults
            clearDefaultAddress(userId);
        } else {
            address.setIsDefault(0);
        }

        this.save(address);
        return address;
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public UserAddress updateAddress(Long userId, UserAddress address) {
        UserAddress existAddress = this.getById(address.getAddressId());
        if (existAddress == null || !existAddress.getUserId().equals(userId)) {
            throw new RuntimeException("Address not found or no permission");
        }

        if (address.getIsDefault() != null && address.getIsDefault() == 1) {
            clearDefaultAddress(userId);
        }

        this.updateById(address);
        return this.getById(address.getAddressId());
    }

    @Override
    public boolean deleteAddress(Long userId, Integer addressId) {
        UserAddress existAddress = this.getById(addressId);
        if (existAddress == null || !existAddress.getUserId().equals(userId)) {
            throw new RuntimeException("Address not found or no permission");
        }

        existAddress.setIsDeleted(1);
        return this.updateById(existAddress);
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public boolean setDefaultAddress(Long userId, Integer addressId) {
        UserAddress existAddress = this.getById(addressId);
        if (existAddress == null || !existAddress.getUserId().equals(userId)) {
            throw new RuntimeException("Address not found or no permission");
        }

        clearDefaultAddress(userId);

        existAddress.setIsDefault(1);
        return this.updateById(existAddress);
    }

    private void clearDefaultAddress(Long userId) {
        LambdaUpdateWrapper<UserAddress> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(UserAddress::getUserId, userId)
                .set(UserAddress::getIsDefault, 0);
        this.update(updateWrapper);
    }
}
