package com.trizenai.photosharing;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.trizenai.photosharing.entity.*;
import com.trizenai.photosharing.repository.*;
import com.trizenai.photosharing.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Covers SRD "GALLERY" and "PIN" test requirements: creation, publish validation
 * (cannot publish empty gallery), correct/incorrect PIN, and unpublished-gallery denial.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class GalleryPinFlowTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private EventRepository eventRepository;
    @Autowired private PhotoRepository photoRepository;
    @Autowired private PhotoImageRepository photoImageRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JwtService jwtService;

    private User admin;
    private Event event;
    private String adminToken;

    @BeforeEach
    void setUp() {
        admin = userRepository.save(User.builder().name("Admin").email("admin-gal@test.com")
                .password(passwordEncoder.encode("Password123")).role(Role.ADMIN).build());
        event = eventRepository.save(Event.builder().name("Gallery Event").eventDate(LocalDate.now())
                .location("Chennai").createdBy(admin).build());
        adminToken = jwtService.generateToken(admin.getId(), admin.getEmail(), admin.getRole().name());
    }

    private Photo selectedPhoto() {
        Photo photo = Photo.builder()
                .event(event).uploadedBy(admin).filename("photo1.jpg")
                .imageToken(java.util.UUID.randomUUID().toString())
                .fileSize(1024L).contentType("image/jpeg").selected(true)
                .build();
        photo = photoRepository.save(photo);
        photoImageRepository.save(PhotoImage.builder().photo(photo).data("fake-bytes".getBytes()).build());
        return photo;
    }

    @Test
    void createGallery_thenPublish_withSelectedPhotos_succeeds() throws Exception {
        selectedPhoto();

        String createResponse = mockMvc.perform(post("/api/events/" + event.getId() + "/gallery")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pin\":\"482917\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.published").value(false))
                .andReturn().getResponse().getContentAsString();

        long galleryId = objectMapper.readTree(createResponse).path("data").path("galleryId").asLong();

        mockMvc.perform(post("/api/galleries/" + galleryId + "/publish")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.published").value(true));
    }

    @Test
    void publishGallery_withNoSelectedPhotos_returnsBadRequest() throws Exception {
        // No photos selected for this event.
        String createResponse = mockMvc.perform(post("/api/events/" + event.getId() + "/gallery")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pin\":\"482917\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        long galleryId = objectMapper.readTree(createResponse).path("data").path("galleryId").asLong();

        mockMvc.perform(post("/api/galleries/" + galleryId + "/publish")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest());
    }

    @Test
    void customer_correctPin_onPublishedGallery_receivesAccessAndPhotos() throws Exception {
        selectedPhoto();
        String shareToken = createAndPublishGallery("482917");

        String verifyResponse = mockMvc.perform(post("/api/public/galleries/" + shareToken + "/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pin\":\"482917\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        String accessToken = objectMapper.readTree(verifyResponse).path("data").path("accessToken").asText();

        mockMvc.perform(get("/api/public/galleries/" + shareToken + "/photos")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.photos.length()").value(1));
    }

    @Test
    void customer_incorrectPin_isDenied() throws Exception {
        selectedPhoto();
        String shareToken = createAndPublishGallery("482917");

        mockMvc.perform(post("/api/public/galleries/" + shareToken + "/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pin\":\"000000\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void customer_accessingUnpublishedGallery_isDenied() throws Exception {
        selectedPhoto();
        // Create but do NOT publish.
        String createResponse = mockMvc.perform(post("/api/events/" + event.getId() + "/gallery")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pin\":\"482917\"}"))
                .andReturn().getResponse().getContentAsString();
        String shareToken = objectMapper.readTree(createResponse).path("data").path("shareToken").asText();

        mockMvc.perform(post("/api/public/galleries/" + shareToken + "/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pin\":\"482917\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void customer_photosEndpoint_withoutAccessToken_isRejected() throws Exception {
        selectedPhoto();
        String shareToken = createAndPublishGallery("482917");

        mockMvc.perform(get("/api/public/galleries/" + shareToken + "/photos"))
                .andExpect(status().isBadRequest());
    }

    private String createAndPublishGallery(String pin) throws Exception {
        String createResponse = mockMvc.perform(post("/api/events/" + event.getId() + "/gallery")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pin\":\"" + pin + "\"}"))
                .andReturn().getResponse().getContentAsString();
        var node = objectMapper.readTree(createResponse).path("data");
        long galleryId = node.path("galleryId").asLong();
        String shareToken = node.path("shareToken").asText();

        mockMvc.perform(post("/api/galleries/" + galleryId + "/publish")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        return shareToken;
    }
}
