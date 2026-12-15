package com.sentinelai.backend.common.config;

import com.sentinelai.backend.auth.oauth2.CustomOAuth2UserService;
import com.sentinelai.backend.auth.oauth2.HttpCookieOAuth2AuthorizationRequestRepository;
import com.sentinelai.backend.auth.oauth2.OAuth2AuthenticationFailureHandler;
import com.sentinelai.backend.auth.oauth2.OAuth2AuthenticationSuccessHandler;
import com.sentinelai.backend.common.constants.SecurityConstants;
import com.sentinelai.backend.common.security.JwtAuthenticationFilter;
import com.sentinelai.backend.common.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfigurationSource;

/**
 * Security configuration.
 *
 * <p>Module 0 shipped this as a permit-all scaffold (stateless sessions,
 * CORS, a {@link PasswordEncoder} bean) with a documented TODO for the Auth
 * module. This is that upgrade - exactly the three changes the original
 * Javadoc specified, nothing else:
 * <ul>
 *   <li>{@code .anyRequest().permitAll()} is now
 *       {@code PUBLIC_ENDPOINTS.permitAll()} + {@code anyRequest().authenticated()}</li>
 *   <li>{@link JwtAuthenticationFilter} is registered before
 *       {@link UsernamePasswordAuthenticationFilter}</li>
 *   <li>A {@link DaoAuthenticationProvider} backed by
 *       {@code UserDetailsServiceImpl} is registered, exposed as an
 *       {@link AuthenticationManager} bean for {@code AuthServiceImpl} to use</li>
 * </ul>
 * Every other module's controllers can now rely on {@code @PreAuthorize}
 * expressions - {@link EnableMethodSecurity} is turned on here for that
 * purpose, as anticipated in the Module 0 Javadoc.</p>
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final CorsConfigurationSource corsConfigurationSource;
    private final JwtTokenProvider jwtTokenProvider;
    private final UserDetailsService userDetailsService;
    private final CustomOAuth2UserService customOAuth2UserService;
    private final OAuth2AuthenticationSuccessHandler oAuth2AuthenticationSuccessHandler;
    private final OAuth2AuthenticationFailureHandler oAuth2AuthenticationFailureHandler;
    private final HttpCookieOAuth2AuthorizationRequestRepository httpCookieOAuth2AuthorizationRequestRepository;
    private final com.sentinelai.backend.common.security.RestAuthenticationEntryPoint restAuthenticationEntryPoint;
    private final com.sentinelai.backend.common.security.RestAccessDeniedHandler restAccessDeniedHandler;
    private final com.sentinelai.backend.common.security.RateLimitingFilter rateLimitingFilter;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .cors(cors -> cors.configurationSource(corsConfigurationSource))
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(restAuthenticationEntryPoint)
                        .accessDeniedHandler(restAccessDeniedHandler)
                )
                .formLogin(form -> form.disable())
                .httpBasic(basic -> basic.disable())
                .oauth2Login(oauth2 -> oauth2
                        .authorizationEndpoint(authorization -> authorization
                                .baseUri("/oauth2/authorize")
                                .authorizationRequestRepository(httpCookieOAuth2AuthorizationRequestRepository)
                        )
                        .redirectionEndpoint(redirection -> redirection
                                .baseUri("/oauth2/callback/*")
                        )
                        .userInfoEndpoint(userInfo -> userInfo
                                .userService(customOAuth2UserService)
                        )
                        .successHandler(oAuth2AuthenticationSuccessHandler)
                        .failureHandler(oAuth2AuthenticationFailureHandler)
                )
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(SecurityConstants.PUBLIC_ENDPOINTS).permitAll()
                        .anyRequest().authenticated())
                .addFilterBefore(rateLimitingFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(new JwtAuthenticationFilter(jwtTokenProvider), UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    /**
     * Registered in Module 0 so downstream flows could depend on it
     * immediately; unchanged here.
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }
}
