package com.paysense.api;

import com.paysense.domain.Customer;
import com.paysense.domain.FraudReport;
import com.paysense.repo.CustomerRepository;
import com.paysense.repo.FraudReportRepository;
import com.paysense.repo.TransactionRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController @RequestMapping("/api/admin")
public class AdminController {
 public record Overview(long users,long transactions,long openFraudReports){}
 public record UserView(UUID id,String name,String email,String role,boolean active,Instant createdAt){}
 public record ReportView(UUID id,String reporterEmail,String upiId,String scamType,String description,String status,Instant createdAt){}
 public record StatusUpdate(@NotNull Boolean active){}
 private final CustomerRepository customers;private final FraudReportRepository reports;private final TransactionRepository transactions;
 public AdminController(CustomerRepository customers,FraudReportRepository reports,TransactionRepository transactions){this.customers=customers;this.reports=reports;this.transactions=transactions;}
 @GetMapping("/overview") public Overview overview(){return new Overview(customers.count(),transactions.count(),reports.countByStatus("OPEN"));}
 @GetMapping("/users") public List<UserView> users(){return customers.findAll().stream().map(AdminController::userView).toList();}
 @PatchMapping("/users/{id}/status") @Transactional public UserView setUserStatus(@PathVariable UUID id,@Valid @RequestBody StatusUpdate request){Customer c=customers.findById(id).orElseThrow(()->new IllegalArgumentException("User not found."));if(c.getRole().equals("ADMIN")&&!request.active())throw new IllegalArgumentException("Administrator accounts cannot be disabled through this endpoint.");c.setActive(request.active());return userView(c);}
 @GetMapping("/fraud-reports") @Transactional(readOnly=true) public List<ReportView> fraudReports(){return reports.findAll().stream().sorted((a,b)->b.getCreatedAt().compareTo(a.getCreatedAt())).map(AdminController::reportView).toList();}
 @PatchMapping("/fraud-reports/{id}/resolve") @Transactional public ReportView resolve(@PathVariable UUID id){FraudReport report=reports.findById(id).orElseThrow(()->new IllegalArgumentException("Report not found."));report.resolve();return reportView(report);}
 private static UserView userView(Customer c){return new UserView(c.getId(),c.getName(),c.getEmail(),c.getRole(),c.isActive(),c.getCreatedAt());}
 private static ReportView reportView(FraudReport r){return new ReportView(r.getId(),r.getReporterEmail(),r.getUpiId(),r.getScamType(),r.getDescription(),r.getStatus(),r.getCreatedAt());}
}
