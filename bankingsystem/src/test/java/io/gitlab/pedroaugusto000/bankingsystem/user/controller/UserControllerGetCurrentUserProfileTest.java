package io.gitlab.pedroaugusto000.bankingsystem.user.controller;

import io.gitlab.pedroaugusto000.bankingsystem.application.exception.ResourceNotFoundException;
import io.gitlab.pedroaugusto000.bankingsystem.application.security.SecurityConfig;
import io.gitlab.pedroaugusto000.bankingsystem.auth.security.CustomUserDetails;
import io.gitlab.pedroaugusto000.bankingsystem.auth.security.filter.JwtAuthFilter;
import io.gitlab.pedroaugusto000.bankingsystem.user.dto.UserResponseDTO;
import io.gitlab.pedroaugusto000.bankingsystem.user.model.enums.Status;
import io.gitlab.pedroaugusto000.bankingsystem.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        controllers = UserController.class,
        excludeFilters = @ComponentScan.Filter(
                type = FilterType.ASSIGNABLE_TYPE,
                classes = {JwtAuthFilter.class, SecurityConfig.class}
        )
)
@AutoConfigureMockMvc(addFilters = false)
class UserControllerGetCurrentUserProfileTest {

    @TestConfiguration
    static class PrincipalResolverConfig implements WebMvcConfigurer {
        @Override
        public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
            resolvers.add(new AuthenticationPrincipalArgumentResolver());
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    private static final String URL = "/api/users/me";

    private UUID userId;
    private UsernamePasswordAuthenticationToken auth;

    private UserResponseDTO buildResponse() {
        return new UserResponseDTO(
                userId,
                "52998224725",
                "John Smith",
                "john@email.com",
                Status.ACTIVE,
                Instant.parse("2025-01-15T10:30:00Z"));
    }

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();

        CustomUserDetails userDetails = new CustomUserDetails(
                userId, "52998224725", "hashed-password",
                Status.ACTIVE, null, 0);

        auth = new UsernamePasswordAuthenticationToken(
                userDetails, null, userDetails.getAuthorities());

        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    // ---------- Success case ----------

    @Test
    @DisplayName("Should return 200 OK with the authenticated user's profile")
    void shouldReturnCurrentUserProfile() throws Exception {
        when(userService.getCurrentUserProfile(userId)).thenReturn(buildResponse());

        mockMvc.perform(get(URL).with(authentication(auth)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(userId.toString()))
                .andExpect(jsonPath("$.cpf").value("52998224725"))
                .andExpect(jsonPath("$.name").value("John Smith"))
                .andExpect(jsonPath("$.email").value("john@email.com"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.createdAt").value("2025-01-15T10:30:00Z"));

        verify(userService, times(1)).getCurrentUserProfile(userId);
    }

    @Test
    @DisplayName("Should use the id from the authenticated principal, not from the request")
    void shouldUseIdFromPrincipal() throws Exception {
        when(userService.getCurrentUserProfile(any(UUID.class))).thenReturn(buildResponse());

        mockMvc.perform(get(URL).with(authentication(auth)))
                .andExpect(status().isOk());

        verify(userService).getCurrentUserProfile(eq(userId));
        verifyNoMoreInteractions(userService);
    }

    // ---------- Error case ----------

    @Test
    @DisplayName("Should return 404 when the service cannot find the user")
    void shouldReturnNotFoundWhenUserDoesNotExist() throws Exception {
        when(userService.getCurrentUserProfile(userId))
                .thenThrow(new ResourceNotFoundException("User Not Found.", "User Not Found."));

        mockMvc.perform(get(URL).with(authentication(auth)))
                .andExpect(status().isNotFound());
    }
}