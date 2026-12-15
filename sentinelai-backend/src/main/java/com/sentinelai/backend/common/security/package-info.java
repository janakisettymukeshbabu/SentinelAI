/**
 * JWT issuing/validation ({@link com.sentinelai.backend.common.security.JwtTokenProvider}),
 * the request-time authentication filter
 * ({@link com.sentinelai.backend.common.security.JwtAuthenticationFilter}),
 * and the {@code UserDetails}/{@code UserDetailsService} types
 * ({@link com.sentinelai.backend.common.security.UserPrincipal},
 * {@link com.sentinelai.backend.common.security.UserDetailsServiceImpl})
 * that back every {@code @PreAuthorize} check platform-wide.
 *
 * <p>Populated by the Auth module (Module 1). Wired into the filter chain in
 * {@code common.config.SecurityConfig}.</p>
 */
package com.sentinelai.backend.common.security;
