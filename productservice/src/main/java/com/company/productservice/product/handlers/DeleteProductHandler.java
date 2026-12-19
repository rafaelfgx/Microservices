package com.company.productservice.product.handlers;

import com.company.productservice.product.ProductRepository;
import com.company.starter.mediator.IdRequest;
import com.company.starter.mediator.RequestResponseHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

@RequiredArgsConstructor
@Component
public class DeleteProductHandler implements RequestResponseHandler<IdRequest, ResponseEntity<Void>> {
    private final ProductRepository productRepository;

    @Override
    public ResponseEntity<Void> handle(final IdRequest request) {
        productRepository.deleteById(request.id());
        return ResponseEntity.noContent().build();
    }
}
