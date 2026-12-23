package com.paysense.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity @Table(name="payment_requests",indexes={@Index(columnList="requester_id,created_at"),@Index(columnList="payer_email,status")})
public class PaymentRequest {
 @Id private UUID id=UUID.randomUUID();
 @ManyToOne(optional=false,fetch=FetchType.LAZY) @JoinColumn(name="requester_id",nullable=false) private Customer requester;
 @Column(name="payer_email",length=254) private String payerEmail;
 @Column(nullable=false,precision=19,scale=2) private BigDecimal amount;
 @Column(length=200) private String note;
 @Column(nullable=false,length=20) private String status="PENDING";
 @Column(nullable=false,updatable=false) private Instant createdAt=Instant.now();
 @Column private Instant paidAt;
 protected PaymentRequest(){}
 public PaymentRequest(Customer requester,String payerEmail,BigDecimal amount,String note){this.requester=requester;this.payerEmail=payerEmail==null||payerEmail.isBlank()?null:payerEmail.trim().toLowerCase();this.amount=amount;this.note=note;}
 public UUID getId(){return id;}public Customer getRequester(){return requester;}public String getPayerEmail(){return payerEmail;}public BigDecimal getAmount(){return amount;}public String getNote(){return note;}public String getStatus(){return status;}public Instant getCreatedAt(){return createdAt;}public Instant getPaidAt(){return paidAt;}
 public void markPaid(){if(!status.equals("PENDING"))throw new IllegalStateException("This payment request is no longer pending.");status="PAID";paidAt=Instant.now();}
 public void cancel(){if(!status.equals("PENDING"))throw new IllegalStateException("Only pending requests can be cancelled.");status="CANCELLED";}
}
