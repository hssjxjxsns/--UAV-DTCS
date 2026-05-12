package com.csu.cityuavdtcs.mapper;

import com.csu.cityuavdtcs.entity.IdentityLibrary;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface IdentityLibraryMapper {
    int insert(IdentityLibrary identityLibrary);
    int update(IdentityLibrary identityLibrary);
    int delete(Long id);
    IdentityLibrary getById(Long id);
    List<IdentityLibrary> getByUserId(Long userId);
    List<IdentityLibrary> list(IdentityLibrary identityLibrary);
    void setDefaultIdentity(Long userId, Long id);
    void clearDefaultIdentity(Long userId);
}
