package com.rentwheels.user.controller;

import com.rentwheels.user.dto.ApiResponse;
import com.rentwheels.user.dto.ApiResponse.PageResponse;
import com.rentwheels.user.dto.UserDtos.*;
import com.rentwheels.user.security.SecurityConfig.UserPrincipal;
import com.rentwheels.user.service.UserProfileService;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class UserController {

    private final UserProfileService service;

    public UserController(UserProfileService service) {
        this.service = service;
    }

    @GetMapping("/customers/me")
    public ResponseEntity<ApiResponse<CustomerProfileDto>> getMyProfile(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.ok(service.getOrCreateCustomerProfile(principal)));
    }

    @PutMapping("/customers/me")
    public ResponseEntity<ApiResponse<CustomerProfileDto>> updateMyProfile(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody UpdateCustomerProfileRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Profile updated", service.updateCustomerProfile(principal, req)));
    }

    @GetMapping("/customers")
    @PreAuthorize("hasAnyRole('ADMIN','STAFF')")
    public ResponseEntity<ApiResponse<PageResponse<CustomerProfileDto>>> listCustomers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok(service.listCustomers(PageRequest.of(page, Math.min(size, 100)))));
    }

    @GetMapping("/customers/{userId}")
    @PreAuthorize("hasAnyRole('ADMIN','STAFF')")
    public ResponseEntity<ApiResponse<CustomerProfileDto>> getCustomer(@PathVariable Long userId) {
        return ResponseEntity.ok(ApiResponse.ok(service.getCustomerByUserId(userId)));
    }

    @GetMapping("/users/stats")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Map<String, Long>>> getStats() {
        return ResponseEntity.ok(ApiResponse.ok(service.getStats()));
    }

    @GetMapping("/staff/me")
    @PreAuthorize("hasAnyRole('STAFF','ADMIN')")
    public ResponseEntity<ApiResponse<StaffProfileDto>> getMyStaff(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.ok(service.getMyStaffProfile(principal.userId())));
    }

    @GetMapping("/staff")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<PageResponse<StaffProfileDto>>> listStaff(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok(service.listStaff(PageRequest.of(page, Math.min(size, 100)))));
    }

    @PostMapping("/staff")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<StaffProfileDto>> upsertStaff(@Valid @RequestBody StaffProfileRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Staff saved", service.upsertStaff(req)));
    }

    @PostMapping(value = "/documents/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<DocumentDto>> upload(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam String documentType,
            @RequestParam(required = false) String documentNumber,
            @RequestPart MultipartFile file) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Document uploaded", service.uploadDocument(principal, documentType, documentNumber, file)));
    }

    @GetMapping("/documents/me")
    public ResponseEntity<ApiResponse<List<DocumentDto>>> myDocs(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.ok(service.listMyDocuments(principal.userId())));
    }

    @GetMapping("/documents")
    @PreAuthorize("hasAnyRole('ADMIN','STAFF')")
    public ResponseEntity<ApiResponse<PageResponse<DocumentDto>>> listDocs(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok(service.listDocuments(status, PageRequest.of(page, Math.min(size, 100)))));
    }

    @PatchMapping("/documents/{id}/verify")
    @PreAuthorize("hasAnyRole('ADMIN','STAFF')")
    public ResponseEntity<ApiResponse<DocumentDto>> verify(
            @PathVariable Long id,
            @Valid @RequestBody VerifyDocumentRequest req,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.ok("Document updated", service.verifyDocument(id, req, actor)));
    }

    @GetMapping("/documents/{id}/file")
    public ResponseEntity<Resource> download(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal principal) {
        var loaded = service.loadDocumentFile(id, principal);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(loaded.contentType() != null ? loaded.contentType() : "application/octet-stream"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + loaded.fileName() + "\"")
                .body(loaded.resource());
    }
}
