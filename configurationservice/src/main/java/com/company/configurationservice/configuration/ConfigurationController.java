package com.company.configurationservice.configuration;

import com.company.configurationservice.configuration.handlers.CreateConfigurationHandler;
import com.company.configurationservice.configuration.handlers.DeleteConfigurationHandler;
import com.company.configurationservice.configuration.handlers.GetConfigurationHandler;
import com.company.configurationservice.configuration.handlers.ListConfigurationByGroupHandler;
import com.company.configurationservice.configuration.handlers.ListConfigurationGroupHandler;
import com.company.configurationservice.configuration.handlers.ListConfigurationHandler;
import com.company.configurationservice.configuration.handlers.UpdateConfigurationHandler;
import com.company.configurationservice.configuration.handlers.UpdateConfigurationValueHandler;
import com.company.configurationservice.configuration.requests.CreateConfigurationRequest;
import com.company.configurationservice.configuration.requests.DeleteConfigurationRequest;
import com.company.configurationservice.configuration.requests.GetConfigurationRequest;
import com.company.configurationservice.configuration.requests.ListConfigurationByGroupRequest;
import com.company.configurationservice.configuration.requests.UpdateConfigurationRequest;
import com.company.configurationservice.configuration.requests.UpdateConfigurationValueRequest;
import com.company.starter.configuration.Configuration;
import com.company.starter.mediator.Mediator;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RequestMapping("/configurations")
@RequiredArgsConstructor
@RestController
public class ConfigurationController {
    private final Mediator mediator;

    @GetMapping
    public ResponseEntity<List<Configuration>> list() {
        return mediator.handleResponse(ListConfigurationHandler.class);
    }

    @GetMapping("{id}")
    public ResponseEntity<Configuration> get(@PathVariable final String id) {
        return mediator.handle(GetConfigurationHandler.class, new GetConfigurationRequest(id));
    }

    @GetMapping("groups")
    public ResponseEntity<List<String>> listGroups() {
        return mediator.handleResponse(ListConfigurationGroupHandler.class);
    }

    @GetMapping("groups/{group}")
    public ResponseEntity<List<Configuration>> listByGroup(@PathVariable final String group) {
        return mediator.handle(ListConfigurationByGroupHandler.class, new ListConfigurationByGroupRequest(group));
    }

    @PostMapping
    public ResponseEntity<Void> create(@RequestBody @Valid final CreateConfigurationRequest request) {
        return mediator.handle(CreateConfigurationHandler.class, request);
    }

    @PutMapping("{id}")
    public ResponseEntity<Void> update(@PathVariable final String id, @RequestBody @Valid final UpdateConfigurationRequest request) {
        return mediator.handle(UpdateConfigurationHandler.class, request.withId(id));
    }

    @PatchMapping("{id}/value/{value}")
    public ResponseEntity<Void> updateValue(@PathVariable final String id, @PathVariable final String value) {
        return mediator.handle(UpdateConfigurationValueHandler.class, new UpdateConfigurationValueRequest(id, value));
    }

    @DeleteMapping("{id}")
    public ResponseEntity<Void> delete(@PathVariable final String id) {
        return mediator.handle(DeleteConfigurationHandler.class, new DeleteConfigurationRequest(id));
    }
}
