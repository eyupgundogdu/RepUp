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
    private final UserService service = new UserService(repository, encoder);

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
}
