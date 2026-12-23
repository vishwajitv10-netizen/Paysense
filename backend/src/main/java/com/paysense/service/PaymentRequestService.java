package com.paysense.service;

import com.paysense.api.ApiModels.*;
import com.paysense.domain.Customer;
import com.paysense.domain.PaymentRequest;
import com.paysense.repo.CustomerRepository;
import com.paysense.repo.PaymentRequestRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
public class PaymentRequestService {
 public record RequestView(UUID id,UUID requesterId,String requesterName,String requesterEmail,String payerEmail,BigDecimal amount,String note,String status,Instant createdAt,Instant paidAt){}
 private final PaymentRequestRepository requests;private final CustomerRepository customers;private final WalletService wallets;
 public PaymentRequestService(PaymentRequestRepository requests,CustomerRepository customers,WalletService wallets){this.requests=requests;this.customers=customers;this.wallets=wallets;}
 @Transactional public RequestView create(UUID user,String payerEmail,BigDecimal amount,String note){Customer requester=customer(user);requests.flush();return view(requests.save(new PaymentRequest(requester,payerEmail,amount.setScale(2,RoundingMode.UNNECESSARY),note==null?null:note.trim())));}
 @Transactional(readOnly=true) public List<RequestView> list(UUID user){Customer c=customer(user);var all=new ArrayList<PaymentRequest>();all.addAll(requests.findTop100ByRequesterIdOrderByCreatedAtDesc(user));all.addAll(requests.findTop100ByPayerEmailIgnoreCaseOrderByCreatedAtDesc(c.getEmail()));return all.stream().distinct().sorted(Comparator.comparing(PaymentRequest::getCreatedAt).reversed()).map(PaymentRequestService::view).toList();}
 @Transactional public RequestView pay(UUID payer,UUID requestId){PaymentRequest request=requests.findLocked(requestId).orElseThrow(()->new IllegalArgumentException("Payment request not found."));if(!request.getStatus().equals("PENDING"))throw new IllegalStateException("This request is not pending.");Customer paying=customer(payer);if(paying.getId().equals(request.getRequester().getId()))throw new IllegalArgumentException("You cannot pay your own request.");if(request.getPayerEmail()!=null&&!request.getPayerEmail().equalsIgnoreCase(paying.getEmail()))throw new IllegalArgumentException("This request is addressed to another account.");wallets.transfer(payer,new TransferRequest(request.getRequester().getName(),request.getRequester().getEmail(),request.getAmount()),"money-request:"+request.getId());request.markPaid();return view(request);}
 @Transactional public RequestView cancel(UUID user,UUID requestId){PaymentRequest request=requests.findLocked(requestId).orElseThrow(()->new IllegalArgumentException("Payment request not found."));if(!request.getRequester().getId().equals(user))throw new IllegalArgumentException("Only the requester can cancel this request.");request.cancel();return view(request);}
 @Transactional public List<RequestView> split(UUID user,BigDecimal amount,List<String> participants,String note){if(participants==null||participants.isEmpty()||participants.size()>10)throw new IllegalArgumentException("Choose between 1 and 10 participants.");Customer requester=customer(user);long totalCents=amount.movePointRight(2).longValueExact();long base=totalCents/participants.size(),remainder=totalCents%participants.size();if(base<1)throw new IllegalArgumentException("Each participant's share must be at least 0.01.");var result=new ArrayList<RequestView>();for(int i=0;i<participants.size();i++){String normalized=participants.get(i).trim().toLowerCase();if(normalized.equals(requester.getEmail()))throw new IllegalArgumentException("Do not include your own account as a participant.");BigDecimal share=BigDecimal.valueOf(base+(i<remainder?1:0),2);result.add(view(requests.save(new PaymentRequest(requester,normalized,share,note==null?"Split bill":note.trim()))));}return List.copyOf(result);}
 private Customer customer(UUID id){return customers.findById(id).orElseThrow(()->new IllegalArgumentException("Account not found."));}
 private static RequestView view(PaymentRequest r){return new RequestView(r.getId(),r.getRequester().getId(),r.getRequester().getName(),r.getRequester().getEmail(),r.getPayerEmail(),r.getAmount(),r.getNote(),r.getStatus(),r.getCreatedAt(),r.getPaidAt());}
}
