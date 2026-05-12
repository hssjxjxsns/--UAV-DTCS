package com.csu.cityuavdtcs.service.impl;

import com.csu.cityuavdtcs.entity.IdentityLibrary;
import com.csu.cityuavdtcs.mapper.IdentityLibraryMapper;
import com.csu.cityuavdtcs.service.IdentityLibraryService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class IdentityLibraryServiceImpl implements IdentityLibraryService {
    private final IdentityLibraryMapper identityLibraryMapper;

    public IdentityLibraryServiceImpl(IdentityLibraryMapper identityLibraryMapper) {
        this.identityLibraryMapper = identityLibraryMapper;
    }

    @Override
    public IdentityLibrary create(IdentityLibrary identityLibrary) {
        identityLibrary.setVerifyStatus("PENDING");
        identityLibrary.setIsDefault(0);
        identityLibrary.setCreateTime(LocalDateTime.now());
        identityLibrary.setUpdateTime(LocalDateTime.now());
        identityLibraryMapper.insert(identityLibrary);
        return identityLibrary;
    }

    @Override
    public IdentityLibrary update(IdentityLibrary identityLibrary) {
        identityLibrary.setUpdateTime(LocalDateTime.now());
        identityLibraryMapper.update(identityLibrary);
        return identityLibrary;
    }

    @Override
    public void delete(Long id) {
        identityLibraryMapper.delete(id);
    }

    @Override
    public IdentityLibrary getById(Long id) {
        return identityLibraryMapper.getById(id);
    }

    @Override
    public List<IdentityLibrary> getByUserId(Long userId) {
        return identityLibraryMapper.getByUserId(userId);
    }

    @Override
    public List<IdentityLibrary> list(IdentityLibrary identityLibrary) {
        return identityLibraryMapper.list(identityLibrary);
    }

    @Override
    public void setDefaultIdentity(Long userId, Long id) {
        // 先清除所有默认标识
        identityLibraryMapper.clearDefaultIdentity(userId);
        // 设置新的默认身份
        identityLibraryMapper.setDefaultIdentity(userId, id);
    }

    @Override
    public IdentityLibrary getDefaultIdentity(Long userId) {
        List<IdentityLibrary> list = identityLibraryMapper.getByUserId(userId);
        return list.stream()
                .filter(i -> i.getIsDefault() != null && i.getIsDefault() == 1)
                .findFirst()
                .orElse(null);
    }

    @Override
    public void verifyIdentity(Long id, String status, String remark) {
        IdentityLibrary identity = identityLibraryMapper.getById(id);
        if (identity != null) {
            identity.setVerifyStatus(status);
            identity.setVerifyRemark(remark);
            identity.setVerifyTime(LocalDateTime.now());
            identity.setUpdateTime(LocalDateTime.now());
            identityLibraryMapper.update(identity);
        }
    }
}
