package com.csu.cityuavdtcs.controller;

import com.csu.cityuavdtcs.annotation.OperationLog;
import com.csu.cityuavdtcs.common.Result;
import com.csu.cityuavdtcs.entity.SysUser;
import com.csu.cityuavdtcs.mapper.SysUserMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import com.csu.cityuavdtcs.utils.LocalStorageUtil;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/user")
public class UserController {
    private final SysUserMapper sysUserMapper;

    private final LocalStorageUtil localStorageUtil;

    @Value("${upload.access-url-base:}")
    private String uploadAccessUrlBase;

    public UserController(SysUserMapper sysUserMapper, LocalStorageUtil localStorageUtil) {
        this.sysUserMapper = sysUserMapper;
        this.localStorageUtil = localStorageUtil;
    }

    @GetMapping("/info")
    public Result<SysUser> getUserInfo(HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");
            SysUser user = sysUserMapper.selectById(userId);
            return Result.success(user);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/profile")
    @OperationLog(action = "UPDATE", module = "USER", description = "更新了个人信息")
    public Result<Void> updateProfile(@RequestBody SysUser user, HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");
            SysUser existing = sysUserMapper.selectById(userId);
            if (existing == null) {
                return Result.error("用户不存在");
            }

            // 更新可修改的字段
            if (user.getUsername() != null) {
                String newUsername = user.getUsername().trim();
                if (newUsername.isEmpty()) {
                    return Result.error("用户名不能为空");
                }
                SysUser conflict = sysUserMapper.selectByUsername(newUsername);
                if (conflict != null && conflict.getId() != null && !conflict.getId().equals(existing.getId())) {
                    return Result.error("用户名已存在");
                }
                existing.setUsername(newUsername);
            }
            if (user.getPhone() != null) {
                existing.setPhone(user.getPhone());
            }
            if (user.getEmail() != null) {
                existing.setEmail(user.getEmail());
            }
            if (user.getAvatar() != null) {
                existing.setAvatar(user.getAvatar());
            }
            if (user.getProvince() != null) {
                existing.setProvince(user.getProvince());
            }
            if (user.getIdCard() != null) {
                existing.setIdCard(user.getIdCard());
            }
            if (user.getIdCardFrontImg() != null) {
                existing.setIdCardFrontImg(user.getIdCardFrontImg());
            }
            if (user.getIdCardBackImg() != null) {
                existing.setIdCardBackImg(user.getIdCardBackImg());
            }
            if (user.getIdCardVerified() != null) {
                existing.setIdCardVerified(user.getIdCardVerified());
            }

            existing.setUpdateTime(LocalDateTime.now());
            sysUserMapper.updateById(existing);
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/verify")
    @OperationLog(action = "UPDATE", module = "USER", description = "提交了身份认证")
    public Result<Void> verifyIdentity(@RequestBody SysUser user, HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");
            SysUser existing = sysUserMapper.selectById(userId);
            if (existing == null) {
                return Result.error("用户不存在");
            }

            // 检查身份证号是否已经提交过（真实环境需要验证）
            if (user.getIdCard() == null || user.getIdCard().isEmpty()) {
                return Result.error("请输入身份证号");
            }
            if (user.getIdCardFrontImg() == null || user.getIdCardFrontImg().isEmpty()) {
                return Result.error("请上传身份证正面照片");
            }
            if (user.getIdCardBackImg() == null || user.getIdCardBackImg().isEmpty()) {
                return Result.error("请上传身份证背面照片");
            }

            // 暂时不验证身份证真伪，只做格式检查
            String idCard = user.getIdCard();
            if (idCard.length() != 18) {
                return Result.error("身份证号格式不正确");
            }

            // 更新用户信息
            existing.setIdCard(idCard);
            existing.setIdCardFrontImg(user.getIdCardFrontImg());
            existing.setIdCardBackImg(user.getIdCardBackImg());
            existing.setIdCardVerified(1); // 直接通过
            if ((existing.getRealName() == null || existing.getRealName().isEmpty()) && user.getRealName() != null) {
                existing.setRealName(user.getRealName());
            }
            if (user.getPhone() != null) {
                existing.setPhone(user.getPhone());
            }
            existing.setUpdateTime(LocalDateTime.now());
            sysUserMapper.updateById(existing);

            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/enterprise-verify")
    @OperationLog(action = "UPDATE", module = "USER", description = "提交了企业认证")
    public Result<Void> verifyEnterprise(@RequestBody SysUser user, HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");
            SysUser existing = sysUserMapper.selectById(userId);
            if (existing == null) {
                return Result.error("用户不存在");
            }

            boolean companyEmpty = user.getCompanyName() == null || user.getCompanyName().isEmpty();
            boolean licenseEmpty = user.getBusinessLicense() == null || user.getBusinessLicense().isEmpty();
            boolean employeeEmpty = user.getEmployeeId() == null || user.getEmployeeId().isEmpty();

            // 允许用户清空企业认证信息（不做审核）
            if (companyEmpty && licenseEmpty && employeeEmpty) {
                existing.setCompanyName("");
                existing.setBusinessLicense("");
                existing.setEmployeeId("");
                existing.setEnterpriseVerified(0);
                existing.setEnterpriseVerifyRemark(null);
                existing.setUpdateTime(LocalDateTime.now());
                sysUserMapper.updateById(existing);
                return Result.success();
            }

            if (user.getCompanyName() == null || user.getCompanyName().isEmpty()) {
                return Result.error("请输入企业名称");
            }
            if (user.getBusinessLicense() == null || user.getBusinessLicense().isEmpty()) {
                return Result.error("请上传营业执照");
            }
            if (user.getEmployeeId() == null || user.getEmployeeId().isEmpty()) {
                return Result.error("请输入工号");
            }

            // 更新企业认证信息
            existing.setCompanyName(user.getCompanyName());
            existing.setBusinessLicense(user.getBusinessLicense());
            existing.setEmployeeId(user.getEmployeeId());
            existing.setEnterpriseVerified(1); // 直接通过
            existing.setEnterpriseVerifyRemark("系统自动通过");
            if (existing.getUserType() != null && existing.getUserType() == 1) {
                existing.setUserType(2);
            }

            // 可选更新
            if ((existing.getRealName() == null || existing.getRealName().isEmpty()) && user.getRealName() != null) {
                existing.setRealName(user.getRealName());
            }
            if (user.getIdCard() != null) existing.setIdCard(user.getIdCard());
            if (user.getPhone() != null) existing.setPhone(user.getPhone());
            if (user.getCreditCode() != null) existing.setCreditCode(user.getCreditCode());
            if (user.getAddress() != null) existing.setAddress(user.getAddress());
            if (user.getLegalPerson() != null) existing.setLegalPerson(user.getLegalPerson());

            existing.setUpdateTime(LocalDateTime.now());
            sysUserMapper.updateById(existing);

            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/avatar/upload")
    public Result<Map<String, String>> uploadAvatar(@RequestParam("file") MultipartFile file, HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");
            if (userId == null) {
                return Result.error("未登录");
            }
            if (file == null || file.isEmpty()) {
                return Result.error("文件不能为空");
            }

            String contentType = file.getContentType();
            if (contentType == null || !contentType.startsWith("image/")) {
                return Result.error("只能上传图片文件");
            }
            String originalFilename = file.getOriginalFilename() == null ? "file" : file.getOriginalFilename();
            String relativePath = localStorageUtil.upload(file.getInputStream(), file.getSize(), originalFilename, "avatar");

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
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/list/page")
    public Result<Object> listPage(@RequestParam(defaultValue = "1") int page,
                                   @RequestParam(defaultValue = "10") int size,
                                   @RequestParam(required = false) String keyword,
                                   @RequestParam(required = false) Integer userType,
                                   HttpServletRequest request) {
        try {
            Integer currentUserType = (Integer) request.getAttribute("userType");
            if (currentUserType != 3) {
                return Result.error("无权访问");
            }

            int safePage = Math.max(page, 1);
            int safeSize = Math.min(Math.max(size, 1), 100);
            int offset = (safePage - 1) * safeSize;

            Long total = sysUserMapper.countByQuery(userType, keyword);
            java.util.List<SysUser> pageList = sysUserMapper.selectPageByQuery(userType, keyword, offset, safeSize);

            java.util.Map<String, Object> result = new java.util.HashMap<>();
            result.put("list", pageList);
            result.put("total", total == null ? 0 : total);
            result.put("page", safePage);
            result.put("size", safeSize);

            return Result.success(result);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }
}
