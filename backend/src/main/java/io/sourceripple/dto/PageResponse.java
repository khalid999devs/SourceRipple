package io.sourceripple.dto;

import java.util.List;
import java.util.function.Function;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

public record PageResponse<T>(List<T> items, int page, int size, long totalItems, int totalPages) {

    public static final int MAX_SIZE = 100;

    public static Pageable request(int page, int size, Sort sort) {
        int clampedSize = Math.clamp(size, 1, MAX_SIZE);
        int maxPage = Integer.MAX_VALUE / clampedSize;
        int clampedPage = Math.clamp(page, 0, maxPage);
        return PageRequest.of(clampedPage, clampedSize, sort);
    }

    public static <E, T> PageResponse<T> from(Page<E> page, Function<E, T> mapper) {
        return new PageResponse<>(
                page.getContent().stream().map(mapper).toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages());
    }
}
