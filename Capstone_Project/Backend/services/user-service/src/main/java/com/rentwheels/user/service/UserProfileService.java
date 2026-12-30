package com.rentwheels.user.service;

import com.rentwheels.user.config.KafkaConfig;
import com.rentwheels.user.dto.ApiResponse.PageResponse;
import com.rentwheels.user.dto.UserDtos.*;
import com.rentwheels.user.entity.CustomerProfile;
import com.rentwheels.user.entity.StaffProfile;
import com.rentwheels.user.entity.UserDocument;
import com.rentwheels.user.exception.AppException;
import com.rentwheels.user.repository.CustomerProfileRepository;
import com.rentwheels.user.repository.StaffProfileRepository;
import com.rentwheels.user.repository.UserDocumentRepository;
import com.rentwheels.user.security.SecurityConfig.UserPrincipal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;

@Service
public class UserProfileService {

    private static final Logger log = LoggerFactory.getLogger(UserProfileService.class);
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/jpeg", "image/png", "image/webp", "application/pdf");

    private final CustomerProfileRepository customerRepo;
    private final StaffProfileRepository staffRepo;
    private final UserDocumentRepository docRepo;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final Path uploadDir;

    public UserProfileService(CustomerProfileRepository customerRepo,
                              StaffProfileRepository staffRepo,
                              UserDocumentRepository docRepo,
                              KafkaTemplate<String, Object> kafkaTemplate,
                              @Value("${app.upload.dir:./uploads/documents}") String uploadDirPath) {
        this.customerRepo = customerRepo;
        this.staffRepo = staffRepo;
        this.docRepo = docRepo;
        this.kafkaTemplate = kafkaTemplate;
        this.uploadDir = Paths.get(uploadDirPath).toAbsolutePath().normalize();
    }

    @Transactional
    public CustomerProfileDto getOrCreateCustomerProfile(UserPrincipal principal) {
        CustomerProfile profile = customerRepo.findByUserId(principal.userId()).orElseGet(() -> {
            CustomerProfile p = new CustomerProfile();
            p.setUserId(principal.userId());
            p.setFullName(principal.fullName() != null ? principal.fullName() : principal.email());
            p.setEmail(principal.email());
            return customerRepo.save(p);
        });
        return toCustomerDto(profile);
    }

    @Transactional
    public CustomerProfileDto updateCustomerProfile(UserPrincipal principal, UpdateCustomerProfileRequest req) {
        CustomerProfile p = customerRepo.findByUserId(principal.userId()).orElseGet(() -> {
            CustomerProfile created = new CustomerProfile();
            created.setUserId(principal.userId());
            created.setEmail(principal.email());
            created.setFullName(principal.fullName() != null ? principal.fullName() : principal.email());
            return created;
        });
        if (req.fullName() != null && !req.fullName().isBlank()) p.setFullName(req.fullName().trim());
        p.setPhone(req.phone());
        p.setDateOfBirth(req.dateOfBirth());
        p.setAddress(req.address());
        p.setCity(req.city());
        p.setState(req.state());
        p.setPostalCode(req.postalCode());
        p.setEmergencyContactName(req.emergencyContactName());
        p.setEmergencyContactPhone(req.emergencyContactPhone());
        p.setLicenceNumber(req.licenceNumber());
        p.setLicenceExpiry(req.licenceExpiry());
        p.setAvatarUrl(req.avatarUrl());
        return toCustomerDto(customerRepo.save(p));
    }

    public CustomerProfileDto getCustomerByUserId(Long userId) {
        return customerRepo.findByUserId(userId)
                .map(this::toCustomerDto)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Customer profile not found"));
    }

    public PageResponse<CustomerProfileDto> listCustomers(Pageable pageable) {
        return PageResponse.from(customerRepo.findAll(pageable).map(this::toCustomerDto));
    }

    public Map<String, Long> getStats() {
        return Map.of(
                "totalCustomerProfiles", customerRepo.count(),
                "verifiedCustomers", customerRepo.countByVerificationStatus("VERIFIED"),
                "pendingVerification", customerRepo.countByVerificationStatus("PENDING"),
                "totalStaffProfiles", staffRepo.count()
        );
    }

    public StaffProfileDto getMyStaffProfile(Long userId) {
        return staffRepo.findByUserId(userId).map(this::toStaffDto)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Staff profile not found"));
    }

    public PageResponse<StaffProfileDto> listStaff(Pageable pageable) {
        return PageResponse.from(staffRepo.findAll(pageable).map(this::toStaffDto));
    }

    @Transactional
    public StaffProfileDto upsertStaff(StaffProfileRequest req) {
        StaffProfile s = staffRepo.findByUserId(req.userId()).orElseGet(StaffProfile::new);
        s.setUserId(req.userId());
        s.setEmployeeCode(req.employeeCode().trim().toUpperCase());
        s.setFullName(req.fullName().trim());
        s.setEmail(req.email().trim().toLowerCase());
        s.setPhone(req.phone());
        s.setAssignedLocationId(req.assignedLocationId());
        s.setDepartment(req.department());
        s.setDesignation(req.designation());
        s.setActive(req.active());
        return toStaffDto(staffRepo.save(s));
    }

    @Transactional
    public DocumentDto uploadDocument(UserPrincipal principal, String documentType, String documentNumber, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Document file is required");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType)) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Only JPEG, PNG, WEBP, or PDF files are allowed");
        }
        try {
            Files.createDirectories(uploadDir);
            String original = StringUtils.cleanPath(Objects.requireNonNullElse(file.getOriginalFilename(), "document"));
            String ext = original.contains(".") ? original.substring(original.lastIndexOf('.')).toLowerCase() : "";
            String storedName = UUID.randomUUID() + ext;
            Path target = uploadDir.resolve(storedName).normalize();
            if (!target.startsWith(uploadDir)) {
                throw new AppException(HttpStatus.BAD_REQUEST, "Invalid file path");
            }
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);

            UserDocument doc = new UserDocument();
            doc.setUserId(principal.userId());
            doc.setDocumentType(documentType.toUpperCase());
            doc.setDocumentNumber(documentNumber);
            doc.setFileName(original);
            doc.setFilePath(storedName);
            doc.setContentType(contentType);
            doc.setFileSize(file.getSize());
            doc.setVerificationStatus("PENDING");
            return toDocDto(docRepo.save(doc));
        } catch (IOException ex) {
            throw new AppException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to store document");
        }
    }

    public List<DocumentDto> listMyDocuments(Long userId) {
        return docRepo.findByUserIdOrderByCreatedAtDesc(userId).stream().map(this::toDocDto).toList();
    }

    public PageResponse<DocumentDto> listDocuments(String status, Pageable pageable) {
        Page<UserDocument> page = (status != null && !status.isBlank())
                ? docRepo.findByVerificationStatusOrderByCreatedAtDesc(status.toUpperCase(), pageable)
                : docRepo.findAllByOrderByCreatedAtDesc(pageable);
        return PageResponse.from(page.map(this::toDocDto));
    }

    @Transactional
    public DocumentDto verifyDocument(Long docId, VerifyDocumentRequest req, UserPrincipal actor) {
        String status = req.status().trim().toUpperCase();
        if (!status.equals("VERIFIED") && !status.equals("REJECTED")) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Status must be VERIFIED or REJECTED");
        }
        UserDocument doc = docRepo.findById(docId)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Document not found"));
        doc.setVerificationStatus(status);
        doc.setRejectionReason("REJECTED".equals(status) ? req.rejectionReason() : null);
        doc.setVerifiedBy(actor.userId());
        doc.setVerifiedAt(Instant.now());
        UserDocument saved = docRepo.save(doc);

        customerRepo.findByUserId(saved.getUserId()).ifPresent(profile -> {
            if (saved.getDocumentType().startsWith("DRIVING_LICENCE")) {
                profile.setVerificationStatus(status);
                customerRepo.save(profile);
            }
        });

        try {
            Map<String, Object> event = new HashMap<>();
            event.put("eventType", "DOCUMENT_" + status);
            event.put("userId", saved.getUserId());
            event.put("title", "Document " + status);
            event.put("message", "Your " + saved.getDocumentType() + " has been " + status.toLowerCase() + ".");
            event.put("referenceType", "DOCUMENT");
            event.put("referenceId", String.valueOf(saved.getId()));
            kafkaTemplate.send(KafkaConfig.USER_EVENTS_TOPIC, String.valueOf(saved.getUserId()), event);
        } catch (Exception ex) {
            log.warn("Could not publish document.verified Kafka event: {}", ex.getMessage());
        }

        return toDocDto(saved);
    }

    public record LoadedFile(Resource resource, String contentType, String fileName) {}

    public LoadedFile loadDocumentFile(Long docId, UserPrincipal principal) {
        UserDocument doc = docRepo.findById(docId)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Document not found"));
        if (!principal.isStaffOrAdmin() && !doc.getUserId().equals(principal.userId())) {
            throw new AppException(HttpStatus.FORBIDDEN, "Not allowed to access this document");
        }
        try {
            Path path = uploadDir.resolve(doc.getFilePath()).normalize();
            if (!path.startsWith(uploadDir)) {
                throw new AppException(HttpStatus.FORBIDDEN, "Invalid file path");
            }
            Resource resource = new UrlResource(path.toUri());
            if (!resource.exists()) {
                throw new AppException(HttpStatus.NOT_FOUND, "Document file missing on server");
            }
            return new LoadedFile(resource, doc.getContentType(), doc.getFileName());
        } catch (IOException ex) {
            throw new AppException(HttpStatus.INTERNAL_SERVER_ERROR, "Error reading document file");
        }
    }

    private CustomerProfileDto toCustomerDto(CustomerProfile p) {
        return new CustomerProfileDto(p.getId(), p.getUserId(), p.getFullName(), p.getEmail(), p.getPhone(),
                p.getDateOfBirth(), p.getAddress(), p.getCity(), p.getState(), p.getPostalCode(),
                p.getEmergencyContactName(), p.getEmergencyContactPhone(), p.getLicenceNumber(),
                p.getLicenceExpiry(), p.getVerificationStatus(), p.getAvatarUrl(), p.getCreatedAt(), p.getUpdatedAt());
    }

    private StaffProfileDto toStaffDto(StaffProfile s) {
        return new StaffProfileDto(s.getId(), s.getUserId(), s.getEmployeeCode(), s.getFullName(), s.getEmail(),
                s.getPhone(), s.getAssignedLocationId(), s.getDepartment(), s.getDesignation(), s.isActive(), s.getCreatedAt());
    }

    private DocumentDto toDocDto(UserDocument d) {
        return new DocumentDto(d.getId(), d.getUserId(), d.getDocumentType(), d.getDocumentNumber(),
                d.getFileName(), d.getContentType(), d.getFileSize(), d.getVerificationStatus(),
                d.getRejectionReason(), d.getVerifiedBy(), d.getVerifiedAt(), d.getCreatedAt());
    }
}
