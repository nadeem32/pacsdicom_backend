package com.medisync.controller;

import com.medisync.model.AuditLog;
import com.medisync.model.UserAccount;
import com.medisync.repository.AuditLogRepository;
import com.medisync.repository.UserAccountRepository;
import com.medisync.util.AuditHelper;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
@CrossOrigin(origins = "*")
public class UserController {

    @Autowired
    private UserAccountRepository userRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @GetMapping
    public List<UserAccount> getAllUsers() {
        return userRepository.findAll();
    }

    @PostMapping
    public ResponseEntity<?> createUser(@RequestBody UserAccount user, HttpServletRequest request) {
        if (userRepository.existsByUsername(user.getUsername())) {
            return ResponseEntity.badRequest().body("Username already exists.");
        }
        
        if (user.getEmail() != null && user.getEmail().trim().isEmpty()) {
            user.setEmail(null);
        }
        
        // Save the user
        UserAccount savedUser = userRepository.save(user);

        // Generate Audit Log
        AuditLog log = AuditHelper.createAuditLog(request, "SECURITY", 
                "User account created: " + savedUser.getUsername() + " with role " + savedUser.getRole(), 
                savedUser.getUsername(), "INFO");
        auditLogRepository.save(log);

        return ResponseEntity.ok(savedUser);
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> payload, HttpServletRequest request) {
        String username = payload.get("username");
        String password = payload.get("password");

        if (username == null || password == null) {
            return ResponseEntity.badRequest().body("Username and password are required.");
        }

        Optional<UserAccount> userOpt = userRepository.findByUsername(username);
        if (userOpt.isEmpty()) {
            return ResponseEntity.status(401).body("Invalid username or password.");
        }

        UserAccount user = userOpt.get();
        if (!password.equals(user.getPasswordHash())) {
            return ResponseEntity.status(401).body("Invalid username or password.");
        }

        if (!"Active".equalsIgnoreCase(user.getStatus())) {
            return ResponseEntity.status(403).body("Account is suspended.");
        }

        // Generate Audit Log
        AuditLog log = AuditHelper.createAuditLog(request, "SECURITY", 
                "User login successful: " + user.getUsername() + " (" + user.getRole() + ")", 
                user.getUsername(), "INFO");
        auditLogRepository.save(log);

        return ResponseEntity.ok(user);
    }

    @PostMapping("/change-password")
    public ResponseEntity<?> changePassword(@RequestBody Map<String, String> payload, HttpServletRequest request) {
        String username = payload.get("username");
        String currentPassword = payload.get("currentPassword");
        String newPassword = payload.get("newPassword");

        if (username == null || currentPassword == null || newPassword == null) {
            return ResponseEntity.badRequest().body("Username, current password, and new password are required.");
        }

        Optional<UserAccount> userOpt = userRepository.findByUsername(username);
        if (userOpt.isEmpty()) {
            return ResponseEntity.status(404).body("User not found.");
        }

        UserAccount user = userOpt.get();
        if (!currentPassword.equals(user.getPasswordHash())) {
            return ResponseEntity.status(401).body("Incorrect current password.");
        }

        user.setPasswordHash(newPassword);
        userRepository.save(user);

        // Generate Audit Log
        AuditLog log = AuditHelper.createAuditLog(request, "SECURITY", 
                "User changed password successfully: " + user.getUsername(), 
                user.getUsername(), "WARNING");
        auditLogRepository.save(log);

        return ResponseEntity.ok(Map.of("message", "Password changed successfully."));
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateUser(@PathVariable java.util.UUID id, @RequestBody UserAccount userDetails, HttpServletRequest request) {
        Optional<UserAccount> userOpt = userRepository.findById(id);
        if (userOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        UserAccount user = userOpt.get();
        String oldRole = user.getRole();
        String oldStatus = user.getStatus();

        user.setDisplayName(userDetails.getDisplayName());
        user.setRole(userDetails.getRole());
        
        String newEmail = userDetails.getEmail();
        if (newEmail != null && newEmail.trim().isEmpty()) {
            newEmail = null;
        }
        user.setEmail(newEmail);
        
        user.setPhone(userDetails.getPhone());
        user.setSpecialty(userDetails.getSpecialty());
        user.setStatus(userDetails.getStatus());
        user.setCnicCard(userDetails.getCnicCard());
        user.setAllowedTabs(userDetails.getAllowedTabs());
        user.setAssignedModalities(userDetails.getAssignedModalities());

        if (userDetails.getPasswordHash() != null && !userDetails.getPasswordHash().trim().isEmpty() && !userDetails.getPasswordHash().equals(user.getPasswordHash())) {
            user.setPasswordHash(userDetails.getPasswordHash());
        }

        UserAccount updatedUser = userRepository.save(user);

        // Generate Audit Log
        AuditLog log = AuditHelper.createAuditLog(request, "SECURITY", 
                "User account updated: " + updatedUser.getUsername() + 
                " (Role: " + oldRole + " -> " + updatedUser.getRole() + 
                ", Status: " + oldStatus + " -> " + updatedUser.getStatus() + ")", 
                updatedUser.getUsername(), "INFO");
        auditLogRepository.save(log);

        return ResponseEntity.ok(updatedUser);
    }
}
