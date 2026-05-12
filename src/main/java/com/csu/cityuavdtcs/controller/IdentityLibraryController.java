package com.csu.cityuavdtcs.controller;

import com.csu.cityuavdtcs.annotation.OperationLog;
import com.csu.cityuavdtcs.common.Result;
import com.csu.cityuavdtcs.entity.IdentityLibrary;
import com.csu.cityuavdtcs.service.IdentityLibraryService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import com.csu.cityuavdtcs.utils.LocalStorageUtil;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/identity")
public class IdentityLibraryController {
    private final IdentityLibraryService identityLibraryService;

    private final LocalStorageUtil localStorageUtil;

    @Value("${upload.access-url-base:}")
    private String uploadAccessUrlBase;

    public IdentityLibraryController(IdentityLibraryService identityLibraryService, LocalStorageUtil localStorageUtil) {
        this.identityLibraryService = identityLibraryService;
        this.localStorageUtil = localStorageUtil;
    }

    @PostMapping("/upload")
    public Result<Map<String, String>> upload(@RequestParam("file") MultipartFile file, HttpServletRequest request) {
        try {
            if (file.isEmpty()) {
                return Result.error("文件不能为空");
            }

            // 验证文件类型
            String contentType = file.getContentType();
            if (contentType == null || !contentType.startsWith("image/")) {
                return Result.error("只能上传图片文件");
            }

            String originalFilename = file.getOriginalFilename() == null ? "file" : file.getOriginalFilename();

            // 上传到本地存储
            String relativePath = localStorageUtil.upload(file.getInputStream(), file.getSize(), originalFilename, "identity");

            // 构建完整 URL
            String fullUrl;
            if (uploadAccessUrlBase != null && !uploadAccessUrlBase.isEmpty()) {
                // 生产环境：使用配置的完整基础 URL
                String baseUrl = uploadAccessUrlBase.endsWith("/") ? uploadAccessUrlBase.substring(0, uploadAccessUrlBase.length() - 1) : uploadAccessUrlBase;
                fullUrl = baseUrl + relativePath;
            } else {
                // 开发环境：基于请求的 origin 构建
                String scheme = request.getScheme();
                String serverName = request.getServerName();
                int serverPort = request.getServerPort();
                String baseUrl = scheme + "://" + serverName + (serverPort == 80 || serverPort == 443 ? "" : ":" + serverPort);
                fullUrl = baseUrl + relativePath;
            }

            Map<String, String> result = new HashMap<>();
            result.put("url", fullUrl);
            return Result.success(result);
        } catch (IOException e) {
            return Result.error("文件上传失败: " + e.getMessage());
        }
    }

    @PostMapping
    @OperationLog(action = "CREATE", module = "IDENTITY", description = "创建了身份")
    public Result<IdentityLibrary> create(@RequestBody IdentityLibrary identityLibrary, HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");
            identityLibrary.setUserId(userId);
            return Result.success(identityLibraryService.create(identityLibrary));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/{id}")
    @OperationLog(action = "UPDATE", module = "IDENTITY", description = "更新了身份")
    public Result<IdentityLibrary> update(@PathVariable Long id, @RequestBody IdentityLibrary identityLibrary, HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");

            // 检查权限：只能修改自己的身份
            IdentityLibrary existing = identityLibraryService.getById(id);
            if (existing == null) {
                return Result.error("身份不存在");
            }
            if (!existing.getUserId().equals(userId)) {
                return Result.error("无权修改该身份");
            }

            identityLibrary.setId(id);
            identityLibrary.setUserId(userId);
            return Result.success(identityLibraryService.update(identityLibrary));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    @OperationLog(action = "DELETE", module = "IDENTITY", description = "删除了身份")
    public Result<Void> delete(@PathVariable Long id, HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");

            // 检查权限：只能删除自己的身份
            IdentityLibrary existing = identityLibraryService.getById(id);
            if (existing == null) {
                return Result.error("身份不存在");
            }
            if (!existing.getUserId().equals(userId)) {
                return Result.error("无权删除该身份");
            }

            identityLibraryService.delete(id);
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/{id}")
    public Result<IdentityLibrary> getById(@PathVariable Long id, HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");

            IdentityLibrary identity = identityLibraryService.getById(id);
            if (identity == null) {
                return Result.error("身份不存在");
            }

            // 检查权限：只能查看自己的身份
            if (!identity.getUserId().equals(userId)) {
                return Result.error("无权查看该身份");
            }

            return Result.success(identity);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/list")
    public Result<List<IdentityLibrary>> getList(HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");
            return Result.success(identityLibraryService.getByUserId(userId));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/default")
    public Result<IdentityLibrary> getDefaultIdentity(HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");
            IdentityLibrary identity = identityLibraryService.getDefaultIdentity(userId);
            if (identity == null) {
                return Result.error("未设置默认身份");
            }
            return Result.success(identity);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/{id}/default")
    public Result<Void> setDefault(@PathVariable Long id, HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");

            // 检查权限：只能设置自己的身份为默认
            IdentityLibrary identity = identityLibraryService.getById(id);
            if (identity == null) {
                return Result.error("身份不存在");
            }
            if (!identity.getUserId().equals(userId)) {
                return Result.error("无权设置该身份");
            }

            identityLibraryService.setDefaultIdentity(userId, id);
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/{id}/verify")
    @OperationLog(action = "APPROVE", module = "IDENTITY")
    public Result<Void> verify(@PathVariable Long id, @RequestParam String status, @RequestParam(required = false) String remark, HttpServletRequest request) {
        try {
            Integer userType = (Integer) request.getAttribute("userType");

            // 只有管理员可以认证身份
            if (userType != 3) {
                return Result.error("无权进行认证");
            }

            identityLibraryService.verifyIdentity(id, status, remark);
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }
}
