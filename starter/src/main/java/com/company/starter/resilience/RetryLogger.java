package com.company.starter.resilience;

import lombok.CustomLog;
import org.springframework.context.event.EventListener;
import org.springframework.resilience.retry.MethodRetryEvent;
import org.springframework.stereotype.Component;

@CustomLog
@Component
public class RetryLogger {
    @EventListener
    public void log(final MethodRetryEvent event) {
        (event.isRetryAborted() ? log.at().error() : log.at().warn())
            .marker("Retry")
            .message(event.isRetryAborted() ? "Aborted" : "Failed")
            .attribute("method", event.getMethod().getName())
            .exception(event.getFailure())
            .log();
    }
}
