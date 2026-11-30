package com.flaviorlf.lab.common.messaging;

import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flaviorlf.lab.common.model.EventMessage;
import jakarta.jms.Message;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.jms.support.converter.MappingJackson2MessageConverter;
import org.springframework.jms.support.converter.MessageType;

@Configuration(proxyBeanMethods = false)
public class EventWireFormat {
    @Bean
    @Profile("rabbit")
    Jackson2JsonMessageConverter rabbitEventConverter(ObjectMapper mapper) {
        return new Jackson2JsonMessageConverter(mapper, EventMessage.class.getPackageName());
    }

    @Bean
    @Profile("artemis")
    MappingJackson2MessageConverter jmsEventConverter(ObjectMapper mapper) {
        // The events queue has one schema; don't resolve Java classes from sender headers.
        var converter = new MappingJackson2MessageConverter() {
            @Override
            protected JavaType getJavaTypeForMessage(Message message) {
                return mapper.constructType(EventMessage.class);
            }
        };
        converter.setObjectMapper(mapper);
        converter.setTargetType(MessageType.TEXT);
        return converter;
    }
}
