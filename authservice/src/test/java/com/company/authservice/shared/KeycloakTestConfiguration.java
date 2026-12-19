package com.company.authservice.shared;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.utility.MountableFile;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@TestConfiguration(proxyBeanMethods = false)
public class KeycloakTestConfiguration {
    private static final String SERVICE_ACCOUNT = "service-account-";

    private static final List<JsonNode> USERS = JsonMapper.shared().readTree(Objects.requireNonNull(KeycloakTestConfiguration.class.getResourceAsStream("/keycloak.json"))).path("users").valueStream().filter(user -> !user.path("username").asString().startsWith(SERVICE_ACCOUNT)).toList();

    private static final Set<String> USERNAMES = USERS.stream().map(user -> user.path("username").asString()).collect(Collectors.toSet());

    private static List<JsonNode> state = List.of();

    private static String adminToken;

    private static Instant adminTokenExpiration = Instant.MIN;

    private static final GenericContainer<?> CONTAINER = new GenericContainer<>("quay.io/keycloak/keycloak")
        .withEnv("KC_BOOTSTRAP_ADMIN_USERNAME", "admin")
        .withEnv("KC_BOOTSTRAP_ADMIN_PASSWORD", "password")
        .withEnv("KC_DB", "dev-mem")
        .withCopyFileToContainer(MountableFile.forClasspathResource("/keycloak.json"), "/opt/keycloak/data/import/keycloak.json")
        .withCommand("start-dev --import-realm")
        .withExposedPorts(8080)
        .waitingFor(Wait.forHttp("/realms/default").forPort(8080));

    @Bean
    public GenericContainer<?> keycloakContainer() {
        return CONTAINER;
    }

    @Bean
    public DynamicPropertyRegistrar keycloakProperties() {
        return registry -> {
            registry.add("spring.security.oauth2.resourceserver.jwt.issuer-uri", KeycloakTestConfiguration::issuerUri);
            registry.add("spring.http.serviceclient.keycloak.base-url", KeycloakTestConfiguration::url);
        };
    }

    public static void reset() {
        final var client = RestClient.builder().baseUrl(url() + "/admin/realms/default").defaultHeader("Authorization", "Bearer " + adminToken()).build();
        if (!state(client).equals(state)) {
            users(client).filter(user -> !USERNAMES.contains(user.path("username").asString())).forEach(user -> client.delete().uri("/users/{id}", user.path("id").asString()).retrieve().toBodilessEntity());
            client.post().uri("/partialImport").body(Map.of("ifResourceExists", "OVERWRITE", "users", USERS)).retrieve().toBodilessEntity();
            state = state(client);
        }
        client.delete().uri("/attack-detection/brute-force/users").retrieve().toBodilessEntity();
    }

    public static String serviceToken(final String clientId, final String clientSecret) {
        return token("default", Map.of("grant_type", "client_credentials", "client_id", clientId, "client_secret", clientSecret)).path("access_token").asString();
    }

    private static List<JsonNode> state(final RestClient client) {
        return users(client).flatMap(user -> Stream.of(user, client.get().uri("/users/{id}/credentials", user.path("id").asString()).retrieve().body(JsonNode.class))).toList();
    }

    private static Stream<JsonNode> users(final RestClient client) {
        return client.get().uri("/users?briefRepresentation=true&max=-1").retrieve().body(JsonNode.class).valueStream().filter(user -> !user.path("username").asString().startsWith(SERVICE_ACCOUNT));
    }

    private static String adminToken() {
        if (Instant.now().isAfter(adminTokenExpiration)) {
            final var response = token("master", Map.of("grant_type", "password", "client_id", "admin-cli", "username", "admin", "password", "password"));
            adminToken = response.path("access_token").asString();
            adminTokenExpiration = Instant.now().plusSeconds(response.path("expires_in").asLong() / 2);
        }
        return adminToken;
    }

    private static JsonNode token(final String realm, final Map<String, String> form) {
        return RestClient.create().post().uri(url() + "/realms/" + realm + "/protocol/openid-connect/token").contentType(MediaType.APPLICATION_FORM_URLENCODED).body(MultiValueMap.fromSingleValue(form)).retrieve().body(JsonNode.class);
    }

    private static String url() {
        return "http://" + CONTAINER.getHost() + ":" + CONTAINER.getMappedPort(8080);
    }

    private static String issuerUri() {
        return url() + "/realms/default";
    }
}
