package fr.donner.web;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

/** Turns the {@code page}, {@code size} and {@code sort} parameters into a page request. */
public final class ListingPages {

    public static final int DEFAULT_SIZE = 10;
    public static final int MAX_SIZE = 50;

    private ListingPages() {
    }

    /** {@code sort} is one of date (newest first, default), titre or zone. */
    public static PageRequest of(int page, int size, String sort) {
        Sort order = switch (sort == null ? "date" : sort) {
            case "titre" -> Sort.by("title");
            case "zone" -> Sort.by("area");
            default -> Sort.by(Sort.Direction.DESC, "publishedAt");
        };
        // the id keeps the order stable between pages when two values are equal
        return PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_SIZE), order.and(Sort.by("id")));
    }
}
