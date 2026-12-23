package com.paysense.service;

import com.paysense.repo.CustomerRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.util.Arrays;

@Component
public class AdminBootstrap implements ApplicationRunner {
 private static final Logger log=LoggerFactory.getLogger(AdminBootstrap.class);private final CustomerRepository customers;private final String emails;
 public AdminBootstrap(CustomerRepository customers,@Value("${app.admin.emails:}")String emails){this.customers=customers;this.emails=emails;}
 @Override @Transactional public void run(ApplicationArguments args){Arrays.stream(emails.split(",")).map(String::trim).filter(s->!s.isBlank()).forEach(email->customers.findByEmailIgnoreCase(email).ifPresent(c->{if(!c.getRole().equals("ADMIN")){c.setRole("ADMIN");log.info("Granted configured administrator role to {}",email);}}));}
}
