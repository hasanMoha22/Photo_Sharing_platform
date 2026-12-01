package com.trizenai.photosharing.config;

import com.trizenai.photosharing.entity.Event;
import com.trizenai.photosharing.entity.EventMember;
import com.trizenai.photosharing.entity.Role;
import com.trizenai.photosharing.entity.User;
import com.trizenai.photosharing.repository.EventMemberRepository;
import com.trizenai.photosharing.repository.EventRepository;
import com.trizenai.photosharing.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/**
 * Idempotent demo/dev seed data. Safe to run every startup: it only creates
 * records that don't already exist. Demo passwords come from env vars so
 * nothing sensitive is committed to Git (see .env.example).
 */
@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final EventRepository eventRepository;
    private final EventMemberRepository eventMemberRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${seed.admin.email:admin@trizenai-demo.com}")
    private String adminEmail;

    @Value("${seed.admin.password:Admin@12345}")
    private String adminPassword;

    @Value("${seed.team.email:photographer@trizenai-demo.com}")
    private String teamEmail;

    @Value("${seed.team.password:Team@12345}")
    private String teamPassword;

    @Override
    public void run(String... args) {
        User admin = userRepository.findByEmail(adminEmail).orElseGet(() -> userRepository.save(
                User.builder()
                        .name("Demo Admin")
                        .email(adminEmail)
                        .password(passwordEncoder.encode(adminPassword))
                        .role(Role.ADMIN)
                        .build()));

        User photographer = userRepository.findByEmail(teamEmail).orElseGet(() -> userRepository.save(
                User.builder()
                        .name("Demo Photographer")
                        .email(teamEmail)
                        .password(passwordEncoder.encode(teamPassword))
                        .role(Role.TEAM_MEMBER)
                        .build()));

        boolean eventExists = eventRepository.findByCreatedById(admin.getId(),
                org.springframework.data.domain.Pageable.unpaged())
                .getContent().stream()
                .anyMatch(e -> "Arjun & Priya Wedding".equals(e.getName()));

        if (!eventExists) {
            Event event = eventRepository.save(Event.builder()
                    .name("Arjun & Priya Wedding")
                    .description("Demo seed event for local development and evaluation.")
                    .eventDate(LocalDate.now().plusDays(14))
                    .location("Chennai, India")
                    .createdBy(admin)
                    .build());

            if (!eventMemberRepository.existsByEventIdAndUserId(event.getId(), photographer.getId())) {
                eventMemberRepository.save(EventMember.builder().event(event).user(photographer).build());
            }
        }
    }
}
