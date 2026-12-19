package com.company.customerservice.customer.domains;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.UUID;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
@AllArgsConstructor
@Builder
@EqualsAndHashCode(of = "id")
@Getter
@Document("customers")
public class Customer {
    @Id
    @NotNull
    private UUID id;

    @NotBlank
    private String name;

    @Indexed(unique = true)
    @Email
    @NotBlank
    private String email;

    @Indexed(unique = true)
    @NotBlank
    private String username;
}
