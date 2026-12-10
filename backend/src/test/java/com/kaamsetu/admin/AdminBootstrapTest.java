package com.kaamsetu.admin;

import com.kaamsetu.user.Role;
import com.kaamsetu.user.User;
import com.kaamsetu.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminBootstrapTest {

    @Mock
    private UserRepository userRepository;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Test
    void createsOneAdminWhenConfiguredAndNoneExists() {
        when(userRepository.existsByRole(Role.ADMIN)).thenReturn(false);
        when(userRepository.existsByPhone("9999999999")).thenReturn(false);

        AdminBootstrap bootstrap = new AdminBootstrap(
                userRepository, passwordEncoder, " 9999999999 ", "TempAdmin@123");

        bootstrap.run(null);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());

        User saved = captor.getValue();
        assertThat(saved.getPhone()).isEqualTo("9999999999");
        assertThat(saved.getRole()).isEqualTo(Role.ADMIN);
        assertThat(passwordEncoder.matches("TempAdmin@123", saved.getPasswordHash())).isTrue();
        assertThat(saved.isTest()).isFalse();
        assertThat(saved.isAgeConfirmed()).isTrue();
        assertThat(saved.isMustChangePassword()).isTrue();
        assertThat(saved.isBlocked()).isFalse();
        assertThat(saved.getDistrict()).isNotBlank();
        assertThat(saved.getTaluka()).isNotBlank();
        assertThat(saved.getVillage()).isNotBlank();
    }

    @Test
    void skipsWhenPhoneOrPasswordIsMissingOrBlank() {
        new AdminBootstrap(userRepository, passwordEncoder, "", "TempAdmin@123").run(null);
        new AdminBootstrap(userRepository, passwordEncoder, "9999999999", "   ").run(null);
        new AdminBootstrap(userRepository, passwordEncoder, null, null).run(null);

        verifyNoInteractions(userRepository);
    }

    @Test
    void skipsWhenAdminAlreadyExists() {
        when(userRepository.existsByRole(Role.ADMIN)).thenReturn(true);

        AdminBootstrap bootstrap = new AdminBootstrap(
                userRepository, passwordEncoder, "9999999999", "TempAdmin@123");

        bootstrap.run(null);

        verify(userRepository, never()).save(any());
    }

    @Test
    void skipsWhenConfiguredPhoneAlreadyBelongsToAnotherUser() {
        when(userRepository.existsByRole(Role.ADMIN)).thenReturn(false);
        when(userRepository.existsByPhone("9999999999")).thenReturn(true);

        AdminBootstrap bootstrap = new AdminBootstrap(
                userRepository, passwordEncoder, "9999999999", "TempAdmin@123");

        bootstrap.run(null);

        verify(userRepository, never()).save(any());
    }
}
