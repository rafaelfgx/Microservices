package com.company.configurationservice.configuration.handlers;

import com.company.configurationservice.configuration.Configuration;
import com.company.configurationservice.configuration.ConfigurationRepository;
import com.company.configurationservice.configuration.events.ConfigurationChangedEvent;
import com.company.configurationservice.configuration.requests.UpdateConfigurationValueRequest;
import com.company.starter.mediator.RequestResponseHandler;
import com.company.starter.outbox.OutboxService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
@Component
public class UpdateConfigurationValueHandler implements RequestResponseHandler<UpdateConfigurationValueRequest, ResponseEntity<Void>> {
    private final ConfigurationRepository configurationRepository;
    private final OutboxService outboxService;

    @Transactional
    @Override
    public ResponseEntity<Void> handle(final UpdateConfigurationValueRequest request) {
        configurationRepository.findById(request.id()).ifPresent(configuration -> update(configuration, request));
        return ResponseEntity.noContent().build();
    }

    private void update(final Configuration configuration, final UpdateConfigurationValueRequest request) {
        configuration.updateValue(request.value());
        configurationRepository.save(configuration);
        outboxService.save("configurations.changed", "configurations", new ConfigurationChangedEvent());
    }
}
