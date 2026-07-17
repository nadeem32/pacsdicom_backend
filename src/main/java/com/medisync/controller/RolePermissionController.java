package com.medisync.controller;

import com.medisync.model.AuditLog;
import com.medisync.model.RolePermission;
import com.medisync.repository.AuditLogRepository;
import com.medisync.repository.RolePermissionRepository;
import com.medisync.util.AuditHelper;
import jakarta.annotation.PostConstruct;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/role-permissions")
@CrossOrigin(origins = "*")
public class RolePermissionController {

    @Autowired
    private RolePermissionRepository rolePermissionRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @PostConstruct
    public void initDefaultPermissions() {
        if (rolePermissionRepository.count() == 0) {
            RolePermission adminPerm = new RolePermission();
            adminPerm.setRole("Administrator");
            adminPerm.setAllowedTabs("dashboard,users,modalities,patients,machines,dicomTags,cpts,links,mwlConfigs,routing,orders,studies,mwl,pacs,reporting,rolePermissions,audits,changePassword,performScan");
            rolePermissionRepository.save(adminPerm);

            // Seed Receptionist
            RolePermission recPerm = new RolePermission();
            recPerm.setRole("Receptionist");
            recPerm.setAllowedTabs("dashboard,patients,orders,changePassword,performScan");
            rolePermissionRepository.save(recPerm);

            // Seed Radiologist
            RolePermission radPerm = new RolePermission();
            radPerm.setRole("Radiologist");
            radPerm.setAllowedTabs("dashboard,studies,pacs,reporting,changePassword");
            rolePermissionRepository.save(radPerm);

            // Seed Technician
            RolePermission techPerm = new RolePermission();
            techPerm.setRole("Technician");
            techPerm.setAllowedTabs("dashboard,modalities,patients,mwlConfigs,orders,studies,mwl,pacs,changePassword,performScan");
            rolePermissionRepository.save(techPerm);

            // Seed Referring Physician
            RolePermission refPerm = new RolePermission();
            refPerm.setRole("Referring Physician");
            refPerm.setAllowedTabs("dashboard,patients,orders,changePassword");
            rolePermissionRepository.save(refPerm);
        } else {
            // Ensure Administrator has access to dicomTags and performScan tabs
            Optional<RolePermission> adminOpt = rolePermissionRepository.findByRoleIgnoreCase("Administrator");
            if (adminOpt.isPresent()) {
                RolePermission admin = adminOpt.get();
                String allowed = admin.getAllowedTabs();
                boolean changed = false;
                if (allowed != null && !allowed.contains("dicomTags")) {
                    allowed += ",dicomTags";
                    changed = true;
                }
                if (allowed != null && !allowed.contains("performScan")) {
                    allowed += ",performScan";
                    changed = true;
                }
                if (changed) {
                    admin.setAllowedTabs(allowed);
                    rolePermissionRepository.save(admin);
                }
            }

            // Ensure Receptionist has access to performScan tab
            Optional<RolePermission> recOpt = rolePermissionRepository.findByRoleIgnoreCase("Receptionist");
            if (recOpt.isPresent()) {
                RolePermission rec = recOpt.get();
                String allowed = rec.getAllowedTabs();
                if (allowed != null && !allowed.contains("performScan")) {
                    rec.setAllowedTabs(allowed + ",performScan");
                    rolePermissionRepository.save(rec);
                }
            }

            // Ensure Technician has access to performScan tab
            Optional<RolePermission> techOpt = rolePermissionRepository.findByRoleIgnoreCase("Technician");
            if (techOpt.isPresent()) {
                RolePermission tech = techOpt.get();
                String allowed = tech.getAllowedTabs();
                if (allowed != null && !allowed.contains("performScan")) {
                    tech.setAllowedTabs(allowed + ",performScan");
                    rolePermissionRepository.save(tech);
                }
            }
        }

        // Migration: Ensure all roles in the database (including custom ones) have access to the dashboard
        List<RolePermission> allPerms = rolePermissionRepository.findAll();
        for (RolePermission perm : allPerms) {
            String allowed = perm.getAllowedTabs();
            if (allowed != null && !allowed.contains("dashboard")) {
                perm.setAllowedTabs("dashboard," + allowed);
                rolePermissionRepository.save(perm);
            }
        }
    }

    @GetMapping
    public List<RolePermission> getAllPermissions() {
        return rolePermissionRepository.findAll();
    }

    @GetMapping("/role/{role}")
    public ResponseEntity<?> getPermissionsByRole(@PathVariable String role) {
        return rolePermissionRepository.findByRoleIgnoreCase(role)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<?> savePermission(@RequestBody RolePermission rolePermission, HttpServletRequest request) {
        if (rolePermission.getRole() == null || rolePermission.getRole().trim().isEmpty()) {
            return ResponseEntity.badRequest().body("Role name is required.");
        }

        // Clean role name
        rolePermission.setRole(rolePermission.getRole().trim());

        // Check if updating or creating
        Optional<RolePermission> existing = rolePermissionRepository.findByRoleIgnoreCase(rolePermission.getRole());
        RolePermission saved;
        if (existing.isPresent()) {
            RolePermission toUpdate = existing.get();
            toUpdate.setAllowedTabs(rolePermission.getAllowedTabs());
            saved = rolePermissionRepository.save(toUpdate);
        } else {
            saved = rolePermissionRepository.save(rolePermission);
        }

        // Generate Audit Log
        AuditLog log = AuditHelper.createAuditLog(request, "SECURITY", 
                "Role permissions configured: " + saved.getRole() + " -> Allowed Tabs: " + saved.getAllowedTabs(), 
                saved.getRole(), "INFO");
        auditLogRepository.save(log);

        return ResponseEntity.ok(saved);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deletePermission(@PathVariable Long id, HttpServletRequest request) {
        Optional<RolePermission> existing = rolePermissionRepository.findById(id);
        if (existing.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        RolePermission rule = existing.get();
        // Prevent deleting Administrator configuration to avoid lockouts
        if ("Administrator".equalsIgnoreCase(rule.getRole())) {
            return ResponseEntity.badRequest().body("Cannot delete Administrator role permissions.");
        }

        rolePermissionRepository.deleteById(id);

        // Generate Audit Log
        AuditLog log = AuditHelper.createAuditLog(request, "SECURITY", 
                "Role permissions deleted: " + rule.getRole(), 
                rule.getRole(), "WARNING");
        auditLogRepository.save(log);

        return ResponseEntity.ok().body(java.util.Map.of("message", "Role permissions deleted successfully."));
    }
}
