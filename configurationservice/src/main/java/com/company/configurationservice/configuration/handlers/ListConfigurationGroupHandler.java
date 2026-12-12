package com.company.configurationservice.configuration.handlers;

import com.company.configurationservice.configuration.ConfigurationRepository;
import com.company.starter.mediator.ResponseHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@RequiredArgsConstructor
@Component
public class ListConfigurationGroupHandler implements ResponseHandler<ResponseEntity<List<String>>> {
    private final ConfigurationRepository configurationRepository;

    @Override
    public ResponseEntity<List<String>> handle() {
        return ResponseEntity.of(Optional.of(configurationRepository.findGroups()).filter(groups -> !groups.isEmpty()));
    }
}
