package com.company.configurationservice.configuration.handlers;

import com.company.configurationservice.configuration.ConfigurationMapper;
import com.company.configurationservice.configuration.ConfigurationRepository;
import com.company.configurationservice.configuration.events.ConfigurationChangedEvent;
import com.company.configurationservice.configuration.requests.UpdateConfigurationRequest;
import com.company.starter.mediator.RequestResponseHandler;
import com.company.starter.outbox.OutboxService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
@Component
public class UpdateConfigurationHandler implements RequestResponseHandler<UpdateConfigurationRequest, ResponseEntity<Void>> {
    private final ConfigurationMapper configurationMapper;
    private final ConfigurationRepository configurationRepository;
    private final OutboxService outboxService;

    @Transactional
    @Override
    public ResponseEntity<Void> handle(final UpdateConfigurationRequest request) {
        configurationRepository.save(configurationMapper.toConfiguration(request));
        outboxService.save("configurations.changed", "configurations", new ConfigurationChangedEvent());
        return ResponseEntity.noContent().build();
    }
}
