package com.rentwheels.booking.dto;

import org.springframework.data.domain.Page;
import java.time.Instant;
import java.util.List;

public record ApiResponse<T>(boolean success, String message, T data, Instant timestamp) {
    public static <T> ApiResponse<T> ok(T data) { return new ApiResponse<>(true, "Success", data, Instant.now()); }
    public static <T> ApiResponse<T> ok(String msg, T data) { return new ApiResponse<>(true, msg, data, Instant.now()); }
    public static <T> ApiResponse<T> error(String msg) { return new ApiResponse<>(false, msg, null, Instant.now()); }
    public static <T> ApiResponse<T> error(String msg, T data) { return new ApiResponse<>(false, msg, data, Instant.now()); }

    public record PageResponse<E>(List<E> content, int page, int size, long totalElements, int totalPages, boolean last) {
        public static <E> PageResponse<E> from(Page<E> p) {
            return new PageResponse<>(p.getContent(), p.getNumber(), p.getSize(), p.getTotalElements(), p.getTotalPages(), p.isLast());
        }
    }
}
