package com.repup.service;

import com.repup.domain.AppUser;
import com.repup.dto.RegistrationForm;
import com.repup.repository.AppUserRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserServiceTest {

    private final AppUserRepository repository = mock(AppUserRepository.class);
    private final PasswordEncoder encoder = PasswordEncoderFactories.createDelegatingPasswordEncoder();
    private final com.repup.repository.UserProfileRepository profiles = mock(com.repup.repository.UserProfileRepository.class);
    private final UserService service = new UserService(repository, encoder, profiles);

    @Test
    void registerStoresLowerCasedEmailAndBcryptHash() {
        when(repository.save(any(AppUser.class))).thenAnswer(i -> i.getArgument(0));

        service.register(new RegistrationForm("  Sam@Example.COM ", " Sam ", "secret123", "secret123"));

        ArgumentCaptor<AppUser> saved = ArgumentCaptor.forClass(AppUser.class);
        verify(repository).save(saved.capture());
        assertThat(saved.getValue().getEmail()).isEqualTo("sam@example.com");
        assertThat(saved.getValue().getDisplayName()).isEqualTo("Sam");
        assertThat(saved.getValue().getPasswordHash()).startsWith("{bcrypt}").doesNotContain("secret123");
        assertThat(encoder.matches("secret123", saved.getValue().getPasswordHash())).isTrue();
    }

    @Test
    void registerRejectsDuplicateEmailCaseInsensitively() {
        when(repository.existsByEmail("sam@example.com")).thenReturn(true);

        assertThatThrownBy(() -> service.register(new RegistrationForm("SAM@example.com", "Sam", "secret123", "secret123")))
                .isInstanceOf(EmailAlreadyUsedException.class);
    }

    @Test
    void changePasswordNeedsTheCurrentPassword() {
        AppUser sam = new AppUser("sam@example.com", encoder.encode("old-password"), "Sam");
        when(repository.findByEmail("sam@example.com")).thenReturn(java.util.Optional.of(sam));

        assertThat(service.changePassword("sam@example.com", "wrong", "new-password")).isFalse();
        assertThat(encoder.matches("old-password", sam.getPasswordHash())).isTrue();

        assertThat(service.changePassword("sam@example.com", "old-password", "new-password")).isTrue();
        assertThat(encoder.matches("new-password", sam.getPasswordHash())).isTrue();
    }

    @Test
    void deleteAccountNeedsThePassword() {
        AppUser sam = new AppUser("sam@example.com", encoder.encode("old-password"), "Sam");
        when(repository.findByEmail("sam@example.com")).thenReturn(java.util.Optional.of(sam));

        assertThat(service.deleteAccount("sam@example.com", "wrong")).isFalse();
        org.mockito.Mockito.verify(repository, org.mockito.Mockito.never()).delete(any());
        assertThat(service.deleteAccount("sam@example.com", "old-password")).isTrue();
        verify(repository).delete(sam);
    }
}
