package com.erp.auth.messaging;

import com.erp.common.config.RabbitMqConstants;
import com.erp.common.event.TenantEvent;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TenantEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(TenantEventPublisher.class);

    private final RabbitTemplate rabbitTemplate;

    public void publish(TenantEvent event) {
        rabbitTemplate.convertAndSend(RabbitMqConstants.EXCHANGE, RabbitMqConstants.TENANT_ROUTING_KEY, event);
        log.info("Published tenant event type={} tenantId={}", event.eventType(), event.tenantId());
    }
}
