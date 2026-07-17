package com.medisync.controller;

import com.medisync.model.PatientOrder;
import com.medisync.repository.PatientOrderRepository;
import com.medisync.service.OrderService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
@CrossOrigin(origins = "*")
public class OrderController {

    @Autowired
    private PatientOrderRepository orderRepository;

    @Autowired
    private OrderService orderService;

    @Autowired
    private com.medisync.service.WorklistFileService worklistFileService;

    @Autowired
    private com.medisync.repository.AuditLogRepository auditLogRepository;

    @GetMapping
    public List<PatientOrder> getAllOrders() {
        return orderRepository.findAll();
    }

    @PostMapping
    public ResponseEntity<?> createOrder(@RequestBody PatientOrder order, HttpServletRequest request) {
        if (orderRepository.existsByAccession(order.getAccession())) {
            return ResponseEntity.badRequest().body("Accession number already exists.");
        }

        String operator = request.getHeader("X-Operator-Username");
        String role = request.getHeader("X-Operator-Role");
        PatientOrder savedOrder = orderService.createOrder(order, request.getRemoteAddr(), operator, role);
        return ResponseEntity.ok(savedOrder);
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateOrder(@PathVariable String id, @RequestBody PatientOrder order, HttpServletRequest request) {
        String operator = request.getHeader("X-Operator-Username");
        String role = request.getHeader("X-Operator-Role");
        PatientOrder updated = orderService.updateOrder(id, order, request.getRemoteAddr(), operator, role);
        if (updated == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteOrder(@PathVariable String id, HttpServletRequest request) {
        String operator = request.getHeader("X-Operator-Username");
        String role = request.getHeader("X-Operator-Role");
        boolean success = orderService.deleteOrder(id, request.getRemoteAddr(), operator, role);
        if (!success) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok().body(java.util.Map.of("message", "Order deleted successfully"));
    }

    @PostMapping("/{id}/resend")
    public ResponseEntity<?> resendOrder(@PathVariable String id, HttpServletRequest request) {
        return orderRepository.findById(id).map(order -> {
            worklistFileService.generateWorklistFiles(order);
            
            // Log manual resend action
            String operator = request.getHeader("X-Operator-Username");
            String role = request.getHeader("X-Operator-Role");
            String op = (operator != null && !operator.trim().isEmpty()) ? operator : "system";
            String r = (role != null && !role.trim().isEmpty()) ? role : "Technician";
            
            com.medisync.model.AuditLog log = new com.medisync.model.AuditLog();
            log.setCategory("CLINICAL");
            log.setOperator(op);
            log.setRole(r);
            log.setDescription("Manual request to resend/regenerate worklist files for Accession: " + order.getAccession());
            log.setTarget(order.getId());
            log.setIpAddress(request.getRemoteAddr());
            log.setSeverity("INFO");
            log.setTimestamp(java.time.OffsetDateTime.now());
            auditLogRepository.save(log);
            
            return ResponseEntity.ok().body(java.util.Map.of("message", "Worklist files regenerated and sent successfully."));
        }).orElse(ResponseEntity.notFound().build());
    }
}
