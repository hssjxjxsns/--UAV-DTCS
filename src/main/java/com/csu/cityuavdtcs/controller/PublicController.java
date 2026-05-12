package com.csu.cityuavdtcs.controller;

import com.csu.cityuavdtcs.common.Result;
import com.csu.cityuavdtcs.entity.SysUser;
import com.csu.cityuavdtcs.mapper.AirspaceMapper;
import com.csu.cityuavdtcs.mapper.SysUserMapper;
import com.csu.cityuavdtcs.mapper.UavAircraftMapper;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 公共接口控制器，用于获取公开信息
 */
@RestController
@RequestMapping("/api/public")
public class PublicController {

    private final SysUserMapper sysUserMapper;
    private final UavAircraftMapper aircraftMapper;
    private final AirspaceMapper airspaceMapper;

    public PublicController(SysUserMapper sysUserMapper, UavAircraftMapper aircraftMapper,
                            AirspaceMapper airspaceMapper) {
        this.sysUserMapper = sysUserMapper;
        this.aircraftMapper = aircraftMapper;
        this.airspaceMapper = airspaceMapper;
    }

    /**
     * 根据ID获取用户信息
     */
    @GetMapping("/users/{id}")
    public Result<SysUser> getUserById(@PathVariable Long id) {
        try {
            SysUser user = sysUserMapper.selectById(id);
            if (user == null) {
                return Result.error("用户不存在");
            }
            // 只返回公开信息，不返回敏感信息
            SysUser publicUser = new SysUser();
            publicUser.setId(user.getId());
            publicUser.setUsername(user.getUsername());
            publicUser.setRealName(user.getRealName());
            publicUser.setAvatar(user.getAvatar());
            publicUser.setUserType(user.getUserType());
            publicUser.setCompanyName(user.getCompanyName());
            publicUser.setCreateTime(user.getCreateTime());
            return Result.success(publicUser);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }
}