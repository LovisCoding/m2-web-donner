package fr.donner.web;

import jakarta.servlet.http.HttpServletResponse;
import java.time.Duration;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;

/** Cache headers of the listing pages. The ETag itself is added by the ShallowEtagHeaderFilter. */
public final class HttpCache {

    private static final Duration LISTINGS_MAX_AGE = Duration.ofSeconds(30);

    private HttpCache() {
    }

    /**
     * Listings can be cached 30 seconds. A page built for a logged-in person (favorite button,
     * owner actions...) must stay in their browser, so it is private instead of public.
     */
    public static void listings(HttpServletResponse response, boolean personal) {
        CacheControl cache = CacheControl.maxAge(LISTINGS_MAX_AGE);
        cache = personal ? cache.cachePrivate() : cache.cachePublic();
        response.setHeader(HttpHeaders.CACHE_CONTROL, cache.getHeaderValue());
        // same URL, HTML or JSON depending on Accept
        response.setHeader(HttpHeaders.VARY, HttpHeaders.ACCEPT);
    }
}
