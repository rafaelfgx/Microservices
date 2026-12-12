package com.company.authservice.shared;

import com.company.authservice.auth.AuthRequest;
import com.company.authservice.auth.AuthResponse;
import com.company.authservice.keycloak.KeycloakAdminClient;
import com.company.authservice.keycloak.KeycloakUser;
import com.company.starter.otp.Otp;
import com.company.starter.otp.OtpService;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import tools.jackson.databind.json.JsonMapper;

import java.util.UUID;
import java.util.stream.Stream;

@AutoConfigureMockMvc
@Import(SpringBootTestConfiguration.class)
@SpringBootTest
public abstract class IntegrationTest {
    @Autowired
    protected MockMvcTester mvc;

    @Autowired
    protected JsonMapper json;

    @Autowired
    protected KeycloakAdminClient keycloakAdminClient;

    @Autowired
    protected MongoTemplate mongo;

    @Autowired
    protected OtpService otpService;

    @Autowired
    private OAuth2AuthorizedClientService authorizedClientService;

    protected String authorization;

    @BeforeEach
    void beforeEach() {
        KeycloakTestConfiguration.reset();
        mongo.remove(new Query(), Otp.class);
        authorizedClientService.removeAuthorizedClient("default", "default");
        authorization = "Bearer " + tokens(auth(Data.AUTH_REQUEST_VALID)).accessToken();
    }

    protected String otpKey(final String login) {
        return otpKey(Data.OTP_ID, login);
    }

    protected String otpKey(final UUID otpId, final String login) {
        return Stream
            .concat(keycloakAdminClient.searchByUsername(login).stream(), keycloakAdminClient.searchByEmail(login).stream())
            .filter(KeycloakUser::verified)
            .findFirst()
            .map(user -> otpId + ":" + user.id() + ":" + user.email())
            .orElseGet(otpId::toString);
    }

    protected void saveUnverifiedUser() {
        final var result = mvc.post().uri("/users").header("Authorization", bearerToken("customerservice")).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Data.SAVE_USER_REQUEST)).exchange();
        Assertions.assertThat(result).hasStatus(HttpStatus.OK);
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
