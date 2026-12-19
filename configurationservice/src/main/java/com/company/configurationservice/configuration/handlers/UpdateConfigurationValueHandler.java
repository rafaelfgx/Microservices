package com.company.configurationservice.configuration.handlers;

import com.company.configurationservice.configuration.Configuration;
import com.company.configurationservice.configuration.ConfigurationRepository;
import com.company.configurationservice.configuration.requests.UpdateConfigurationValueRequest;
import com.company.starter.mediator.RequestResponseHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

@RequiredArgsConstructor
@Component
public class UpdateConfigurationValueHandler implements RequestResponseHandler<UpdateConfigurationValueRequest, ResponseEntity<Void>> {
    private final ConfigurationRepository configurationRepository;

    @Override
    public ResponseEntity<Void> handle(final UpdateConfigurationValueRequest request) {
        configurationRepository.findById(request.id()).ifPresent(configuration -> update(configuration, request));
        return ResponseEntity.noContent().build();
    }

    private void update(final Configuration configuration, final UpdateConfigurationValueRequest request) {
        configuration.updateValue(request.value());
        configurationRepository.save(configuration);
    }
}
