package com.rentwheels.vehicle.service;

import com.rentwheels.vehicle.dto.ApiResponse.PageResponse;
import com.rentwheels.vehicle.dto.VehicleDtos.*;
import com.rentwheels.vehicle.entity.Location;
import com.rentwheels.vehicle.entity.Vehicle;
import com.rentwheels.vehicle.entity.VehicleCategory;
import com.rentwheels.vehicle.entity.VehicleImage;
import com.rentwheels.vehicle.exception.AppException;
import com.rentwheels.vehicle.repository.CategoryRepository;
import com.rentwheels.vehicle.repository.LocationRepository;
import com.rentwheels.vehicle.repository.VehicleRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.*;
import java.util.*;

@Service
public class VehicleService {

    private static final Set<String> VALID_STATUSES = Set.of(
            "AVAILABLE", "RESERVED", "RENTED", "UNDER_MAINTENANCE", "INACTIVE");

    private final VehicleRepository vehicleRepo;
    private final CategoryRepository categoryRepo;
    private final LocationRepository locationRepo;
    private final Path uploadDir;

    public VehicleService(VehicleRepository vehicleRepo,
                          CategoryRepository categoryRepo,
                          LocationRepository locationRepo,
                          @Value("${app.upload.dir:./uploads/vehicles}") String uploadDirPath) {
        this.vehicleRepo = vehicleRepo;
        this.categoryRepo = categoryRepo;
        this.locationRepo = locationRepo;
        this.uploadDir = Paths.get(uploadDirPath).toAbsolutePath().normalize();
    }

    public PageResponse<VehicleDto> searchVehicles(
            Long categoryId, Long locationId, String city, String fuelType, String transmission,
            Integer minSeats, BigDecimal maxPricePerDay, String status, String search,
            boolean includeInactive, Pageable pageable) {

        Specification<Vehicle> spec = (root, query, cb) -> {
            List<Predicate> preds = new ArrayList<>();
            if (!includeInactive) {
                preds.add(cb.notEqual(root.get("status"), "INACTIVE"));
            }
            if (categoryId != null) preds.add(cb.equal(root.get("category").get("id"), categoryId));
            if (locationId != null) preds.add(cb.equal(root.get("location").get("id"), locationId));
            if (city != null && !city.isBlank()) {
                preds.add(cb.equal(cb.lower(root.get("location").get("city")), city.trim().toLowerCase()));
            }
            if (fuelType != null && !fuelType.isBlank()) {
                preds.add(cb.equal(root.get("fuelType"), fuelType.trim().toUpperCase()));
            }
            if (transmission != null && !transmission.isBlank()) {
                preds.add(cb.equal(root.get("transmission"), transmission.trim().toUpperCase()));
            }
            if (minSeats != null) preds.add(cb.greaterThanOrEqualTo(root.get("seatingCapacity"), minSeats));
            if (maxPricePerDay != null) preds.add(cb.lessThanOrEqualTo(root.get("pricePerDay"), maxPricePerDay));
            if (status != null && !status.isBlank()) preds.add(cb.equal(root.get("status"), status.trim().toUpperCase()));
            if (search != null && !search.isBlank()) {
                String like = "%" + search.trim().toLowerCase() + "%";
                preds.add(cb.or(
                        cb.like(cb.lower(root.get("name")), like),
                        cb.like(cb.lower(root.get("brand")), like),
                        cb.like(cb.lower(root.get("model")), like),
                        cb.like(cb.lower(root.get("registrationNumber")), like)
                ));
            }
            return cb.and(preds.toArray(new Predicate[0]));
        };

        Page<Vehicle> page = vehicleRepo.findAll(spec, pageable);
        return PageResponse.from(page.map(this::toVehicleDto));
    }

    public List<VehicleDto> getFeatured() {
        return vehicleRepo.findTop8ByFeaturedTrueAndStatusNotOrderByCreatedAtDesc("INACTIVE")
                .stream().map(this::toVehicleDto).toList();
    }

    public VehicleDto getById(Long id) {
        return toVehicleDto(vehicleRepo.findById(id)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Vehicle not found")));
    }

    @Transactional
    public VehicleDto createVehicle(VehicleRequest req) {
        if (vehicleRepo.existsByRegistrationNumberIgnoreCase(req.registrationNumber().trim())) {
            throw new AppException(HttpStatus.CONFLICT, "Registration number already exists");
        }
        Vehicle v = new Vehicle();
        applyVehicleFields(v, req);
        v = vehicleRepo.save(v);
        if (req.imageUrls() != null) {
            int order = 0;
            for (String url : req.imageUrls()) {
                if (url == null || url.isBlank()) continue;
                VehicleImage img = new VehicleImage();
                img.setVehicle(v);
                img.setImageUrl(url.trim());
                img.setAltText(v.getName());
                img.setPrimaryImage(order == 0);
                img.setDisplayOrder(order++);
                v.getImages().add(img);
            }
            v = vehicleRepo.save(v);
        }
        return toVehicleDto(v);
    }

    @Transactional
    public VehicleDto updateVehicle(Long id, VehicleRequest req) {
        Vehicle v = vehicleRepo.findById(id)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Vehicle not found"));
        applyVehicleFields(v, req);
        return toVehicleDto(vehicleRepo.save(v));
    }

    @Transactional
    public VehicleDto updateStatus(Long id, UpdateStatusRequest req) {
        String s = req.status().trim().toUpperCase();
        if (!VALID_STATUSES.contains(s)) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Invalid vehicle status: " + s);
        }
        Vehicle v = vehicleRepo.findById(id)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Vehicle not found"));
        v.setStatus(s);
        if (req.odometerKm() != null && req.odometerKm() >= v.getOdometerKm()) {
            v.setOdometerKm(req.odometerKm());
        }
        return toVehicleDto(vehicleRepo.save(v));
    }

    @Transactional
    public void deactivateVehicle(Long id) {
        Vehicle v = vehicleRepo.findById(id)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Vehicle not found"));
        v.setStatus("INACTIVE");
        vehicleRepo.save(v);
    }

    @Transactional
    public VehicleDto addImageUrl(Long vehicleId, AddImageUrlRequest req) {
        Vehicle v = vehicleRepo.findById(vehicleId)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Vehicle not found"));
        if (req.isPrimary()) {
            v.getImages().forEach(i -> i.setPrimaryImage(false));
        }
        VehicleImage img = new VehicleImage();
        img.setVehicle(v);
        img.setImageUrl(req.imageUrl().trim());
        img.setAltText(req.altText() != null ? req.altText() : v.getName());
        img.setPrimaryImage(req.isPrimary() || v.getImages().isEmpty());
        img.setDisplayOrder(v.getImages().size());
        v.getImages().add(img);
        return toVehicleDto(vehicleRepo.save(v));
    }

    @Transactional
    public VehicleDto uploadImage(Long vehicleId, MultipartFile file, boolean isPrimary) {
        if (file == null || file.isEmpty()) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Image file is required");
        }
        String ct = file.getContentType();
        if (ct == null || !ct.startsWith("image/")) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Only image files are allowed");
        }
        try {
            Files.createDirectories(uploadDir);
            String orig = StringUtils.cleanPath(Objects.requireNonNullElse(file.getOriginalFilename(), "img.jpg"));
            String ext = orig.contains(".") ? orig.substring(orig.lastIndexOf('.')).toLowerCase() : ".jpg";
            String stored = UUID.randomUUID() + ext;
            Path dest = uploadDir.resolve(stored).normalize();
            if (!dest.startsWith(uploadDir)) throw new AppException(HttpStatus.BAD_REQUEST, "Invalid file path");
            Files.copy(file.getInputStream(), dest, StandardCopyOption.REPLACE_EXISTING);
            return addImageUrl(vehicleId, new AddImageUrlRequest("/api/uploads/" + stored, orig, isPrimary));
        } catch (IOException ex) {
            throw new AppException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to save image");
        }
    }

    public Resource loadUploadedImage(String filename) {
        try {
            Path path = uploadDir.resolve(filename).normalize();
            if (!path.startsWith(uploadDir)) throw new AppException(HttpStatus.FORBIDDEN, "Invalid path");
            Resource resource = new UrlResource(path.toUri());
            if (!resource.exists()) throw new AppException(HttpStatus.NOT_FOUND, "Image not found");
            return resource;
        } catch (IOException ex) {
            throw new AppException(HttpStatus.INTERNAL_SERVER_ERROR, "Error loading image");
        }
    }

    public Map<String, Long> getFleetStats() {
        return Map.of(
                "totalVehicles", vehicleRepo.countByStatusNot("INACTIVE"),
                "availableVehicles", vehicleRepo.countByStatus("AVAILABLE"),
                "reservedVehicles", vehicleRepo.countByStatus("RESERVED"),
                "rentedVehicles", vehicleRepo.countByStatus("RENTED"),
                "maintenanceVehicles", vehicleRepo.countByStatus("UNDER_MAINTENANCE")
        );
    }

    // Categories
    public List<CategoryDto> listCategories(boolean includeInactive) {
        List<VehicleCategory> list = includeInactive ? categoryRepo.findAll() : categoryRepo.findByActiveTrueOrderByNameAsc();
        return list.stream().map(this::toCategoryDto).toList();
    }

    @Transactional
    public CategoryDto createCategory(CategoryRequest req) {
        String slug = (req.slug() != null && !req.slug().isBlank())
                ? req.slug().trim().toLowerCase()
                : req.name().trim().toLowerCase().replaceAll("[^a-z0-9]+", "-");
        if (categoryRepo.existsBySlug(slug)) throw new AppException(HttpStatus.CONFLICT, "Category already exists");
        VehicleCategory c = new VehicleCategory();
        c.setName(req.name().trim());
        c.setSlug(slug);
        c.setDescription(req.description());
        c.setIcon(req.icon() != null ? req.icon() : "car");
        c.setActive(req.active() == null || req.active());
        return toCategoryDto(categoryRepo.save(c));
    }

    @Transactional
    public CategoryDto updateCategory(Long id, CategoryRequest req) {
        VehicleCategory c = categoryRepo.findById(id)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Category not found"));
        c.setName(req.name().trim());
        if (req.slug() != null && !req.slug().isBlank()) c.setSlug(req.slug().trim().toLowerCase());
        c.setDescription(req.description());
        if (req.icon() != null) c.setIcon(req.icon());
        if (req.active() != null) c.setActive(req.active());
        return toCategoryDto(categoryRepo.save(c));
    }

    // Locations
    public List<LocationDto> listLocations(boolean includeInactive) {
        List<Location> list = includeInactive ? locationRepo.findAll() : locationRepo.findByActiveTrueOrderByCityAscNameAsc();
        return list.stream().map(this::toLocationDto).toList();
    }

    @Transactional
    public LocationDto createLocation(LocationRequest req) {
        Location l = new Location();
        applyLocationFields(l, req);
        return toLocationDto(locationRepo.save(l));
    }

    @Transactional
    public LocationDto updateLocation(Long id, LocationRequest req) {
        Location l = locationRepo.findById(id)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Location not found"));
        applyLocationFields(l, req);
        return toLocationDto(locationRepo.save(l));
    }

    private void applyVehicleFields(Vehicle v, VehicleRequest req) {
        VehicleCategory cat = categoryRepo.findById(req.categoryId())
                .orElseThrow(() -> new AppException(HttpStatus.BAD_REQUEST, "Category not found"));
        Location loc = locationRepo.findById(req.locationId())
                .orElseThrow(() -> new AppException(HttpStatus.BAD_REQUEST, "Location not found"));
        v.setName(req.name().trim());
        v.setBrand(req.brand().trim());
        v.setModel(req.model().trim());
        v.setRegistrationNumber(req.registrationNumber().trim().toUpperCase());
        v.setCategory(cat);
        v.setLocation(loc);
        v.setFuelType(req.fuelType().trim().toUpperCase());
        v.setTransmission(req.transmission().trim().toUpperCase());
        v.setSeatingCapacity(req.seatingCapacity());
        v.setModelYear(req.modelYear());
        v.setDescription(req.description());
        v.setPricePerHour(req.pricePerHour());
        v.setPricePerDay(req.pricePerDay());
        v.setSecurityDeposit(req.securityDeposit());
        v.setMileageLimitPerDay(req.mileageLimitPerDay());
        v.setExtraKmCharge(req.extraKmCharge());
        v.setOdometerKm(req.odometerKm());
        if (req.status() != null && !req.status().isBlank()) v.setStatus(req.status().trim().toUpperCase());
        v.setFeatured(req.featured());
    }

    private void applyLocationFields(Location l, LocationRequest req) {
        l.setName(req.name().trim());
        l.setCity(req.city().trim());
        l.setState(req.state().trim());
        l.setAddress(req.address().trim());
        l.setPostalCode(req.postalCode());
        l.setLatitude(req.latitude());
        l.setLongitude(req.longitude());
        l.setPhone(req.phone());
        if (req.openingHours() != null && !req.openingHours().isBlank()) l.setOpeningHours(req.openingHours());
        l.setActive(req.active() == null || req.active());
    }

    private CategoryDto toCategoryDto(VehicleCategory c) {
        return new CategoryDto(c.getId(), c.getName(), c.getSlug(), c.getDescription(), c.getIcon(), c.isActive());
    }

    private LocationDto toLocationDto(Location l) {
        return new LocationDto(l.getId(), l.getName(), l.getCity(), l.getState(), l.getAddress(), l.getPostalCode(),
                l.getLatitude(), l.getLongitude(), l.getPhone(), l.getOpeningHours(), l.isActive());
    }

    private VehicleDto toVehicleDto(Vehicle v) {
        List<ImageDto> imgs = v.getImages().stream()
                .map(i -> new ImageDto(i.getId(), i.getImageUrl(), i.getAltText(), i.isPrimaryImage(), i.getDisplayOrder()))
                .toList();
        return new VehicleDto(
                v.getId(), v.getName(), v.getBrand(), v.getModel(), v.getRegistrationNumber(),
                toCategoryDto(v.getCategory()), toLocationDto(v.getLocation()),
                v.getFuelType(), v.getTransmission(), v.getSeatingCapacity(), v.getModelYear(),
                v.getDescription(), v.getPricePerHour(), v.getPricePerDay(), v.getSecurityDeposit(),
                v.getMileageLimitPerDay(), v.getExtraKmCharge(), v.getOdometerKm(),
                v.getStatus(), v.isFeatured(), imgs, v.getCreatedAt(), v.getUpdatedAt()
        );
    }
}
