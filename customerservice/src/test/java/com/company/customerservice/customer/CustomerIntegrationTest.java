package com.company.customerservice.customer;

import com.company.customerservice.customer.domains.Customer;
import com.company.customerservice.customer.domains.OtpType;
import com.company.customerservice.customer.requests.CreateCustomerRequest;
import com.company.customerservice.customer.responses.CustomerResponse;
import com.company.customerservice.shared.Data;
import com.company.customerservice.shared.SpringBootTestConfiguration;
import com.company.starter.clients.auth.AuthClient;
import com.company.starter.clients.auth.dtos.UpdateEmailRequest;
import com.company.starter.clients.auth.dtos.UserResponse;
import com.company.starter.otp.GenerateOtpRequest;
import com.company.starter.otp.Otp;
import com.company.starter.otp.OtpService;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.web.client.HttpClientErrorException;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@AutoConfigureMockMvc(addFilters = false)
@Import(SpringBootTestConfiguration.class)
@SpringBootTest
class CustomerIntegrationTest {
    @Autowired
    MockMvcTester mvc;

    @Autowired
    JsonMapper json;

    @Autowired
    MongoTemplate mongo;

    @Autowired
    AuthClient authClient;

    @Autowired
    OtpService otpService;

    @BeforeEach
    void beforeEach() {
        mongo.getDb().drop();
        Mockito.clearInvocations(authClient);
        Mockito.when(authClient.get(ArgumentMatchers.any())).thenReturn(ResponseEntity.notFound().build());
    }

    @ParameterizedTest
    @ValueSource(strings = {"?name=inexistent", "/" + Data.NIL_UUID})
    void shouldReturnNotFoundWhenCustomerDoesNotExist(final String uri) {
        mongo.save(Data.CUSTOMER);
        final var result = mvc.get().uri("/customers" + uri).exchange();
        Assertions.assertThat(result).hasStatus(HttpStatus.NOT_FOUND);
    }

    @ParameterizedTest
    @ValueSource(strings = {"page=0", "size=99999", "sort=id", "sort=name", "sort=name,asc", "sort=name,desc", "name=" + Data.NAME})
    void shouldReturnOkWhenCustomersExist(final String uri) {
        mongo.save(Data.CUSTOMER);
        final var result = mvc.get().uri("/customers?" + uri).exchange();
        Assertions.assertThat(result).hasStatus(HttpStatus.OK);
    }

    @Test
    void shouldReturnOkWhenCustomerExists() {
        mongo.save(Data.CUSTOMER);
        final var result = mvc.get().uri("/customers/{id}", Data.ID).exchange();
        Assertions.assertThat(result).hasStatus(HttpStatus.OK).bodyJson().convertTo(CustomerResponse.class).isEqualTo(Data.CUSTOMER_RESPONSE);
    }

    @Test
    void shouldCreateCustomerWithTheIdOfTheUser() {
        final var userId = saveUser();
        final var result = create(Data.CREATE_CUSTOMER_REQUEST);
        Assertions.assertThat(result).hasStatus(HttpStatus.CREATED).bodyJson().convertTo(UUID.class).isEqualTo(userId);
        Assertions.assertThat(mongo.findAll(Customer.class)).singleElement().usingRecursiveComparison().isEqualTo(new Customer(userId, Data.NAME, Data.EMAIL, Data.USERNAME));
        Assertions.assertThat(mongo.findAll(Otp.class)).singleElement().satisfies(otp -> {
            Assertions.assertThat(otp.getType()).isEqualTo(OtpType.CUSTOMER_VERIFY.name());
            Assertions.assertThat(otp.getKey()).isEqualTo(Data.EMAIL);
            Assertions.assertThat(otp.getHash()).isNotBlank();
        });
    }

    @Test
    void shouldNotGenerateOtpWhenCustomerCannotBeSaved() {
        Mockito.when(authClient.save(ArgumentMatchers.any())).thenReturn(ResponseEntity.status(HttpStatus.CREATED).build());
        Assertions.assertThat(create(Data.CREATE_CUSTOMER_REQUEST)).hasStatus(HttpStatus.INTERNAL_SERVER_ERROR);
        Assertions.assertThat(mongo.findAll(Customer.class)).isEmpty();
        Assertions.assertThat(mongo.findAll(Otp.class)).isEmpty();
    }

    @Test
    void shouldVerifyTheUserOfTheCustomerOnlyOnce() {
        mongo.save(Data.CUSTOMER);
        final var otp = generateOtp(Data.EMAIL);
        Assertions.assertThat(verify(Data.ID, otp)).hasStatus(HttpStatus.NO_CONTENT);
        Mockito.verify(authClient).verify(Data.CUSTOMER.getId());
        Assertions.assertThat(verify(Data.ID, otp)).hasStatus(HttpStatus.BAD_REQUEST);
        Mockito.verify(authClient, Mockito.times(1)).verify(ArgumentMatchers.any());
    }

    @Test
    void shouldNotVerifyCustomerReplacedByAnotherRegistration() {
        final var replacedId = saveUser();
        Assertions.assertThat(create(Data.CREATE_CUSTOMER_REQUEST)).hasStatus(HttpStatus.CREATED);
        final var id = saveUser();
        Assertions.assertThat(create(Data.CREATE_CUSTOMER_REQUEST)).hasStatus(HttpStatus.CREATED);
        Assertions.assertThat(verify(replacedId.toString(), Data.OTP)).hasStatus(HttpStatus.BAD_REQUEST);
        Mockito.verify(authClient, Mockito.never()).verify(ArgumentMatchers.any());
        Assertions.assertThat(mongo.findAll(Customer.class)).singleElement().extracting(Customer::getId).isEqualTo(id);
    }

    @Test
    void shouldReturnSameErrorWhenVerifyingUnknownCustomerOrIncorrectOtp() {
        mongo.save(Data.CUSTOMER);

        for (final var id : List.of(Data.NIL_UUID, Data.ID)) {
            Assertions.assertThat(verify(id, Data.OTP)).hasStatus(HttpStatus.BAD_REQUEST).bodyJson().extractingPath("$.detail").isEqualTo("OTP is invalid or expired");
        }

        Mockito.verify(authClient, Mockito.never()).verify(ArgumentMatchers.any());
    }

    @Test
    void shouldReturnBadRequestWhenVerifyingInvalidCustomerId() {
        Assertions.assertThat(verify("invalid", Data.OTP)).hasStatus(HttpStatus.BAD_REQUEST);
        Mockito.verify(authClient, Mockito.never()).verify(ArgumentMatchers.any());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " "})
    void shouldRejectBlankVerificationOtp(final String otp) {
        mongo.save(Data.CUSTOMER);
        Assertions.assertThat(verify(Data.ID, otp)).hasStatus(HttpStatus.BAD_REQUEST);
        Mockito.verify(authClient, Mockito.never()).verify(ArgumentMatchers.any());
    }

    @Test
    void shouldRejectMissingOtp() {
        final var result = mvc.patch().uri("/customers/{id}/verify", Data.ID).contentType(MediaType.APPLICATION_JSON).content("{}").exchange();
        Assertions.assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        Mockito.verify(authClient, Mockito.never()).verify(ArgumentMatchers.any());
    }

    @Test
    void shouldRejectIncorrectOtpAndLimitAttempts() {
        mongo.save(Data.CUSTOMER);
        final var otp = generateOtp(Data.EMAIL);

        for (var attempt = 0; attempt < 3; attempt++) {
            Assertions.assertThat(verify(Data.ID, "incorrect")).hasStatus(HttpStatus.BAD_REQUEST);
        }

        Assertions.assertThat(verify(Data.ID, otp)).hasStatus(HttpStatus.BAD_REQUEST);
        Mockito.verify(authClient, Mockito.never()).verify(ArgumentMatchers.any());
    }

    @Test
    void shouldRejectOtpForAnotherCustomer() {
        mongo.save(Data.CUSTOMER);
        final var otp = generateOtp("another@mail.com");
        Assertions.assertThat(verify(Data.ID, otp)).hasStatus(HttpStatus.BAD_REQUEST);
        Mockito.verify(authClient, Mockito.never()).verify(ArgumentMatchers.any());
    }

    @Test
    void shouldRejectExpiredOtp() {
        mongo.save(Data.CUSTOMER);
        final var otp = generateOtp(Data.EMAIL);
        mongo.updateFirst(Query.query(Criteria.where("key").is(Data.EMAIL)), new Update().set("timestamp", Instant.now().minus(Duration.ofHours(1))), Otp.class);
        Assertions.assertThat(verify(Data.ID, otp)).hasStatus(HttpStatus.BAD_REQUEST);
        Mockito.verify(authClient, Mockito.never()).verify(ArgumentMatchers.any());
    }

    @Test
    void shouldPropagateAuthServiceFailureWhenVerifyingCustomer() {
        mongo.save(Data.CUSTOMER);
        final var otp = generateOtp(Data.EMAIL);
        final var forbidden = new HttpClientErrorException(HttpStatus.FORBIDDEN, "Forbidden", null, null, null);
        forbidden.setBodyConvertFunction(_ -> ProblemDetail.forStatus(HttpStatus.FORBIDDEN));
        Mockito.when(authClient.verify(Data.CUSTOMER.getId())).thenThrow(forbidden).thenReturn(ResponseEntity.noContent().build());
        Assertions.assertThat(verify(Data.ID, otp)).hasStatus(HttpStatus.FORBIDDEN);
        Assertions.assertThat(verify(Data.ID, otp)).hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    void shouldGenerateVerificationOtpOnlyForExistingCustomer() {
        Assertions.assertThat(mvc.post().uri("/customers/{id}/verify/otp", Data.NIL_UUID).exchange()).hasStatus(HttpStatus.NO_CONTENT);
        Assertions.assertThat(mongo.findAll(Otp.class)).isEmpty();
        mongo.save(Data.CUSTOMER);
        Assertions.assertThat(mvc.post().uri("/customers/{id}/verify/otp", Data.ID).exchange()).hasStatus(HttpStatus.NO_CONTENT);
        Assertions.assertThat(mongo.findAll(Otp.class)).singleElement().extracting(Otp::getKey).isEqualTo(Data.EMAIL);
    }

    @ParameterizedTest
    @CsvSource({"true,0", "false,1"})
    void shouldGenerateVerificationOtpOnlyWhenEmailIsNotVerified(final boolean emailVerified, final int otps) {
        mongo.save(Data.CUSTOMER);
        Mockito.when(authClient.get(Data.CUSTOMER.getId())).thenReturn(ResponseEntity.ok(new UserResponse(emailVerified)));
        Assertions.assertThat(mvc.post().uri("/customers/{id}/verify/otp", Data.ID).exchange()).hasStatus(HttpStatus.NO_CONTENT);
        Assertions.assertThat(mongo.findAll(Otp.class)).hasSize(otps);
    }

    @Test
    void shouldReturnBadRequestWhenGeneratingVerificationOtpForInvalidCustomerId() {
        Assertions.assertThat(mvc.post().uri("/customers/{id}/verify/otp", "invalid").exchange()).hasStatus(HttpStatus.BAD_REQUEST);
    }

    @ParameterizedTest
    @CsvSource({Data.EMAIL + "," + Data.USERNAME, Data.EMAIL + ",another", "another@mail.com," + Data.USERNAME})
    void shouldReplaceCustomerWhenEmailOrUsernameIsRegisteredAgain(final String email, final String username) {
        final var another = new Customer(UUID.randomUUID(), Data.NAME, "kept@mail.com", "kept");
        mongo.save(Data.CUSTOMER);
        mongo.save(another);
        final var userId = saveUser();
        final var result = create(new CreateCustomerRequest(Data.NAME_UPDATED, email, username, Data.PASSWORD));
        Assertions.assertThat(result).hasStatus(HttpStatus.CREATED);
        Assertions.assertThat(mongo.findAll(Customer.class)).usingRecursiveFieldByFieldElementComparator().containsExactlyInAnyOrder(another, new Customer(userId, Data.NAME_UPDATED, email, username));
    }

    @Test
    void shouldReturnConflictAndKeepCustomerWhenUserAlreadyExists() {
        mongo.save(Data.CUSTOMER);
        final var conflict = new HttpClientErrorException(HttpStatus.CONFLICT, "Conflict", null, null, null);
        conflict.setBodyConvertFunction(_ -> ProblemDetail.forStatus(HttpStatus.CONFLICT));
        Mockito.when(authClient.save(ArgumentMatchers.any())).thenThrow(conflict).thenReturn(ResponseEntity.status(HttpStatus.CREATED).body(UUID.randomUUID()));
        final var result = create(Data.CREATE_CUSTOMER_REQUEST);
        Assertions.assertThat(result).hasStatus(HttpStatus.CONFLICT);
        Assertions.assertThat(mongo.findAll(Customer.class)).usingRecursiveFieldByFieldElementComparator().containsExactly(Data.CUSTOMER);
    }

    @ParameterizedTest
    @ValueSource(strings = {Data.NIL_UUID, Data.ID})
    void shouldReturnNoContentWhenUpdatingCustomer(final String id) {
        mongo.save(Data.CUSTOMER);
        final var result = mvc.put().uri("/customers/{id}", id).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Data.UPDATE_CUSTOMER_REQUEST)).exchange();
        Assertions.assertThat(result).hasStatus(HttpStatus.NO_CONTENT);
    }

    @Test
    void shouldKeepEmailAndUsernameWhenUpdatingCustomer() {
        mongo.save(Data.CUSTOMER);
        final var result = mvc.put().uri("/customers/{id}", Data.ID).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Data.UPDATE_CUSTOMER_REQUEST)).exchange();
        Assertions.assertThat(result).hasStatus(HttpStatus.NO_CONTENT);
        Assertions.assertThat(mongo.findAll(Customer.class)).singleElement().usingRecursiveComparison().isEqualTo(new Customer(UUID.fromString(Data.ID), Data.NAME_UPDATED, Data.EMAIL, Data.USERNAME));
    }

    @Test
    void shouldUpdateEmailOfCustomerAndUserOnlyOnce() {
        mongo.save(Data.CUSTOMER);
        final var otp = generateEmailUpdateOtp(Data.NEW_EMAIL);
        Assertions.assertThat(updateEmail(Data.ID, "NEW@mail.com", otp)).hasStatus(HttpStatus.NO_CONTENT);
        Mockito.verify(authClient).updateEmail(Data.CUSTOMER.getId(), new UpdateEmailRequest(Data.NEW_EMAIL));
        Assertions.assertThat(mongo.findAll(Customer.class)).singleElement().usingRecursiveComparison().isEqualTo(new Customer(UUID.fromString(Data.ID), Data.NAME, Data.NEW_EMAIL, Data.USERNAME));
        Assertions.assertThat(updateEmail(Data.ID, Data.NEW_EMAIL, otp)).hasStatus(HttpStatus.BAD_REQUEST);
        Mockito.verify(authClient, Mockito.times(1)).updateEmail(ArgumentMatchers.any(), ArgumentMatchers.any());
    }

    @Test
    void shouldReturnNotFoundWhenChangingEmailOfUnknownCustomer() {
        Assertions.assertThat(updateEmail(Data.NIL_UUID, Data.NEW_EMAIL, Data.OTP)).hasStatus(HttpStatus.NOT_FOUND);
        Mockito.verify(authClient, Mockito.never()).updateEmail(ArgumentMatchers.any(), ArgumentMatchers.any());
    }

    @Test
    void shouldKeepCustomerEmailWhenAuthServiceRejectsEmailUpdate() {
        mongo.save(Data.CUSTOMER);
        final var otp = generateEmailUpdateOtp(Data.NEW_EMAIL);
        final var conflict = new HttpClientErrorException(HttpStatus.CONFLICT, "Conflict", null, null, null);
        conflict.setBodyConvertFunction(_ -> ProblemDetail.forStatus(HttpStatus.CONFLICT));
        Mockito.when(authClient.updateEmail(ArgumentMatchers.any(), ArgumentMatchers.any())).thenThrow(conflict).thenReturn(ResponseEntity.noContent().build());
        Assertions.assertThat(updateEmail(Data.ID, Data.NEW_EMAIL, otp)).hasStatus(HttpStatus.CONFLICT);
        Assertions.assertThat(mongo.findAll(Customer.class)).usingRecursiveFieldByFieldElementComparator().containsExactly(Data.CUSTOMER);
    }

    @Test
    void shouldRejectEmailUpdateWithIncorrectOtpAndLimitAttempts() {
        mongo.save(Data.CUSTOMER);
        final var otp = generateEmailUpdateOtp(Data.NEW_EMAIL);

        for (var attempt = 0; attempt < 3; attempt++) {
            Assertions.assertThat(updateEmail(Data.ID, Data.NEW_EMAIL, "incorrect")).hasStatus(HttpStatus.BAD_REQUEST);
        }

        Assertions.assertThat(updateEmail(Data.ID, Data.NEW_EMAIL, otp)).hasStatus(HttpStatus.BAD_REQUEST);
        Mockito.verify(authClient, Mockito.never()).updateEmail(ArgumentMatchers.any(), ArgumentMatchers.any());
    }

    @Test
    void shouldRejectEmailUpdateWithOtpOfAnotherEmail() {
        mongo.save(Data.CUSTOMER);
        final var otp = generateEmailUpdateOtp("another@mail.com");
        Assertions.assertThat(updateEmail(Data.ID, Data.NEW_EMAIL, otp)).hasStatus(HttpStatus.BAD_REQUEST);
        Mockito.verify(authClient, Mockito.never()).updateEmail(ArgumentMatchers.any(), ArgumentMatchers.any());
    }

    @Test
    void shouldRejectEmailUpdateWithOtpOfAnotherCustomer() {
        mongo.save(Data.CUSTOMER);
        final var otp = generateEmailUpdateOtp(Data.NIL_UUID, Data.NEW_EMAIL);
        Assertions.assertThat(updateEmail(Data.ID, Data.NEW_EMAIL, otp)).hasStatus(HttpStatus.BAD_REQUEST);
        Mockito.verify(authClient, Mockito.never()).updateEmail(ArgumentMatchers.any(), ArgumentMatchers.any());
    }

    @Test
    void shouldRejectEmailUpdateWithVerificationOtp() {
        mongo.save(Data.CUSTOMER);
        final var otp = generateOtp(Data.NEW_EMAIL);
        Assertions.assertThat(updateEmail(Data.ID, Data.NEW_EMAIL, otp)).hasStatus(HttpStatus.BAD_REQUEST);
        Mockito.verify(authClient, Mockito.never()).updateEmail(ArgumentMatchers.any(), ArgumentMatchers.any());
    }

    @ParameterizedTest
    @CsvSource({"'',1234567890", "' ',1234567890", "invalid,1234567890", Data.NEW_EMAIL + ",''", Data.NEW_EMAIL + ",' '"})
    void shouldRejectInvalidEmailUpdate(final String email, final String otp) {
        mongo.save(Data.CUSTOMER);
        Assertions.assertThat(updateEmail(Data.ID, email, otp)).hasStatus(HttpStatus.BAD_REQUEST);
        Mockito.verify(authClient, Mockito.never()).updateEmail(ArgumentMatchers.any(), ArgumentMatchers.any());
    }

    @Test
    void shouldGenerateEmailUpdateOtpOnlyForExistingCustomer() {
        Assertions.assertThat(updateEmailOtp(Data.NIL_UUID, "NEW@mail.com")).hasStatus(HttpStatus.NOT_FOUND);
        Assertions.assertThat(mongo.findAll(Otp.class)).isEmpty();
        mongo.save(Data.CUSTOMER);
        Assertions.assertThat(updateEmailOtp(Data.ID, "NEW@mail.com")).hasStatus(HttpStatus.NO_CONTENT);
        Assertions.assertThat(mongo.findAll(Otp.class)).singleElement().satisfies(otp -> {
            Assertions.assertThat(otp.getType()).isEqualTo(OtpType.CUSTOMER_UPDATE_EMAIL.name());
            Assertions.assertThat(otp.getKey()).isEqualTo(Data.ID + ":" + Data.NEW_EMAIL);
        });
    }

    @Test
    void shouldKeepCustomerWhenItsUserStillExists() {
        mongo.save(Data.CUSTOMER);
        saveUser();
        Mockito.when(authClient.get(Data.CUSTOMER.getId())).thenReturn(ResponseEntity.ok(new UserResponse(true)));
        create(Data.CREATE_CUSTOMER_REQUEST);
        Assertions.assertThat(mongo.findAll(Customer.class)).contains(Data.CUSTOMER);
    }

    @Test
    void shouldKeepCustomerWhenChangingToItsEmailAndItsUserStillExists() {
        final var another = new Customer(UUID.randomUUID(), Data.NAME, Data.NEW_EMAIL, "another");
        mongo.save(Data.CUSTOMER);
        mongo.save(another);
        Mockito.when(authClient.get(another.getId())).thenReturn(ResponseEntity.ok(new UserResponse(true)));
        updateEmail(Data.ID, Data.NEW_EMAIL, generateEmailUpdateOtp(Data.NEW_EMAIL));
        Assertions.assertThat(mongo.findAll(Customer.class)).contains(another);
    }

    @Test
    void shouldUpdateEmailToEmailOfUnverifiedCustomer() {
        final var pending = new Customer(UUID.randomUUID(), Data.NAME, Data.NEW_EMAIL, "another");
        mongo.save(Data.CUSTOMER);
        mongo.save(pending);
        Mockito.when(authClient.get(pending.getId())).thenReturn(ResponseEntity.ok(new UserResponse(false)), ResponseEntity.notFound().build());
        Assertions.assertThat(updateEmailOtp(Data.ID, Data.NEW_EMAIL)).hasStatus(HttpStatus.NO_CONTENT);
        Assertions.assertThat(updateEmail(Data.ID, Data.NEW_EMAIL, generateEmailUpdateOtp(Data.NEW_EMAIL))).hasStatus(HttpStatus.NO_CONTENT);
        Assertions.assertThat(mongo.findAll(Customer.class)).singleElement().extracting(Customer::getEmail).isEqualTo(Data.NEW_EMAIL);
    }

    @Test
    void shouldReturnConflictAndNotGenerateEmailUpdateOtpWhenEmailBelongsToAnotherCustomer() {
        mongo.save(Data.CUSTOMER);
        mongo.save(new Customer(UUID.randomUUID(), Data.NAME, Data.NEW_EMAIL, "another"));
        Mockito.when(authClient.get(ArgumentMatchers.any())).thenReturn(ResponseEntity.ok(new UserResponse(true)));
        Assertions.assertThat(updateEmailOtp(Data.ID, "NEW@mail.com")).hasStatus(HttpStatus.CONFLICT);
        Assertions.assertThat(mongo.findAll(Otp.class)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "invalid"})
    void shouldRejectInvalidEmailForEmailUpdateOtp(final String email) {
        mongo.save(Data.CUSTOMER);
        Assertions.assertThat(updateEmailOtp(Data.ID, email)).hasStatus(HttpStatus.BAD_REQUEST);
        Assertions.assertThat(mongo.findAll(Otp.class)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {Data.NIL_UUID, Data.ID})
    void shouldDeleteUserAndCustomerWithTheSameId(final String id) {
        mongo.save(Data.CUSTOMER);
        final var result = mvc.delete().uri("/customers/" + id).exchange();
        Assertions.assertThat(result).hasStatus(HttpStatus.NO_CONTENT);
        Mockito.verify(authClient).delete(UUID.fromString(id));
        Assertions.assertThat(mongo.findById(UUID.fromString(id), Customer.class)).isNull();
    }

    private UUID saveUser() {
        final var userId = UUID.randomUUID();
        Mockito.when(authClient.save(ArgumentMatchers.any())).thenReturn(ResponseEntity.status(HttpStatus.CREATED).body(userId));
        return userId;
    }

    private MvcTestResult create(final CreateCustomerRequest request) {
        return mvc.post().uri("/customers").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(request)).exchange();
    }

    private MvcTestResult updateEmail(final String id, final String email, final String otp) {
        return mvc.patch().uri("/customers/{id}/email", id).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of("email", email, "otp", otp))).exchange();
    }

    private MvcTestResult updateEmailOtp(final String id, final String email) {
        return mvc.post().uri("/customers/{id}/email/otp", id).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of("email", email))).exchange();
    }

    private String generateEmailUpdateOtp(final String email) {
        return generateEmailUpdateOtp(Data.ID, email);
    }

    private String generateEmailUpdateOtp(final String id, final String email) {
        return otpService.generate(new GenerateOtpRequest(OtpType.CUSTOMER_UPDATE_EMAIL.name(), id + ":" + email));
    }

    private MvcTestResult verify(final String id, final String otp) {
        return mvc.patch().uri("/customers/{id}/verify", id).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of("otp", otp))).exchange();
    }

    private String generateOtp(final String email) {
        return otpService.generate(new GenerateOtpRequest(OtpType.CUSTOMER_VERIFY.name(), email));
    }
}
