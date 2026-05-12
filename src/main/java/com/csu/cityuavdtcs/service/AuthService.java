package com.csu.cityuavdtcs.service;

import com.csu.cityuavdtcs.dto.LoginRequest;
import com.csu.cityuavdtcs.dto.LoginResponse;
import com.csu.cityuavdtcs.dto.RegisterRequest;
import com.csu.cityuavdtcs.entity.SysUser;

public interface AuthService {
    LoginResponse login(LoginRequest request);
    void register(RegisterRequest request);
    SysUser getCurrentUser(String token);
    void updateProfile(Long userId, SysUser user);
    void changePassword(Long userId, String oldPassword, String newPassword);
    void updateFirstLogin(Long userId);
}
