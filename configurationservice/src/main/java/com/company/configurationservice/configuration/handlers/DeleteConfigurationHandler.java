package com.company.configurationservice.configuration.handlers;

import com.company.configurationservice.configuration.ConfigurationRepository;
import com.company.configurationservice.configuration.events.ConfigurationChangedEvent;
import com.company.configurationservice.configuration.requests.DeleteConfigurationRequest;
import com.company.starter.mediator.RequestResponseHandler;
import com.company.starter.outbox.OutboxService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
@Component
public class DeleteConfigurationHandler implements RequestResponseHandler<DeleteConfigurationRequest, ResponseEntity<Void>> {
    private final ConfigurationRepository configurationRepository;
    private final OutboxService outboxService;

    @Transactional
    @Override
    public ResponseEntity<Void> handle(final DeleteConfigurationRequest request) {
        configurationRepository.deleteById(request.id());
        outboxService.save("configurations.changed", "configurations", new ConfigurationChangedEvent());
        return ResponseEntity.noContent().build();
    }
}
