package com.cybergrid.assignment.api.security.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class UserDetailsServiceImplTest {

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserDetailsServiceImpl userDetailsService;

    @BeforeEach
    void setUp() {
        // Call the init method to populate the users map
        userDetailsService.init();
    }

    @Nested
    @DisplayName("loadUserByUsername tests")
    class LoadUserByUsernameTests {

        @Test
        @DisplayName("Should return UserDetails when username exists")
        void shouldReturnUserDetailsWhenUsernameExists() {
            // Given a valid username
            String username = "admin";

            // When loadUserByUsername is called
            UserDetails userDetails = userDetailsService.loadUserByUsername(username);

            // Then it should return correct UserDetails
            assertNotNull(userDetails);
            assertEquals(username, userDetails.getUsername());
            assertTrue(userDetails.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")));
            assertTrue(userDetails.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_USER")));
        }

        @Test
        @DisplayName("Should return UserDetails with correct authorities for user role")
        void shouldReturnUserDetailsWithCorrectAuthoritiesForUserRole() {
            // Given a valid username with just USER role
            String username = "user";

            // When loadUserByUsername is called
            UserDetails userDetails = userDetailsService.loadUserByUsername(username);

            // Then it should return correct UserDetails with only USER role
            assertNotNull(userDetails);
            assertEquals(username, userDetails.getUsername());
            assertEquals(1, userDetails.getAuthorities().size());
            assertTrue(userDetails.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_USER")));
            assertFalse(userDetails.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")));
        }

        @Test
        @DisplayName("Should throw UsernameNotFoundException when username does not exist")
        void shouldThrowUsernameNotFoundExceptionWhenUsernameDoesNotExist() {
            // Given a non-existent username
            String username = "nonexistent";

            // When and Then
            Exception exception = assertThrows(
                    UsernameNotFoundException.class,
                    () -> userDetailsService.loadUserByUsername(username)
            );

            assertEquals("User not found: " + username, exception.getMessage());
        }
    }

    @Nested
    @DisplayName("init method tests")
    class InitTests {

        @Test
        @DisplayName("Should initialize users map with admin and user")
        void shouldInitializeUsersMapWithAdminAndUser() throws NoSuchFieldException, IllegalAccessException {
            // Given a fresh UserDetailsServiceImpl instance
            UserDetailsServiceImpl freshService = new UserDetailsServiceImpl();

            // When init method is called
            freshService.init();

            // Then users map should contain admin and user entries
            Field usersField = UserDetailsServiceImpl.class.getDeclaredField("users");
            usersField.setAccessible(true);

            @SuppressWarnings("unchecked")
            Map<String, Object> users = (Map<String, Object>) usersField.get(freshService);

            assertTrue(users.containsKey("admin"));
            assertTrue(users.containsKey("user"));
            assertEquals(2, users.size());
        }

        @Test
        @DisplayName("Should set correct passwords for predefined users")
        void shouldSetCorrectPasswordsForPredefinedUsers() {
            // Given
            String adminUsername = "admin";
            String userUsername = "user";

            // When
            UserDetails adminDetails = userDetailsService.loadUserByUsername(adminUsername);
            UserDetails userDetails = userDetailsService.loadUserByUsername(userUsername);

            // Then
            assertEquals("$2a$10$dgcCWmQPJHFhzBId0rA0XOqQjmC.HjamBASzvucqDQ4D5nSi.ph66", adminDetails.getPassword());
            assertEquals("$2a$10$YPk4gjB8fRml9TD3nBqbUemHbV5Y47fJ70pZgCdqPbTGQpqLgiSKe", userDetails.getPassword());
        }
    }

    @Nested
    @DisplayName("Integration with Spring Security")
    class SpringSecurityIntegrationTests {

        @Test
        @DisplayName("Should convert roles to SimpleGrantedAuthority objects")
        void shouldConvertRolesToSimpleGrantedAuthorityObjects() {
            // Given
            String username = "admin";

            // When
            UserDetails userDetails = userDetailsService.loadUserByUsername(username);

            // Then
            assertTrue(userDetails.getAuthorities().stream()
                    .allMatch(a -> a instanceof SimpleGrantedAuthority));

            List<String> authorities = userDetails.getAuthorities().stream()
                    .map(a -> a.getAuthority())
                    .toList();

            assertTrue(authorities.contains("ROLE_ADMIN"));
            assertTrue(authorities.contains("ROLE_USER"));
        }
    }
}