package com.platepilote.platepilote.common.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RateLimitingFilterTest {

    @Test
    void ignoresForwardingHeadersFromUntrustedRemoteAddress() throws Exception {
        RateLimitingFilter filter = filterWithLimit(1, "");

        MockHttpServletRequest first = authRequest("198.51.100.10", "203.0.113.1");
        MockHttpServletResponse firstResponse = new MockHttpServletResponse();
        filter.doFilter(first, firstResponse, new MockFilterChain());

        MockHttpServletRequest second = authRequest("198.51.100.10", "203.0.113.2");
        MockHttpServletResponse secondResponse = new MockHttpServletResponse();
        filter.doFilter(second, secondResponse, new MockFilterChain());

        assertEquals(200, firstResponse.getStatus());
        assertEquals(429, secondResponse.getStatus());
    }

    @Test
    void usesRightmostForwardedAddressOnlyForConfiguredTrustedProxy() throws Exception {
        RateLimitingFilter filter = filterWithLimit(1, "10.0.0.5");

        MockHttpServletRequest first = authRequest("10.0.0.5", "198.51.100.1, 203.0.113.9");
        MockHttpServletResponse firstResponse = new MockHttpServletResponse();
        filter.doFilter(first, firstResponse, new MockFilterChain());

        MockHttpServletRequest second = authRequest("10.0.0.5", "192.0.2.7, 203.0.113.9");
        MockHttpServletResponse secondResponse = new MockHttpServletResponse();
        filter.doFilter(second, secondResponse, new MockFilterChain());

        assertEquals(200, firstResponse.getStatus());
        assertEquals(429, secondResponse.getStatus());
    }

    @Test
    void doesNotRateLimitNonAuthenticationEndpoints() throws Exception {
        RateLimitingFilter filter = filterWithLimit(1, "");

        MockHttpServletRequest first = new MockHttpServletRequest();
        first.setRequestURI("/api/v1/recipes/public");
        MockHttpServletResponse firstResponse = new MockHttpServletResponse();
        filter.doFilter(first, firstResponse, new MockFilterChain());

        MockHttpServletRequest second = new MockHttpServletRequest();
        second.setRequestURI("/api/v1/recipes/public");
        MockHttpServletResponse secondResponse = new MockHttpServletResponse();
        filter.doFilter(second, secondResponse, new MockFilterChain());

        assertEquals(200, firstResponse.getStatus());
        assertEquals(200, secondResponse.getStatus());
    }

    private RateLimitingFilter filterWithLimit(int maxRequests, String trustedProxies) {
        RateLimitingFilter filter = new RateLimitingFilter();
        ReflectionTestUtils.setField(filter, "maxRequests", maxRequests);
        ReflectionTestUtils.setField(filter, "windowSeconds", 60);
        ReflectionTestUtils.setField(filter, "trustedProxies", trustedProxies);
        ReflectionTestUtils.setField(filter, "maxTrackedClients", 100);
        return filter;
    }

    private MockHttpServletRequest authRequest(String remoteAddress, String forwardedFor) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/v1/auth/login");
        request.setRemoteAddr(remoteAddress);
        request.addHeader("X-Forwarded-For", forwardedFor);
        return request;
    }
}
