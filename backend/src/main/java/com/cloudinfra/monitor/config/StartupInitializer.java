package com.cloudinfra.monitor.config;

import com.cloudinfra.monitor.auth.model.Role;
import com.cloudinfra.monitor.auth.model.SystemUser;
import com.cloudinfra.monitor.auth.repository.SystemUserRepository;
import com.cloudinfra.monitor.logs.service.LogIngestionService;
import java.time.OffsetDateTime;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
@Profile("!test")
public class StartupInitializer implements CommandLineRunner {
    private final SystemUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final LogIngestionService ingestionService;

    @Value("${app.bootstrap.create-sample-users:true}")
    private boolean createSampleUsers;

    @Override
    public void run(String... args) {
        if (createSampleUsers && userRepository.count() == 0) {
            seedUsers();
        }
        ingestionService.ingestSampleDatasetIfEmpty();
    }

    private void seedUsers() {
        SystemUser admin = SystemUser.builder()
                .username("admin")
                .email("admin@cloudinfra.local")
                .password(passwordEncoder.encode("Admin@123"))
                .roles(Set.of(Role.ADMIN, Role.ANALYST))
                .active(true)
                .createdAt(OffsetDateTime.now())
                .build();
        SystemUser analyst = SystemUser.builder()
                .username("analyst")
                .email("analyst@cloudinfra.local")
                .password(passwordEncoder.encode("Analyst@123"))
                .roles(Set.of(Role.ANALYST, Role.VIEWER))
                .active(true)
                .createdAt(OffsetDateTime.now())
                .build();
        userRepository.save(admin);
        userRepository.save(analyst);
        log.info("Seeded default users: admin/Admin@123, analyst/Analyst@123");
    }
}
