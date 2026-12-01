package com.trizenai.photosharing;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.trizenai.photosharing.dto.auth.LoginRequest;
import com.trizenai.photosharing.dto.auth.RegisterRequest;
import com.trizenai.photosharing.entity.Event;
import com.trizenai.photosharing.entity.Photo;
import com.trizenai.photosharing.entity.Role;
import com.trizenai.photosharing.repository.EventRepository;
import com.trizenai.photosharing.repository.PhotoRepository;
import com.trizenai.photosharing.repository.UserRepository;
import com.trizenai.photosharing.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AuthControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
        @Autowired private EventRepository eventRepository;
        @Autowired private PhotoRepository photoRepository;
        @Autowired private JwtService jwtService;

        @Test
        void me_withoutToken_returnsUnauthorized() throws Exception {
                mockMvc.perform(get("/api/auth/me"))
                                .andExpect(status().isUnauthorized());
        }

        @Test
        void me_withValidToken_returnsCurrentUser() throws Exception {
                var admin = userRepository.findByEmail("admin@trizenai-demo.com").orElseThrow();
                String token = jwtService.generateToken(admin.getId(), admin.getEmail(), admin.getRole().name());

                mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.data.email").value("admin@trizenai-demo.com"));
        }

        @Test
        @Transactional(propagation = Propagation.NOT_SUPPORTED)
        void photoListingsOutsideTestTransaction_returnMappedUploader() throws Exception {
                var admin = userRepository.findByEmail("admin@trizenai-demo.com").orElseThrow();
                var teamMember = userRepository.findByEmail("photographer@trizenai-demo.com").orElseThrow();
                Event event = eventRepository.findByCreatedById(admin.getId(), Pageable.unpaged()).getContent().get(0);
                Photo photo = photoRepository.save(Photo.builder()
                                .event(event)
                                .uploadedBy(teamMember)
                                .filename("transaction-test.jpg")
                                .imageToken(UUID.randomUUID().toString())
                                .fileSize(1L)
                                .contentType("image/jpeg")
                                .selected(false)
                                .build());
                String adminToken = jwtService.generateToken(admin.getId(), admin.getEmail(), admin.getRole().name());
                String teamToken = jwtService.generateToken(teamMember.getId(), teamMember.getEmail(), teamMember.getRole().name());

                try {
                        mockMvc.perform(get("/api/events/" + event.getId() + "/photos")
                                                        .header("Authorization", "Bearer " + adminToken))
                                        .andExpect(status().isOk())
                                        .andExpect(jsonPath("$.data.content[0].uploaderName").value("Demo Photographer"));

                        mockMvc.perform(get("/api/events/" + event.getId() + "/my-photos")
                                                        .header("Authorization", "Bearer " + teamToken))
                                        .andExpect(status().isOk())
                                        .andExpect(jsonPath("$.data.content[0].uploaderName").value("Demo Photographer"));
                } finally {
                        photoRepository.deleteById(photo.getId());
                }
        }

    @Test
    void register_withValidData_createsUserAndReturnsToken() throws Exception {
        RegisterRequest request = new RegisterRequest("Jane Admin", "jane@example.com", "Password123", Role.ADMIN);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andExpect(jsonPath("$.data.user.email").value("jane@example.com"))
                .andExpect(jsonPath("$.data.user.role").value("ADMIN"));

        // Password must never be stored in plain text.
        var saved = userRepository.findByEmail("jane@example.com").orElseThrow();
        assertThat(saved.getPassword()).isNotEqualTo("Password123");
        assertThat(saved.getPassword()).startsWith("$2"); // BCrypt hash prefix
    }

    @Test
    void register_withDuplicateEmail_returnsConflict() throws Exception {
        RegisterRequest request = new RegisterRequest("Jane Admin", "dupe@example.com", "Password123", Role.ADMIN);
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))).andExpect(status().isCreated());

        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void register_withInvalidEmail_returnsValidationError() throws Exception {
        RegisterRequest request = new RegisterRequest("Jane Admin", "not-an-email", "Password123", Role.ADMIN);
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").exists());
    }

    @Test
    void login_withValidCredentials_returnsToken() throws Exception {
        RegisterRequest registerRequest = new RegisterRequest("Bob Admin", "bob@example.com", "Password123", Role.ADMIN);
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(registerRequest))).andExpect(status().isCreated());

        LoginRequest loginRequest = new LoginRequest("bob@example.com", "Password123");
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.token").isNotEmpty());
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void admin_listingEventsOutsideTestTransaction_returnsOwnerDetails() throws Exception {
        var admin = userRepository.findByEmail("admin@trizenai-demo.com").orElseThrow();
        String token = jwtService.generateToken(admin.getId(), admin.getEmail(), admin.getRole().name());

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("admin@trizenai-demo.com", "Admin@12345"))))
                .andExpect(status().isOk());

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/events")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].createdByName").value("Demo Admin"));
    }

    @Test
    void login_withWrongPassword_returnsUnauthorized() throws Exception {
        RegisterRequest registerRequest = new RegisterRequest("Amy Admin", "amy@example.com", "Password123", Role.ADMIN);
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(registerRequest))).andExpect(status().isCreated());

        LoginRequest loginRequest = new LoginRequest("amy@example.com", "WrongPassword");
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void login_withNonExistentEmail_returnsUnauthorized() throws Exception {
        LoginRequest loginRequest = new LoginRequest("nobody@example.com", "Password123");
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isUnauthorized());
    }
}
