package com.erp.student.websocket;

import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.stereotype.Component;

/**
 * Ensures clients can only subscribe to their own tenant topics.
 */
@Component
public class TenantTopicSubscriptionInterceptor implements ChannelInterceptor {

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(message);
        if (StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {
            String destination = accessor.getDestination();
            Object tenantId = accessor.getSessionAttributes() == null
                    ? null
                    : accessor.getSessionAttributes().get("tenantId");
            if (tenantId == null || destination == null) {
                throw new IllegalArgumentException("Unauthorized subscription");
            }
            String allowedPrefix = "/topic/tenant." + tenantId + ".";
            if (!destination.startsWith(allowedPrefix)) {
                throw new IllegalArgumentException("Cannot subscribe to another tenant topic");
            }
        }
        return message;
    }
}
