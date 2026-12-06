package com.company.configurationservice.configuration.handlers;

import com.company.configurationservice.configuration.ConfigurationRepository;
import com.company.configurationservice.configuration.requests.ListConfigurationByGroupRequest;
import com.company.starter.configuration.Configuration;
import com.company.starter.mediator.RequestResponseHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@RequiredArgsConstructor
@Component
public class ListConfigurationByGroupHandler implements RequestResponseHandler<ListConfigurationByGroupRequest, ResponseEntity<List<Configuration>>> {
    private final ConfigurationRepository configurationRepository;

    @Override
    public ResponseEntity<List<Configuration>> handle(final ListConfigurationByGroupRequest request) {
        return ResponseEntity.of(Optional.of(configurationRepository.findByGroup(request.group(), Configuration.class)).filter(configurations -> !configurations.isEmpty()));
    }
}
