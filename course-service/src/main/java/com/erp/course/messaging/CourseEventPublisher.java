package com.erp.course.messaging;

import com.erp.common.config.RabbitMqConstants;
import com.erp.common.event.CourseEvent;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CourseEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(CourseEventPublisher.class);
    private final RabbitTemplate rabbitTemplate;

    public void publish(CourseEvent event) {
        rabbitTemplate.convertAndSend(RabbitMqConstants.EXCHANGE, RabbitMqConstants.COURSE_ROUTING_KEY, event);
        log.info("Published course event type={} courseId={} tenant={}",
                event.eventType(), event.courseId(), event.tenantId());
    }
}
