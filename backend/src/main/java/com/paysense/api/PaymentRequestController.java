package com.paysense.api;

import com.paysense.service.PaymentRequestService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@RestController @RequestMapping("/api/requests")
public class PaymentRequestController {
 public record CreateRequest(@NotBlank @Email @Size(max=254)String payerEmail,@NotNull @DecimalMin("0.01") @Digits(integer=12,fraction=2)BigDecimal amount,@Size(max=200)String note){}
 public record SplitRequest(@NotNull @DecimalMin("0.01") @Digits(integer=12,fraction=2)BigDecimal totalAmount,@NotEmpty @Size(max=10)List<@Email @NotBlank String> participants,@Size(max=200)String note){}
 private final PaymentRequestService service;public PaymentRequestController(PaymentRequestService service){this.service=service;}
 @PostMapping @org.springframework.web.bind.annotation.ResponseStatus(org.springframework.http.HttpStatus.CREATED) public PaymentRequestService.RequestView create(@AuthenticationPrincipal String id,@Valid @RequestBody CreateRequest r){return service.create(UUID.fromString(id),r.payerEmail(),r.amount(),r.note());}
 @GetMapping public List<PaymentRequestService.RequestView> list(@AuthenticationPrincipal String id){return service.list(UUID.fromString(id));}
 @PostMapping("/{requestId}/pay") public PaymentRequestService.RequestView pay(@AuthenticationPrincipal String id,@PathVariable UUID requestId){return service.pay(UUID.fromString(id),requestId);}
 @DeleteMapping("/{requestId}") public PaymentRequestService.RequestView cancel(@AuthenticationPrincipal String id,@PathVariable UUID requestId){return service.cancel(UUID.fromString(id),requestId);}
 @PostMapping("/split") @org.springframework.web.bind.annotation.ResponseStatus(org.springframework.http.HttpStatus.CREATED) public List<PaymentRequestService.RequestView> split(@AuthenticationPrincipal String id,@Valid @RequestBody SplitRequest r){BigDecimal each=r.totalAmount().divide(BigDecimal.valueOf(r.participants().size()),2,java.math.RoundingMode.DOWN);if(each.compareTo(new BigDecimal("0.01"))<0)throw new IllegalArgumentException("Each share must be at least 0.01.");return service.split(UUID.fromString(id),r.totalAmount(),r.participants(),r.note());}
}
