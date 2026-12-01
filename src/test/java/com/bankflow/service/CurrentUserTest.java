package com.bankflow.service;

import com.bankflow.exception.ApiException;
import com.bankflow.model.AppUser;
import com.bankflow.repo.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CurrentUserTest {

    @Mock
    private UserRepository users;

    @InjectMocks
    private CurrentUser currentUser;

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void getReturnsAuthenticatedUser() {
        AppUser user = new AppUser();
        user.id = 1L;
        user.email = "alice@example.com";
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("alice@example.com", null, List.of()));
        when(users.findByEmail("alice@example.com")).thenReturn(Optional.of(user));

        assertThat(currentUser.get()).isSameAs(user);
    }

    @Test
    void getThrowsUnauthorizedWhenNoAuthentication() {
        SecurityContextHolder.clearContext();

        assertThatThrownBy(() -> currentUser.get())
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).status).isEqualTo(HttpStatus.UNAUTHORIZED));
    }

    @Test
    void getThrowsUnauthorizedWhenNotAuthenticated() {
        TestingAuthenticationToken token = new TestingAuthenticationToken("alice@example.com", null);
        token.setAuthenticated(false);
        SecurityContextHolder.getContext().setAuthentication(token);

        assertThatThrownBy(() -> currentUser.get())
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).status).isEqualTo(HttpStatus.UNAUTHORIZED));
    }

    @Test
    void getThrowsUnauthorizedWhenUserMissingInRepository() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("ghost@example.com", null, List.of()));
        when(users.findByEmail("ghost@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> currentUser.get())
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).status).isEqualTo(HttpStatus.UNAUTHORIZED));
    }
}
