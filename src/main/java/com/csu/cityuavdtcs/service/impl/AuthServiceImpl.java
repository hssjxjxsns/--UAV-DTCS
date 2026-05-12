package com.csu.cityuavdtcs.service.impl;

import com.csu.cityuavdtcs.dto.LoginRequest;
import com.csu.cityuavdtcs.dto.LoginResponse;
import com.csu.cityuavdtcs.dto.RegisterRequest;
import com.csu.cityuavdtcs.dto.UserInfo;
import com.csu.cityuavdtcs.entity.SysUser;
import com.csu.cityuavdtcs.mapper.SysUserMapper;
import com.csu.cityuavdtcs.service.AuthService;
import com.csu.cityuavdtcs.utils.JwtUtil;
import org.springframework.beans.BeanUtils;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthServiceImpl implements AuthService {
    private final SysUserMapper userMapper;
    private final JwtUtil jwtUtil;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public AuthServiceImpl(SysUserMapper userMapper, JwtUtil jwtUtil) {
        this.userMapper = userMapper;
        this.jwtUtil = jwtUtil;
    }

    @Override
    public LoginResponse login(LoginRequest request) {
        SysUser user = userMapper.selectByUsername(request.getUsername());
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }
        if (user.getStatus() == 0) {
            throw new RuntimeException("账户已禁用");
        }
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new RuntimeException("密码错误");
        }

        String token = jwtUtil.generateToken(user.getId(), user.getUsername(), user.getUserType());
        UserInfo userInfo = new UserInfo();
        BeanUtils.copyProperties(user, userInfo);

        return new LoginResponse(token, userInfo);
    }

    @Override
    public void register(RegisterRequest request) {
        SysUser existUser = userMapper.selectByUsername(request.getUsername());
        if (existUser != null) {
            throw new RuntimeException("用户名已存在");
        }

        // 如果是管理员注册，验证管理员注册码
        if (request.getUserType() == 3) {
            String adminCode = request.getAdminCode();
            if (adminCode == null || !adminCode.equals("admin")) {
                throw new RuntimeException("管理员注册码不正确");
            }
        }

        // 如果是企业用户，验证必填字段
        if (request.getUserType() == 2) {
            if (request.getCompanyName() == null || request.getCompanyName().isEmpty()) {
                throw new RuntimeException("企业名称不能为空");
            }
            if (request.getCreditCode() == null || request.getCreditCode().isEmpty()) {
                throw new RuntimeException("统一社会信用代码不能为空");
            }
            if (request.getAddress() == null || request.getAddress().isEmpty()) {
                throw new RuntimeException("企业地址不能为空");
            }
            if (request.getLegalPerson() == null || request.getLegalPerson().isEmpty()) {
                throw new RuntimeException("法定代表人不能为空");
            }
        }

        SysUser user = new SysUser();
        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRealName(request.getRealName());
        user.setEmail(request.getEmail());
        user.setPhone(request.getPhone());
        user.setUserType(request.getUserType());

        // 企业用户额外字段
        if (request.getUserType() == 2) {
            user.setCompanyName(request.getCompanyName());
            user.setCreditCode(request.getCreditCode());
            user.setAddress(request.getAddress());
            user.setLegalPerson(request.getLegalPerson());
            user.setEmployeeId(request.getEmployeeId());
            user.setEnterpriseVerified(0); // 默认未认证
        }

        user.setStatus(1);
        userMapper.insert(user);
    }

    @Override
    public SysUser getCurrentUser(String token) {
        Long userId = jwtUtil.getUserIdFromToken(token);
        return userMapper.selectById(userId);
    }

    @Override
    public void updateProfile(Long userId, SysUser user) {
        user.setId(userId);
        userMapper.updateById(user);
    }

    @Override
    public void changePassword(Long userId, String oldPassword, String newPassword) {
        SysUser user = userMapper.selectById(userId);
        if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
            throw new RuntimeException("原密码错误");
        }
        user.setPassword(passwordEncoder.encode(newPassword));
        userMapper.updateById(user);
    }

    @Override
    public void updateFirstLogin(Long userId) {
        SysUser user = userMapper.selectById(userId);
        if (user != null) {
            user.setFirstLogin(0);
            userMapper.updateById(user);
        }
    }
}
