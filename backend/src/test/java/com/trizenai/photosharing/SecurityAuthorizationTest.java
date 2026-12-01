package com.trizenai.photosharing;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.trizenai.photosharing.dto.event.EventCreateRequest;
import com.trizenai.photosharing.entity.*;
import com.trizenai.photosharing.repository.*;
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

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Covers SRD section "SECURITY TEST CASES": unauthenticated access, cross-role access,
 * event isolation between team members, and gallery-publish restrictions.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class SecurityAuthorizationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private EventRepository eventRepository;
    @Autowired private EventMemberRepository eventMemberRepository;
    @Autowired private PhotoRepository photoRepository;
    @Autowired private PhotoImageRepository photoImageRepository;
    @Autowired private GalleryRepository galleryRepository;
    @Autowired private GalleryPhotoRepository galleryPhotoRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private com.trizenai.photosharing.security.JwtService jwtService;

    private User admin;
    private User teamMemberA; // assigned to the event
    private User teamMemberB; // NOT assigned — used for event-isolation checks
    private Event event;
    private String adminToken;
    private String teamATokenValue;
    private String teamBTokenValue;

    @BeforeEach
    void setUp() {
        admin = userRepository.save(User.builder().name("Admin").email("admin-sec@test.com")
                .password(passwordEncoder.encode("Password123")).role(Role.ADMIN).build());
        teamMemberA = userRepository.save(User.builder().name("Team A").email("teama-sec@test.com")
                .password(passwordEncoder.encode("Password123")).role(Role.TEAM_MEMBER).build());
        teamMemberB = userRepository.save(User.builder().name("Team B").email("teamb-sec@test.com")
                .password(passwordEncoder.encode("Password123")).role(Role.TEAM_MEMBER).build());

        event = eventRepository.save(Event.builder().name("Secure Event").eventDate(LocalDate.now())
                .location("Chennai").createdBy(admin).build());
        eventMemberRepository.save(EventMember.builder().event(event).user(teamMemberA).build());

        adminToken = jwtService.generateToken(admin.getId(), admin.getEmail(), admin.getRole().name());
        teamATokenValue = jwtService.generateToken(teamMemberA.getId(), teamMemberA.getEmail(), teamMemberA.getRole().name());
        teamBTokenValue = jwtService.generateToken(teamMemberB.getId(), teamMemberB.getEmail(), teamMemberB.getRole().name());
    }

    @Test
    void unauthenticatedUser_callingAdminEndpoint_returns401() throws Exception {
        mockMvc.perform(get("/api/events"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void teamMember_creatingEvent_returns403() throws Exception {
        EventCreateRequest request = new EventCreateRequest("New Event", "desc", LocalDate.now(), "Chennai");
        mockMvc.perform(post("/api/events")
                        .header("Authorization", "Bearer " + teamATokenValue)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    void teamMember_publishingGallery_returns403() throws Exception {
        mockMvc.perform(post("/api/galleries/999/publish")
                        .header("Authorization", "Bearer " + teamATokenValue))
                .andExpect(status().isForbidden());
    }

    @Test
    void teamMember_accessingUnrelatedEvent_isDenied() throws Exception {
        // teamMemberB is NOT assigned to `event`
        mockMvc.perform(get("/api/events/" + event.getId())
                        .header("Authorization", "Bearer " + teamBTokenValue))
                .andExpect(status().isForbidden());
    }

    @Test
    void assignedTeamMember_canReadTheirEvent() throws Exception {
        mockMvc.perform(get("/api/events/" + event.getId())
                        .header("Authorization", "Bearer " + teamATokenValue))
                .andExpect(status().isOk());
    }

    @Test
    void admin_canCreateEvent() throws Exception {
        EventCreateRequest request = new EventCreateRequest("Admin Event", "desc", LocalDate.now(), "Chennai");
        mockMvc.perform(post("/api/events")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.name").value("Admin Event"));
    }

    @Test
    void adminDeletingEvent_removesDependentRecords() throws Exception {
        Photo photo = photoRepository.save(Photo.builder()
                .event(event)
                .uploadedBy(teamMemberA)
                .filename("event-photo.jpg")
                .imageToken(java.util.UUID.randomUUID().toString())
                .fileSize(4L)
                .contentType("image/jpeg")
                .selected(true)
                .build());
        photoImageRepository.save(PhotoImage.builder().photo(photo).data(new byte[]{1, 2, 3, 4}).build());

        Gallery gallery = galleryRepository.save(Gallery.builder()
                .event(event)
                .shareToken(java.util.UUID.randomUUID().toString())
                .pinHash("hashed-pin")
                .build());
        GalleryPhoto galleryPhoto = galleryPhotoRepository.save(
                GalleryPhoto.builder().gallery(gallery).photo(photo).build());

        Long eventId = event.getId();
        Long photoId = photo.getId();
        Long galleryId = gallery.getId();
        Long galleryPhotoId = galleryPhoto.getId();

        mockMvc.perform(delete("/api/events/" + eventId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        assertFalse(eventRepository.existsById(eventId));
        assertFalse(eventMemberRepository.existsByEventIdAndUserId(eventId, teamMemberA.getId()));
        assertFalse(photoRepository.existsById(photoId));
        assertFalse(photoImageRepository.existsById(photoId));
        assertFalse(galleryRepository.existsById(galleryId));
        assertFalse(galleryPhotoRepository.existsById(galleryPhotoId));
    }

    @Test
    void teamMember_managingOtherUsers_returns403() throws Exception {
        mockMvc.perform(post("/api/events/" + event.getId() + "/members")
                        .header("Authorization", "Bearer " + teamATokenValue)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"teamb-sec@test.com\"}"))
                .andExpect(status().isForbidden());
    }
}
