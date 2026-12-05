package com.company.authservice.shared;

import com.company.authservice.auth.AuthRequest;
import com.company.authservice.auth.AuthResponse;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import tools.jackson.databind.json.JsonMapper;

@AutoConfigureMockMvc
@Import(SpringBootTestConfiguration.class)
@SpringBootTest
public abstract class IntegrationTest {
    @Autowired
    protected MockMvcTester mvc;

    @Autowired
    protected JsonMapper json;

    @Autowired
    protected OAuth2AuthorizedClientService authorizedClientService;

    protected String authorization;

    @BeforeEach
    void beforeEach() {
        KeycloakTestConfiguration.reset();
        authorizedClientService.removeAuthorizedClient("default", "anonymousUser");
        authorization = "Bearer " + tokens(auth(Data.AUTH_REQUEST_VALID)).accessToken();
    }

    protected MvcTestResult auth(final AuthRequest request) {
        return post("/auth", request);
    }

    protected MvcTestResult post(final String uri, final Object body) {
        return mvc.post().uri(uri).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)).exchange();
    }

    protected AuthResponse tokens(final MvcTestResult result) {
        final var response = Assertions.assertThat(result).hasStatus(HttpStatus.OK).bodyJson().convertTo(AuthResponse.class).actual();
        Assertions.assertThat(response.accessToken()).isNotBlank();
        Assertions.assertThat(response.refreshToken()).isNotBlank();
        Assertions.assertThat(response.accessTokenExpiresIn()).isPositive();
        Assertions.assertThat(response.refreshTokenExpiresIn()).isPositive();
        return response;
    }

    protected static String bearerToken(final String clientId) {
        return "Bearer " + KeycloakTestConfiguration.serviceToken(clientId, clientId);
    }
}
