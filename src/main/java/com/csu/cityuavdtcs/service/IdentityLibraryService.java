package com.csu.cityuavdtcs.service;

import com.csu.cityuavdtcs.entity.IdentityLibrary;

import java.util.List;

public interface IdentityLibraryService {
    IdentityLibrary create(IdentityLibrary identityLibrary);
    IdentityLibrary update(IdentityLibrary identityLibrary);
    void delete(Long id);
    IdentityLibrary getById(Long id);
    List<IdentityLibrary> getByUserId(Long userId);
    List<IdentityLibrary> list(IdentityLibrary identityLibrary);
    void setDefaultIdentity(Long userId, Long id);
    IdentityLibrary getDefaultIdentity(Long userId);
    void verifyIdentity(Long id, String status, String remark);
}
