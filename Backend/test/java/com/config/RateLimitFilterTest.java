package com.config;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for RateLimitFilter — no Spring context required.
 *
 * Login rate limiting is intentionally DISABLED (demo builds), so that switching
 * between tourist / hotel-manager / admin accounts — or mistyping a password during
 * a presentation — never locks anyone out. These tests lock in that behaviour.
 */
class RateLimitFilterTest {

    private RateLimitFilter filter;

    @BeforeEach
    void setUp() {
        filter = new RateLimitFilter();
    }

    @Test
    void shouldNotFilter_nonLoginPath_returnsTrue() throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/api/destinations");
        assertTrue(filter.shouldNotFilter(req));
    }

    @Test
    void shouldNotFilter_loginPath_returnsTrue_becauseRateLimitingIsDisabled() throws Exception {
        assertTrue(filter.shouldNotFilter(buildLoginRequest("/api/auth/login", "192.168.1.100")));
    }

    @Test
    void shouldNotFilter_adminLoginPath_returnsTrue_becauseRateLimitingIsDisabled() throws Exception {
        assertTrue(filter.shouldNotFilter(buildLoginRequest("/api/auth/admin/login", "192.168.1.100")));
    }

    @Test
    void manyFailedLoginAttempts_areNeverBlocked() throws Exception {
        FilterChain chain = mock(FilterChain.class);
        for (int i = 0; i < 20; i++) {
            MockHttpServletResponse resp = new MockHttpServletResponse();
            filter.doFilterInternal(buildLoginRequest("/api/auth/login", "10.0.0.42"), resp, chain);
            assertEquals(200, resp.getStatus(), "Attempt " + (i + 1) + " should pass");
        }
        verify(chain, times(20)).doFilter(any(), any());
    }

    @Test
    void adminLogin_isNeverBlocked() throws Exception {
        FilterChain chain = mock(FilterChain.class);
        for (int i = 0; i < 10; i++) {
            MockHttpServletResponse resp = new MockHttpServletResponse();
            filter.doFilterInternal(buildLoginRequest("/api/auth/admin/login", "1.1.1.1"), resp, chain);
            assertNotEquals(429, resp.getStatus());
        }
        verify(chain, times(10)).doFilter(any(), any());
    }

    // ── Helpers ─────────────────────────────────────────────────

    private MockHttpServletRequest buildLoginRequest(String path, String remoteAddr) {
        MockHttpServletRequest req = new MockHttpServletRequest("POST", path);
        req.setServletPath(path);
        req.setRemoteAddr(remoteAddr);
        return req;
    }
}
