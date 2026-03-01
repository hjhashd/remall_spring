package com.remall.service;

import com.remall.dto.RegisterDTO;

import com.baomidou.mybatisplus.extension.service.IService;
import com.remall.dto.LoginDTO;
import com.remall.entity.User;

import java.util.Map;

public interface UserService extends IService<User> {
    /**
     * User Login
     * 
     * @param loginDTO Login parameters
     * @return Map containing token and user info
     */
    Map<String, Object> login(LoginDTO loginDTO);

    /**
     * User Registration
     *
     * @param registerDTO Registration details
     * @return Map containing token and user info (auto-login)
     */
    Map<String, Object> register(RegisterDTO registerDTO);

    User getByUsername(String username);

    User updateProfile(Long userId, com.remall.dto.UserProfileDTO profileDTO);

    String uploadAvatar(Long userId, org.springframework.web.multipart.MultipartFile file);

    java.math.BigDecimal recharge(Long userId, java.math.BigDecimal amount);

    java.math.BigDecimal getBalance(Long userId);

    /**
     * Become a seller
     * 
     * @param userId
     * @return New token
     */
    String becomeSeller(Long userId);
}
