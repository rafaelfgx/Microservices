package com.company.starter.mediator.handlers;

import com.company.starter.mediator.IdRequest;
import com.company.starter.mediator.RequestResponseHandler;

import java.util.UUID;

public class IdRequestHandlerImpl implements RequestResponseHandler<IdRequest, UUID> {
    @Override
    public UUID handle(final IdRequest request) {
        return request.id();
    }
}
