package com.company.configurationservice.configuration.handlers;

import com.company.configurationservice.configuration.ConfigurationMapper;
import com.company.configurationservice.configuration.ConfigurationRepository;
import com.company.configurationservice.configuration.requests.UpdateConfigurationRequest;
import com.company.starter.mediator.RequestResponseHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

@RequiredArgsConstructor
@Component
public class UpdateConfigurationHandler implements RequestResponseHandler<UpdateConfigurationRequest, ResponseEntity<Void>> {
    private final ConfigurationMapper configurationMapper;
    private final ConfigurationRepository configurationRepository;

    @Override
    public ResponseEntity<Void> handle(final UpdateConfigurationRequest request) {
        configurationRepository.save(configurationMapper.toConfiguration(request));
        return ResponseEntity.noContent().build();
    }
}
