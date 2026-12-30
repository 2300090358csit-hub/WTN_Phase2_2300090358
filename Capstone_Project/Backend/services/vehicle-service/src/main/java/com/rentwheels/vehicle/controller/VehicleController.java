package com.rentwheels.vehicle.controller;

import com.rentwheels.vehicle.dto.ApiResponse;
import com.rentwheels.vehicle.dto.ApiResponse.PageResponse;
import com.rentwheels.vehicle.dto.VehicleDtos.*;
import com.rentwheels.vehicle.service.VehicleService;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class VehicleController {

    private final VehicleService service;

    public VehicleController(VehicleService service) {
        this.service = service;
    }

    @GetMapping("/vehicles")
    public ResponseEntity<ApiResponse<PageResponse<VehicleDto>>> search(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Long locationId,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String fuelType,
            @RequestParam(required = false) String transmission,
            @RequestParam(required = false) Integer minSeats,
            @RequestParam(required = false) BigDecimal maxPricePerDay,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "false") boolean includeInactive,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        Sort sort = "asc".equalsIgnoreCase(sortDir) ? Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();
        return ResponseEntity.ok(ApiResponse.ok(service.searchVehicles(
                categoryId, locationId, city, fuelType, transmission, minSeats, maxPricePerDay,
                status, search, includeInactive, PageRequest.of(page, Math.min(size, 100), sort))));
    }

    @GetMapping("/vehicles/featured")
    public ResponseEntity<ApiResponse<List<VehicleDto>>> featured() {
        return ResponseEntity.ok(ApiResponse.ok(service.getFeatured()));
    }

    @GetMapping("/vehicles/stats")
    @PreAuthorize("hasAnyRole('ADMIN','STAFF')")
    public ResponseEntity<ApiResponse<Map<String, Long>>> stats() {
        return ResponseEntity.ok(ApiResponse.ok(service.getFleetStats()));
    }

    @GetMapping("/vehicles/{id}")
    public ResponseEntity<ApiResponse<VehicleDto>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(service.getById(id)));
    }

    @PostMapping("/vehicles")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<VehicleDto>> create(@Valid @RequestBody VehicleRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Vehicle added", service.createVehicle(req)));
    }

    @PutMapping("/vehicles/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<VehicleDto>> update(@PathVariable Long id, @Valid @RequestBody VehicleRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Vehicle updated", service.updateVehicle(id, req)));
    }

    @PatchMapping("/vehicles/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN','STAFF')")
    public ResponseEntity<ApiResponse<VehicleDto>> updateStatus(@PathVariable Long id, @Valid @RequestBody UpdateStatusRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Status updated", service.updateStatus(id, req)));
    }

    @DeleteMapping("/vehicles/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deactivate(@PathVariable Long id) {
        service.deactivateVehicle(id);
        return ResponseEntity.ok(ApiResponse.ok("Vehicle deactivated", null));
    }

    @PostMapping("/vehicles/{id}/images")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<VehicleDto>> addImageUrl(@PathVariable Long id, @Valid @RequestBody AddImageUrlRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Image added", service.addImageUrl(id, req)));
    }

    @PostMapping(value = "/vehicles/{id}/images/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<VehicleDto>> uploadImage(
            @PathVariable Long id,
            @RequestPart MultipartFile file,
            @RequestParam(defaultValue = "false") boolean isPrimary) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Image uploaded", service.uploadImage(id, file, isPrimary)));
    }

    @GetMapping("/uploads/{filename}")
    public ResponseEntity<Resource> serveUpload(@PathVariable String filename) {
        String lower = filename.toLowerCase();
        MediaType type = MediaType.IMAGE_JPEG;
        if (lower.endsWith(".png")) type = MediaType.IMAGE_PNG;
        else if (lower.endsWith(".webp")) type = MediaType.parseMediaType("image/webp");
        else if (lower.endsWith(".gif")) type = MediaType.IMAGE_GIF;
        return ResponseEntity.ok().contentType(type).body(service.loadUploadedImage(filename));
    }

    @GetMapping("/categories")
    public ResponseEntity<ApiResponse<List<CategoryDto>>> categories(@RequestParam(defaultValue = "false") boolean includeInactive) {
        return ResponseEntity.ok(ApiResponse.ok(service.listCategories(includeInactive)));
    }

    @PostMapping("/categories")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<CategoryDto>> createCategory(@Valid @RequestBody CategoryRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Category created", service.createCategory(req)));
    }

    @PutMapping("/categories/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<CategoryDto>> updateCategory(@PathVariable Long id, @Valid @RequestBody CategoryRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Category updated", service.updateCategory(id, req)));
    }

    @GetMapping("/locations")
    public ResponseEntity<ApiResponse<List<LocationDto>>> locations(@RequestParam(defaultValue = "false") boolean includeInactive) {
        return ResponseEntity.ok(ApiResponse.ok(service.listLocations(includeInactive)));
    }

    @PostMapping("/locations")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<LocationDto>> createLocation(@Valid @RequestBody LocationRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Location created", service.createLocation(req)));
    }

    @PutMapping("/locations/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<LocationDto>> updateLocation(@PathVariable Long id, @Valid @RequestBody LocationRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Location updated", service.updateLocation(id, req)));
    }
}
