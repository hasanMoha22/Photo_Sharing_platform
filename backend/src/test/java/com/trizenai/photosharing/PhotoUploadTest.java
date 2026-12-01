package com.trizenai.photosharing;

import com.trizenai.photosharing.entity.*;
import com.trizenai.photosharing.repository.*;
import com.trizenai.photosharing.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Covers photo upload/selection/deletion/serving against the real PostgreSQL-backed
 * storage (H2 in Postgres-compatibility mode for the test run — see
 * application-test.properties). There is no external provider to mock: uploads
 * write straight to the database, so these tests exercise the real code path
 * end to end.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class PhotoUploadTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private EventRepository eventRepository;
    @Autowired private EventMemberRepository eventMemberRepository;
    @Autowired private PhotoRepository photoRepository;
    @Autowired private PhotoImageRepository photoImageRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JwtService jwtService;

    private User admin;
    private User teamMember;
    private User unassignedTeamMember;
    private Event event;
    private String adminToken;
    private String teamToken;
    private String unassignedToken;

    @BeforeEach
    void setUp() {
        admin = userRepository.save(User.builder().name("Admin").email("admin-photo@test.com")
                .password(passwordEncoder.encode("Password123")).role(Role.ADMIN).build());
        teamMember = userRepository.save(User.builder().name("Team").email("team-photo@test.com")
                .password(passwordEncoder.encode("Password123")).role(Role.TEAM_MEMBER).build());
        unassignedTeamMember = userRepository.save(User.builder().name("Outsider").email("outsider-photo@test.com")
                .password(passwordEncoder.encode("Password123")).role(Role.TEAM_MEMBER).build());

        event = eventRepository.save(Event.builder().name("Photo Event").eventDate(LocalDate.now())
                .location("Chennai").createdBy(admin).build());
        eventMemberRepository.save(EventMember.builder().event(event).user(teamMember).build());

        adminToken = jwtService.generateToken(admin.getId(), admin.getEmail(), admin.getRole().name());
        teamToken = jwtService.generateToken(teamMember.getId(), teamMember.getEmail(), teamMember.getRole().name());
        unassignedToken = jwtService.generateToken(unassignedTeamMember.getId(), unassignedTeamMember.getEmail(), unassignedTeamMember.getRole().name());
    }

    private long uploadOnePhoto(String token) throws Exception {
        MockMultipartFile file = new MockMultipartFile("files", "photo.jpg", "image/jpeg", "fake-image-bytes".getBytes());
        String response = mockMvc.perform(multipart("/api/events/" + event.getId() + "/photos")
                        .file(file)
                        .header("Authorization", "Bearer " + token))
                .andReturn().getResponse().getContentAsString();
        return new com.fasterxml.jackson.databind.ObjectMapper()
                .readTree(response).path("data").get(0).path("id").asLong();
    }

    @Test
    void assignedTeamMember_canUploadPhoto() throws Exception {
        MockMultipartFile file = new MockMultipartFile("files", "photo.jpg", "image/jpeg", "fake-image-bytes".getBytes());

        mockMvc.perform(multipart("/api/events/" + event.getId() + "/photos")
                        .file(file)
                        .header("Authorization", "Bearer " + teamToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data[0].filename").value("photo.jpg"))
                .andExpect(jsonPath("$.data[0].url").value(org.hamcrest.Matchers.containsString("/api/photos/image/")));
    }

    @Test
    void uploadedPhoto_bytesAreStoredInPostgres_separateFromMetadata() throws Exception {
        long photoId = uploadOnePhoto(teamToken);

        // Metadata row exists...
        Photo photo = photoRepository.findById(photoId).orElseThrow();
        assertThat(photo.getImageToken()).isNotBlank();

        // ...and the bytes live in their own table, keyed by the same id.
        PhotoImage image = photoImageRepository.findById(photoId).orElseThrow();
        assertThat(image.getData()).isEqualTo("fake-image-bytes".getBytes());
    }

    @Test
    void uploadedPhoto_imageIsServedByPublicEndpoint_noAuthRequired() throws Exception {
        long photoId = uploadOnePhoto(teamToken);
        Photo photo = photoRepository.findById(photoId).orElseThrow();

        // No Authorization header — this is what a plain <img src> request looks like.
        mockMvc.perform(get("/api/photos/image/" + photo.getImageToken()))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/jpeg"))
                .andExpect(content().bytes("fake-image-bytes".getBytes()));
    }

    @Test
    void requestingImage_withUnknownToken_returns404() throws Exception {
        mockMvc.perform(get("/api/photos/image/" + java.util.UUID.randomUUID()))
                .andExpect(status().isNotFound());
    }

    @Test
    void multiplePhotos_canBeUploadedInOneRequest() throws Exception {
        MockMultipartFile file1 = new MockMultipartFile("files", "photo1.jpg", "image/jpeg", "bytes-1".getBytes());
        MockMultipartFile file2 = new MockMultipartFile("files", "photo2.png", "image/png", "bytes-2".getBytes());

        mockMvc.perform(multipart("/api/events/" + event.getId() + "/photos")
                        .file(file1).file(file2)
                        .header("Authorization", "Bearer " + teamToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.length()").value(2));

        assertThat(photoRepository.findByEventId(event.getId(), org.springframework.data.domain.Pageable.unpaged()).getTotalElements()).isEqualTo(2);
    }

    @Test
    void unassignedTeamMember_uploadingPhoto_isRejected() throws Exception {
        MockMultipartFile file = new MockMultipartFile("files", "photo.jpg", "image/jpeg", "fake-image-bytes".getBytes());

        mockMvc.perform(multipart("/api/events/" + event.getId() + "/photos")
                        .file(file)
                        .header("Authorization", "Bearer " + unassignedToken))
                .andExpect(status().isForbidden());

        assertThat(photoRepository.count()).isZero();
    }

    @Test
    void uploadingInvalidFileType_isRejected() throws Exception {
        MockMultipartFile file = new MockMultipartFile("files", "notes.txt", "text/plain", "not an image".getBytes());

        mockMvc.perform(multipart("/api/events/" + event.getId() + "/photos")
                        .file(file)
                        .header("Authorization", "Bearer " + teamToken))
                .andExpect(status().isBadRequest());
    }

    @Test
    void uploadingOversizedFile_isRejected() throws Exception {
        byte[] tooLarge = new byte[11 * 1024 * 1024]; // 11MB > 10MB limit
        MockMultipartFile file = new MockMultipartFile("files", "big.jpg", "image/jpeg", tooLarge);

        mockMvc.perform(multipart("/api/events/" + event.getId() + "/photos")
                        .file(file)
                        .header("Authorization", "Bearer " + teamToken))
                .andExpect(status().isBadRequest());
    }

    @Test
    void teamMember_cannotChangePhotoSelection() throws Exception {
        long photoId = uploadOnePhoto(teamToken);

        mockMvc.perform(put("/api/photos/" + photoId + "/selection")
                        .header("Authorization", "Bearer " + teamToken)
                        .contentType("application/json")
                        .content("{\"selected\":true}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void admin_canSelectPhoto() throws Exception {
        long photoId = uploadOnePhoto(teamToken);

        mockMvc.perform(put("/api/photos/" + photoId + "/selection")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType("application/json")
                        .content("{\"selected\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.selected").value(true));
    }

    @Test
    void admin_canDeletePhoto_andBothRowsAreRemoved() throws Exception {
        long photoId = uploadOnePhoto(teamToken);

        mockMvc.perform(delete("/api/photos/" + photoId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        assertThat(photoRepository.findById(photoId)).isEmpty();
        assertThat(photoImageRepository.findById(photoId)).isEmpty();
    }

    @Test
    void teamMember_cannotDeletePhoto() throws Exception {
        long photoId = uploadOnePhoto(teamToken);

        mockMvc.perform(delete("/api/photos/" + photoId)
                        .header("Authorization", "Bearer " + teamToken))
                .andExpect(status().isForbidden());
    }
}
