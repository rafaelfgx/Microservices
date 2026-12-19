package com.company.starter.configurations;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.OAuth2AccessToken;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

class SecurityConfigurationTest {
    static final String REGISTRATION = "default";

    @Test
    void shouldAuthorizeWithRegistrationPrincipalWhenRequestHasUserPrincipal() {
        final var registration = ClientRegistration
            .withRegistrationId(REGISTRATION)
            .clientId(REGISTRATION)
            .clientSecret(REGISTRATION)
            .authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS)
            .tokenUri("http://localhost/token")
            .build();
        final var token = new OAuth2AccessToken(OAuth2AccessToken.TokenType.BEARER, "token", Instant.now(), Instant.now().plus(1, ChronoUnit.HOURS));
        final var authorizedClient = new OAuth2AuthorizedClient(registration, REGISTRATION, token);
        final var repository = Mockito.mock(ClientRegistrationRepository.class);
        Mockito.when(repository.findByRegistrationId(REGISTRATION)).thenReturn(registration);
        final var service = Mockito.mock(OAuth2AuthorizedClientService.class);
        Mockito.when(service.loadAuthorizedClient(REGISTRATION, REGISTRATION)).thenReturn(authorizedClient);
        final var manager = new SecurityConfiguration().oAuth2AuthorizedClientManager(repository, service);
        Assertions.assertThat(manager.authorize(OAuth2AuthorizeRequest.withClientRegistrationId(REGISTRATION).principal("first").build())).isSameAs(authorizedClient);
        Assertions.assertThat(manager.authorize(OAuth2AuthorizeRequest.withClientRegistrationId(REGISTRATION).principal("second").build())).isSameAs(authorizedClient);
        Mockito.verify(service, Mockito.times(2)).loadAuthorizedClient(REGISTRATION, REGISTRATION);
    }
}
