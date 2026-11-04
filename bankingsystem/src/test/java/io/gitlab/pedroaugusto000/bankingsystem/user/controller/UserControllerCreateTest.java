package io.gitlab.pedroaugusto000.bankingsystem.user.controller;

import io.gitlab.pedroaugusto000.bankingsystem.application.dto.MessageResponseDTO;
import io.gitlab.pedroaugusto000.bankingsystem.application.security.SecurityConfig;
import io.gitlab.pedroaugusto000.bankingsystem.auth.security.filter.JwtAuthFilter;
import io.gitlab.pedroaugusto000.bankingsystem.user.dto.UserRequestDTO;
import io.gitlab.pedroaugusto000.bankingsystem.user.service.UserService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
class UserControllerCreateTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private UserService userService;

    private static final String URL = "/api/users";

    // ---------- Success case ----------

    @Test
    @DisplayName("Should create user and return 202 Accepted with the message")
    void shouldCreateUserSuccessfully() throws Exception {
        UserRequestDTO request = new UserRequestDTO(
                "52998224725", "John Smith", "john@email.com", "Password@123");

        when(userService.create(any(UserRequestDTO.class)))
                .thenReturn(new MessageResponseDTO("User created successfully."));

        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.message").value("User created successfully."));

        verify(userService, times(1)).create(any(UserRequestDTO.class));
    }

    // ---------- DTO validations ----------

    @Test
    @DisplayName("Should return 400 when CPF is blank")
    void shouldReturnBadRequestWhenCpfIsBlank() throws Exception {
        UserRequestDTO request = new UserRequestDTO(
                "", "John Smith", "john@email.com", "Password@123");

        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userService);
    }

    @Test
    @DisplayName("Should return 400 when CPF does not have 11 digits")
    void shouldReturnBadRequestWhenCpfHasInvalidFormat() throws Exception {
        UserRequestDTO request = new UserRequestDTO(
                "123", "John Smith", "john@email.com", "Password@123");

        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userService);
    }

    @Test
    @DisplayName("Should return 400 when CPF is invalid (check digit)")
    void shouldReturnBadRequestWhenCpfIsInvalid() throws Exception {
        UserRequestDTO request = new UserRequestDTO(
                "11111111111", "John Smith", "john@email.com", "Password@123");

        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userService);
    }

    @Test
    @DisplayName("Should return 400 when name is too short")
    void shouldReturnBadRequestWhenNameIsTooShort() throws Exception {
        UserRequestDTO request = new UserRequestDTO(
                "52998224725", "Jo", "john@email.com", "Password@123");

        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userService);
    }

    @Test
    @DisplayName("Should return 400 when email is invalid")
    void shouldReturnBadRequestWhenEmailIsInvalid() throws Exception {
        UserRequestDTO request = new UserRequestDTO(
                "52998224725", "John Smith", "invalid-email", "Password@123");

        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userService);
    }

    @Test
    @DisplayName("Should return 400 when password is blank")
    void shouldReturnBadRequestWhenPasswordIsBlank() throws Exception {
        UserRequestDTO request = new UserRequestDTO(
                "52998224725", "John Smith", "john@email.com", "");

        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userService);
    }

    @Test
    @DisplayName("Should return 400 when password does not meet the @ValidPassword pattern")
    void shouldReturnBadRequestWhenPasswordIsWeak() throws Exception {
        UserRequestDTO request = new UserRequestDTO(
                "52998224725", "John Smith", "john@email.com", "123");

        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userService);
    }

    // ---------- Malformed request ----------

    @Test
    @DisplayName("Should return 400 when request body is missing")
    void shouldReturnBadRequestWhenBodyIsMissing() throws Exception {
        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Should return 415 when Content-Type is not JSON")
    void shouldReturnUnsupportedMediaType() throws Exception {
        mockMvc.perform(post(URL)
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("text"))
                .andExpect(status().isUnsupportedMediaType());
    }
}