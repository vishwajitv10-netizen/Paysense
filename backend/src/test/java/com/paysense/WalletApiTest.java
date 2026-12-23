package com.paysense;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import com.paysense.repo.CustomerRepository;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest @AutoConfigureMockMvc @ActiveProfiles("test")
class WalletApiTest {
 @Autowired MockMvc mvc; @Autowired ObjectMapper json; @Autowired CustomerRepository customers;
 private String token(String email)throws Exception{
  String body="{\"name\":\"Jordan Davis\",\"email\":\""+email+"\",\"password\":\"strong-pass-123\"}";
  String result=mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
  return json.readTree(result).get("accessToken").asText();
 }
 @Test void userCanRegisterAndReadProtectedWallet()throws Exception{
  String token=token("register@example.com");
  mvc.perform(get("/api/dashboard").header("Authorization","Bearer "+token)).andExpect(status().isOk()).andExpect(jsonPath("$.balance").value(12840.5)).andExpect(jsonPath("$.currency").value("USD"));
 }
 @Test void transferIsIdempotentAndCannotOverdraw()throws Exception{
  String auth="Bearer "+token("transfer@example.com");
  mvc.perform(post("/api/transfers").header("Authorization",auth).header("Idempotency-Key","first-send").contentType(MediaType.APPLICATION_JSON).content("{\"recipient\":\"Alex Morgan\",\"amount\":25.50}"))
    .andExpect(status().isCreated()).andExpect(jsonPath("$.transaction.amount").value(-25.5)).andExpect(jsonPath("$.balance").value(12815.0));
  mvc.perform(post("/api/transfers").header("Authorization",auth).header("Idempotency-Key","first-send").contentType(MediaType.APPLICATION_JSON).content("{\"recipient\":\"Alex Morgan\",\"amount\":25.50}"))
    .andExpect(status().isCreated()).andExpect(jsonPath("$.transaction.amount").value(-25.5));
  mvc.perform(post("/api/transfers").header("Authorization",auth).contentType(MediaType.APPLICATION_JSON).content("{\"recipient\":\"Alex Morgan\",\"amount\":999999.00}"))
    .andExpect(status().isUnprocessableEntity());
 }
 @Test void registeredRecipientReceivesP2pCredit()throws Exception{
  String sender="Bearer "+token("sender@example.com");String receiver=token("receiver@example.com");
  mvc.perform(post("/api/transfers").header("Authorization",sender).header("Idempotency-Key","p2p-transfer-1").contentType(MediaType.APPLICATION_JSON).content("{\"recipient\":\"Receiver\",\"recipientEmail\":\"receiver@example.com\",\"amount\":50.00}"))
   .andExpect(status().isCreated()).andExpect(jsonPath("$.balance").value(12790.5));
  mvc.perform(get("/api/dashboard").header("Authorization","Bearer "+receiver)).andExpect(status().isOk()).andExpect(jsonPath("$.balance").value(12890.5));
 }
 @Test void paymentCanBePartiallyRefundedThenFullyReversed()throws Exception{
  String auth="Bearer "+token("refund@example.com");
  String payment=mvc.perform(post("/api/payments").header("Authorization",auth).header("Idempotency-Key","store-payment").contentType(MediaType.APPLICATION_JSON).content("{\"merchant\":\"Demo shop\",\"recipientUpiId\":\"shop@bank\",\"note\":\"purchase\",\"amount\":50.00,\"confirmedRisk\":false}"))
   .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();String id=json.readTree(payment).get("id").asText();
  mvc.perform(post("/api/transactions/"+id+"/refund").header("Authorization",auth).header("Idempotency-Key","refund-part-1").contentType(MediaType.APPLICATION_JSON).content("{\"amount\":20.00}"))
   .andExpect(status().isOk());
  mvc.perform(post("/api/transactions/"+id+"/refund").header("Authorization",auth).header("Idempotency-Key","refund-rest")).andExpect(status().isOk());
  mvc.perform(get("/api/transactions/"+id).header("Authorization",auth)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("REFUNDED")).andExpect(jsonPath("$.refundedAmount").value(50.0));
  mvc.perform(get("/api/dashboard").header("Authorization",auth)).andExpect(status().isOk()).andExpect(jsonPath("$.balance").value(12840.5));
 }
 @Test void paymentRequestDebitsPayerAndCreditsRequesterExactlyOnce()throws Exception{
  String requester="Bearer "+token("requester@example.com");String payer="Bearer "+token("payer@example.com");
  String body=mvc.perform(post("/api/requests").header("Authorization",requester).contentType(MediaType.APPLICATION_JSON).content("{\"payerEmail\":\"payer@example.com\",\"amount\":30.00,\"note\":\"Lunch\"}"))
    .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
  String requestId=json.readTree(body).get("id").asText();
  mvc.perform(post("/api/requests/"+requestId+"/pay").header("Authorization",payer)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PAID"));
  mvc.perform(get("/api/dashboard").header("Authorization",requester)).andExpect(status().isOk()).andExpect(jsonPath("$.balance").value(12870.5));
  mvc.perform(get("/api/dashboard").header("Authorization",payer)).andExpect(status().isOk()).andExpect(jsonPath("$.balance").value(12810.5));
  mvc.perform(post("/api/requests/"+requestId+"/pay").header("Authorization",payer)).andExpect(status().isConflict());
 }
 @Test void securityCheckFlagsCommonScamLanguage()throws Exception{
  String auth="Bearer "+token("risk@example.com");
  mvc.perform(post("/api/security/analyze").header("Authorization",auth).contentType(MediaType.APPLICATION_JSON).content("{\"recipient\":\"Unknown caller\",\"upiId\":\"caller@bank\",\"amount\":50.00,\"note\":\"urgent prize collect request\"}"))
   .andExpect(status().isOk()).andExpect(jsonPath("$.requiresCaution").value(true)).andExpect(jsonPath("$.layerResults.length()").value(7));
 }
 @Test void adminEndpointsRequireConfiguredAdministratorRole()throws Exception{
  String admin="Bearer "+token("admin@example.com");String customer="Bearer "+token("normal-user@example.com");var adminRecord=customers.findByEmailIgnoreCase("admin@example.com").orElseThrow();adminRecord.setRole("ADMIN");customers.save(adminRecord);
  mvc.perform(get("/api/admin/overview").header("Authorization",admin)).andExpect(status().isOk()).andExpect(jsonPath("$.users").isNumber());
  mvc.perform(get("/api/admin/overview").header("Authorization",customer)).andExpect(status().isForbidden());
 }
 @Test void protectedEndpointsRejectAnonymousRequests()throws Exception{mvc.perform(get("/api/transactions")).andExpect(status().isUnauthorized());}
}
