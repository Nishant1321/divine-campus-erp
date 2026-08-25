package com.erp.course.messaging;

import com.erp.common.config.RabbitMqConstants;
import com.erp.common.event.TenantEvent;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;

@Configuration
public class CourseRabbitConfig {

    @Bean
    public Queue courseTenantQueue() {
        return new Queue(RabbitMqConstants.COURSE_TENANT_QUEUE, true);
    }

    @Bean
    public Binding courseTenantBinding(Queue courseTenantQueue, TopicExchange erpExchange) {
        return BindingBuilder.bind(courseTenantQueue).to(erpExchange).with(RabbitMqConstants.TENANT_ROUTING_KEY);
    }
}

@Component
@RequiredArgsConstructor
class CourseTenantEventListener {

    private static final Logger log = LoggerFactory.getLogger(CourseTenantEventListener.class);

    @RabbitListener(queues = RabbitMqConstants.COURSE_TENANT_QUEUE)
    public void onTenantEvent(TenantEvent event) {
        log.info("Course service received tenant event type={} tenantId={} status={}",
                event.eventType(), event.tenantId(), event.status());
    }
}
