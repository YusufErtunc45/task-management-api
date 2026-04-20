package com.taskmanagement.security;

import com.taskmanagement.entity.Role;
import com.taskmanagement.entity.User;
import com.taskmanagement.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomUserDetailsServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private CustomUserDetailsService service;

    private static User user() {
        User u = new User();
        u.setId(3L);
        u.setUsername("alice");
        u.setEmail("alice@example.com");
        u.setPassword("$hash");
        u.setRole(Role.ADMIN);
        u.setIsActive(true);
        return u;
    }

    @Test
    void loadUserByUsername_success() {
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(user()));

        UserDetails details = service.loadUserByUsername("alice");

        assertThat(details.getUsername()).isEqualTo("alice");
        assertThat(details.getAuthorities()).extracting("authority").contains("ROLE_ADMIN");
    }

    @Test
    void loadUserByUsername_missing_throws() {
        when(userRepository.findByUsername("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.loadUserByUsername("missing"))
                .isInstanceOf(UsernameNotFoundException.class);
    }

    @Test
    void loadUserById_success() {
        when(userRepository.findById(3L)).thenReturn(Optional.of(user()));

        UserDetails details = service.loadUserById(3L);

        assertThat(details.getUsername()).isEqualTo("alice");
    }

    @Test
    void loadUserById_missing_throws() {
        when(userRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.loadUserById(9L))
                .isInstanceOf(UsernameNotFoundException.class);
    }
}
