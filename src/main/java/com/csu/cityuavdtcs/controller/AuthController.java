package com.csu.cityuavdtcs.controller;

import com.csu.cityuavdtcs.common.Result;
import com.csu.cityuavdtcs.dto.LoginRequest;
import com.csu.cityuavdtcs.dto.LoginResponse;
import com.csu.cityuavdtcs.dto.RegisterRequest;
import com.csu.cityuavdtcs.entity.SysUser;
import com.csu.cityuavdtcs.service.AuthService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public Result<LoginResponse> login(@RequestBody LoginRequest request) {
        try {
            LoginResponse response = authService.login(request);
            return Result.success(response);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/register")
    public Result<Void> register(@RequestBody RegisterRequest request) {
        try {
            authService.register(request);
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/user")
    public Result<SysUser> getCurrentUser(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            System.out.println("getCurrentUser called, authHeader: " + (authHeader != null ? authHeader.substring(0, Math.min(20, authHeader.length())) + "..." : "null"));
            if (authHeader == null || authHeader.isEmpty()) {
                return Result.error("未提供认证信息");
            }
            // 去掉 "Bearer " 前缀
            String token = authHeader.startsWith("Bearer ") ? authHeader.substring(7) : authHeader;
            System.out.println("Token extracted, length: " + token.length());
            SysUser user = authService.getCurrentUser(token);
            return Result.success(user);
        } catch (Exception e) {
            System.out.println("Error in getCurrentUser: " + e.getMessage());
            e.printStackTrace();
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/profile")
    public Result<Void> updateProfile(@RequestHeader("Authorization") String token, @RequestBody SysUser user) {
        try {
            Long userId = Long.parseLong(token.replace("Bearer ", "").split("\\.")[0].replace(" ", ""));
            authService.updateProfile(userId, user);
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/password")
    public Result<Void> changePassword(@RequestHeader("Authorization") String token, @RequestBody Map<String, String> params) {
        try {
            // 解析token获取userId (这里简化处理，实际应使用JwtUtil)
            // 假设token解析逻辑与上面getCurrentUser一致，或者直接依赖AuthService内部校验
            // 但AuthService.changePassword需要userId
            // 简单解析: 这里的Token解析看起来很脆弱，最好复用JwtConfig中的逻辑
            // 既然getCurrentUser里已经有了token解析逻辑，我们暂时假设token是合法的
            // 更好的方式是从request attribute中获取userId（如果有拦截器设置的话）

            // 检查是否有AuthInterceptor设置了userId
            // 暂时沿用updateProfile中的简单解析逻辑（虽然这看起来是mock的或者非常简单的token）
             Long userId = null;
             // 尝试从Token解析
             // 注意：这里的Token解析逻辑非常奇怪 (Long.parseLong(token...))，暗示Token可能只是个ID或者特殊格式
             // 如果是JWT，通常需要解码。
             // 让我们看看AuthServiceImpl是怎么实现的，或者拦截器

             // 观察getCurrentUser: authService.getCurrentUser(token)
             // 观察updateProfile: Long.parseLong(...)

             // 为了安全起见，我应该使用与getCurrentUser一致的方式获取User，然后取ID
             SysUser user = authService.getCurrentUser(token.startsWith("Bearer ") ? token.substring(7) : token);
             if (user == null) {
                 return Result.error("无效的Token");
             }

             String oldPassword = params.get("oldPassword");
             String newPassword = params.get("newPassword");

             authService.changePassword(user.getId(), oldPassword, newPassword);
             return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/first-login")
    public Result<Void> updateFirstLogin(@RequestHeader("Authorization") String token) {
        try {
            SysUser user = authService.getCurrentUser(token.startsWith("Bearer ") ? token.substring(7) : token);
            if (user == null) {
                return Result.error("无效的Token");
            }
            authService.updateFirstLogin(user.getId());
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }
}
