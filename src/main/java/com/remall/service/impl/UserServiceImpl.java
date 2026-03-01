package com.remall.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.BCrypt;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.remall.common.util.JwtUtils;
import com.remall.dto.LoginDTO;
import com.remall.dto.RegisterDTO;
import com.remall.entity.User;
import com.remall.mapper.UserMapper;
import com.remall.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    private final JwtUtils jwtUtils;
    private final com.remall.service.BalanceLogService balanceLogService;

    @Override
    public Map<String, Object> login(LoginDTO loginDTO) {
        String username = loginDTO.getUsername();
        String password = loginDTO.getPassword();

        // Check if username is email
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        if (StrUtil.contains(username, "@")) {
            queryWrapper.eq(User::getEmail, username);
        } else {
            queryWrapper.eq(User::getUsername, username);
        }

        User user = this.getOne(queryWrapper);
        if (user == null) {
            throw new RuntimeException("User not found");
        }

        boolean passwordMatch = false;
        if (user.getPassword().startsWith("$2a$")) {
            passwordMatch = BCrypt.checkpw(password, user.getPassword());
        } else {
            passwordMatch = password.equals(user.getPassword());
        }

        if (!passwordMatch) {
            throw new RuntimeException("Invalid password");
        }

        if (user.getStatus() != null && user.getStatus() == 1) {
            throw new RuntimeException("Account disabled");
        }

        String token = jwtUtils.generateToken(user.getUsername(), user.getUserId());

        Map<String, Object> result = new HashMap<>();
        result.put("token", token);
        result.put("user", user); // Returning Entity directly is simple for small projects

        return result;
    }

    @Override
    public Map<String, Object> register(RegisterDTO registerDTO) {
        String username = registerDTO.getUsername();
        String password = registerDTO.getPassword();
        String confirmPassword = registerDTO.getConfirmPassword();

        if (!password.equals(confirmPassword)) {
            throw new RuntimeException("Passwords do not match");
        }

        // Check if username exists
        User existingUser = this.getOne(new LambdaQueryWrapper<User>().eq(User::getUsername, username));
        if (existingUser != null) {
            throw new RuntimeException("Username already exists");
        }

        // Check if email exists
        User existingEmail = this.getOne(new LambdaQueryWrapper<User>().eq(User::getEmail, registerDTO.getEmail()));
        if (existingEmail != null) {
            throw new RuntimeException("Email already registered");
        }

        User user = new User();
        user.setUsername(username);
        user.setEmail(registerDTO.getEmail());
        // Hash password
        user.setPassword(BCrypt.hashpw(password));
        user.setStatus(0); // 0: Enabled
        user.setAvatar("https://api.dicebear.com/7.x/avataaars/svg?seed=" + username); // Default avatar

        this.save(user);

        // Auto login
        String token = jwtUtils.generateToken(user.getUsername(), user.getUserId());
        Map<String, Object> result = new HashMap<>();
        result.put("token", token);
        result.put("user", user);

        return result;
    }

    @Override
    public User getByUsername(String username) {
        return this.getOne(new LambdaQueryWrapper<User>().eq(User::getUsername, username));
    }

    @Override
    public User updateProfile(Long userId, com.remall.dto.UserProfileDTO profileDTO) {
        User user = this.getById(userId);
        if (user == null) {
            throw new RuntimeException("User not found");
        }
        user.setNickname(profileDTO.getNickname());
        user.setBio(profileDTO.getBio());
        user.setGender(profileDTO.getGender());
        user.setBirthday(profileDTO.getBirthday());
        this.updateById(user);
        return user;
    }

    @Override
    public String uploadAvatar(Long userId, org.springframework.web.multipart.MultipartFile file) {
        if (file.isEmpty()) {
            throw new RuntimeException("File is empty");
        }

        try {
            // make sure dir exists
            String UPLOAD_DIR = System.getProperty("user.dir") + "/uploads/images/avatars/";
            java.io.File dir = new java.io.File(UPLOAD_DIR);
            if (!dir.exists()) {
                dir.mkdirs();
            }

            String originalFilename = file.getOriginalFilename();
            String extension = originalFilename != null && originalFilename.contains(".")
                    ? originalFilename.substring(originalFilename.lastIndexOf("."))
                    : ".jpg";
            String newFilename = java.util.UUID.randomUUID().toString() + extension;

            java.io.File dest = new java.io.File(dir, newFilename);
            file.transferTo(dest);

            String avatarUrl = "/uploads/images/avatars/" + newFilename;

            // update db
            User user = this.getById(userId);
            if (user != null) {
                user.setAvatar(avatarUrl);
                this.updateById(user);
            }

            return avatarUrl;
        } catch (java.io.IOException e) {
            throw new RuntimeException("Upload failed", e);
        }
    }

    @org.springframework.transaction.annotation.Transactional(rollbackFor = Exception.class)
    @Override
    public java.math.BigDecimal recharge(Long userId, java.math.BigDecimal amount) {
        User user = this.getById(userId);
        if (user == null) {
            throw new RuntimeException("User not found");
        }
        if (user.getBalance() == null) {
            user.setBalance(amount);
        } else {
            user.setBalance(user.getBalance().add(amount));
        }
        this.updateById(user);

        // 记录充值日志 (type 0 = 充值)
        balanceLogService.addLog(userId, amount, 0, null, null,
                "账户余额充值", user.getBalance());

        return user.getBalance();
    }

    @Override
    public java.math.BigDecimal getBalance(Long userId) {
        User user = this.getById(userId);
        if (user == null) {
            throw new RuntimeException("User not found");
        }
        return user.getBalance() == null ? java.math.BigDecimal.ZERO : user.getBalance();
    }

    @Override
    public String becomeSeller(Long userId) {
        User user = this.getById(userId);
        if (user == null) {
            throw new RuntimeException("User not found");
        }
        if ("SELLER".equals(user.getRole())) {
            throw new RuntimeException("User is already a seller");
        }
        user.setRole("SELLER");
        this.updateById(user);

        return jwtUtils.generateToken(user.getUsername(), user.getUserId());
    }
}
