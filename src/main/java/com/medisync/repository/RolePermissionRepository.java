package com.medisync.repository;

import com.medisync.model.RolePermission;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface RolePermissionRepository extends JpaRepository<RolePermission, Long> {
    Optional<RolePermission> findByRoleIgnoreCase(String role);
    boolean existsByRoleIgnoreCase(String role);
}
