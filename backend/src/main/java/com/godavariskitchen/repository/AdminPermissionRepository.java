package com.godavariskitchen.repository;

import com.godavariskitchen.entity.AdminPermission;
import com.godavariskitchen.enums.AdminPermissionModule;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface AdminPermissionRepository extends JpaRepository<AdminPermission, Long> {
    Optional<AdminPermission> findByCodeIgnoreCase(String code);
    List<AdminPermission> findByModuleName(AdminPermissionModule moduleName);
    boolean existsByCodeIgnoreCase(String code);
}