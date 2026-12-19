package com.company.paymentservice.payment;

import com.company.paymentservice.payment.domains.Payment;
import com.company.paymentservice.payment.domains.PaymentStatus;
import com.company.paymentservice.payment.requests.ListPaymentRequest;
import com.company.paymentservice.payment.responses.PaymentResponse;
import org.mapstruct.factory.Mappers;
import org.springframework.data.domain.Example;
import org.springframework.data.domain.ExampleMatcher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;
import java.util.UUID;

public interface PaymentRepository extends MongoRepository<Payment, UUID> {
    ExampleMatcher matcher = ExampleMatcher.matching().withStringMatcher(ExampleMatcher.StringMatcher.CONTAINING).withIgnoreCase();
    PaymentMapper mapper = Mappers.getMapper(PaymentMapper.class);

    <T> Optional<T> findById(final UUID id, final Class<T> type);

    boolean existsByOrderId(final UUID orderId);

    <T> Optional<T> findByOrderId(final UUID orderId, final Class<T> type);

    <T> Page<T> findByStatus(final PaymentStatus status, final Pageable pageable, final Class<T> type);

    default Page<PaymentResponse> findBy(final ListPaymentRequest request) {
        return findBy(Example.of(mapper.toPayment(request), matcher), query -> query.as(PaymentResponse.class).page(request.pageable()));
    }
}
