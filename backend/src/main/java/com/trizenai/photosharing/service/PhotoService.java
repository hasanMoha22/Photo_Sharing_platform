package com.trizenai.photosharing.service;

import com.trizenai.photosharing.dto.common.PageResponse;
import com.trizenai.photosharing.dto.photo.PhotoResponse;
import com.trizenai.photosharing.entity.Event;
import com.trizenai.photosharing.entity.Photo;
import com.trizenai.photosharing.entity.PhotoImage;
import com.trizenai.photosharing.entity.Role;
import com.trizenai.photosharing.entity.User;
import com.trizenai.photosharing.exception.BadRequestException;
import com.trizenai.photosharing.exception.ResourceNotFoundException;
import com.trizenai.photosharing.mapper.PhotoMapper;
import com.trizenai.photosharing.repository.GalleryPhotoRepository;
import com.trizenai.photosharing.repository.PhotoImageRepository;
import com.trizenai.photosharing.repository.PhotoRepository;
import com.trizenai.photosharing.specification.PhotoSpecification;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Photos are stored entirely in PostgreSQL — no cloud/object storage provider
 * involved. Metadata lives in {@code photos}; the actual bytes live in the
 * separate {@code photo_images} table (see {@link PhotoImage}) so routine
 * listing/pagination queries stay cheap and only the dedicated image-serving
 * endpoint ever loads binary data.
 */
@Service
@RequiredArgsConstructor
public class PhotoService {

    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of("image/jpeg", "image/png", "image/webp");
    private static final long MAX_FILE_SIZE_BYTES = 10L * 1024 * 1024; // 10MB per file

    private final PhotoRepository photoRepository;
    private final PhotoImageRepository photoImageRepository;
    private final GalleryPhotoRepository galleryPhotoRepository;
    private final EventService eventService;

    @Value("${app.base-url}")
    private String baseUrl;

    @Transactional
    public List<PhotoResponse> uploadPhotos(Long eventId, User uploader, MultipartFile[] files) {
        Event event = eventService.getEventOrThrow(eventId);

        // Admin who owns the event, or a team member assigned to it, may upload.
        boolean isOwnerAdmin = uploader.getRole() == Role.ADMIN && event.getCreatedBy().getId().equals(uploader.getId());
        if (!isOwnerAdmin) {
            eventService.verifyAssigned(event, uploader);
        }

        if (files == null || files.length == 0) {
            throw new BadRequestException("No files were provided");
        }

        return List.of(files).stream()
                .map(file -> storeSinglePhoto(event, uploader, file))
                .map(photo -> PhotoMapper.toResponse(photo, baseUrl))
                .toList();
    }

    /**
     * Validates the file, then writes the metadata row and the bytes row.
     * Called from {@link #uploadPhotos}, which carries the transaction boundary
     * for the whole batch — no external call is involved, so there's no partial
     * "uploaded but not recorded" failure mode to compensate for.
     */
    private Photo storeSinglePhoto(Event event, User uploader, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("One of the uploaded files is empty");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType)) {
            throw new BadRequestException(
                    "Unsupported file type for '" + file.getOriginalFilename() + "'. Allowed types: JPEG, PNG, WEBP");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new BadRequestException("'" + file.getOriginalFilename() + "' exceeds the 10MB size limit");
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new BadRequestException("Could not read '" + file.getOriginalFilename() + "'");
        }

        Photo photo = Photo.builder()
                .event(event)
                .uploadedBy(uploader)
                .filename(file.getOriginalFilename())
                .imageToken(UUID.randomUUID().toString())
                .fileSize(file.getSize())
                .contentType(contentType)
                .selected(false)
                .build();
        photo = photoRepository.save(photo);

        PhotoImage image = PhotoImage.builder().photo(photo).data(bytes).build();
        photoImageRepository.save(image);

        return photo;
    }

    /** Admin photo-review listing for an event, with optional filters. Ownership is enforced in the controller via @PreAuthorize + here. */
    @Transactional(readOnly = true)
    public PageResponse<PhotoResponse> listEventPhotosForAdmin(Long eventId, User admin, Long uploaderId,
                                                                 Boolean selected, String filename, Pageable pageable) {
        Event event = eventService.getEventOrThrow(eventId);
        eventService.verifyOwnership(event, admin);

        Specification<Photo> spec = Specification.where(PhotoSpecification.hasEventId(eventId))
                .and(PhotoSpecification.hasUploader(uploaderId))
                .and(PhotoSpecification.isSelected(selected))
                .and(PhotoSpecification.filenameContains(filename));

        Page<Photo> photos = photoRepository.findAll(spec, pageable);
        return PageResponse.from(photos.map(p -> PhotoMapper.toResponse(p, baseUrl)));
    }

    @Transactional(readOnly = true)
    public PageResponse<PhotoResponse> myPhotos(Long eventId, User teamMember, Pageable pageable) {
        Event event = eventService.getEventOrThrow(eventId);
        eventService.verifyAssigned(event, teamMember);
        Page<Photo> photos = photoRepository.findByEventIdAndUploadedById(eventId, teamMember.getId(), pageable);
        return PageResponse.from(photos.map(p -> PhotoMapper.toResponse(p, baseUrl)));
    }

    @Transactional
    public PhotoResponse setSelection(Long photoId, User admin, boolean selected) {
        Photo photo = photoRepository.findById(photoId)
                .orElseThrow(() -> new ResourceNotFoundException("Photo not found"));
        eventService.verifyOwnership(photo.getEvent(), admin);
        photo.setSelected(selected);
        photo = photoRepository.save(photo);
        return PhotoMapper.toResponse(photo, baseUrl);
    }

    /**
     * Deletes a photo: detaches it from any gallery it was selected into, removes
     * its bytes row, then its metadata row. Admin-only, and only for photos
     * belonging to an event the admin owns. Everything happens in one local
     * transaction — there's no external asset to separately clean up anymore.
     */
    @Transactional
    public void deletePhoto(Long photoId, User admin) {
        Photo photo = photoRepository.findById(photoId)
                .orElseThrow(() -> new ResourceNotFoundException("Photo not found"));
        eventService.verifyOwnership(photo.getEvent(), admin);

        galleryPhotoRepository.deleteByPhotoId(photo.getId());
        photoImageRepository.deleteById(photo.getId());
        photoRepository.delete(photo);
    }

    /** Looks up a photo + its bytes by the random image token embedded in its public URL. */
    @Transactional(readOnly = true)
    public PhotoImageContent getImageByToken(String imageToken) {
        Photo photo = photoRepository.findByImageToken(imageToken)
                .orElseThrow(() -> new ResourceNotFoundException("Image not found"));
        PhotoImage image = photoImageRepository.findById(photo.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Image not found"));
        return new PhotoImageContent(image.getData(), photo.getContentType());
    }

    public record PhotoImageContent(byte[] data, String contentType) {}
}
