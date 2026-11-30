package com.flaviorlf.lab.producer;

import com.flaviorlf.lab.common.model.EventMessage;
import jakarta.jms.Session;
import jakarta.jms.TextMessage;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jms.core.JmsTemplate;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class EventWireFormatTest {
    private final EventMessage event = new EventMessage(UUID.randomUUID(), "ORDER_CREATED",
            UUID.randomUUID(), "CUST-1", new BigDecimal("19.90"), Instant.now());

    private ConfigurableApplicationContext app(String profile) {
        return new SpringApplicationBuilder(ProducerApiApplication.class)
                .profiles(profile).web(WebApplicationType.NONE).run();
    }

    @Test
    void rabbitRoundTripsTheEventAsJson() {
        try (var ctx = app("rabbit")) {
            var converter = ctx.getBean(RabbitTemplate.class).getMessageConverter();
            var message = converter.toMessage(event, new MessageProperties());
            assertEquals("application/json", message.getMessageProperties().getContentType());
            assertEquals(event, converter.fromMessage(message));
        }
    }

    @Test
    void artemisRoundTripsTheEventAsText() throws Exception {
        try (var ctx = app("artemis")) {
            Session session = mock(Session.class);
            when(session.createTextMessage(anyString())).thenAnswer(call -> {
                TextMessage text = mock(TextMessage.class);
                String body = call.getArgument(0);
                when(text.getText()).thenReturn(body);
                return text;
            });
            var converter = ctx.getBean(JmsTemplate.class).getMessageConverter();
            assertEquals(event, converter.fromMessage(converter.toMessage(event, session)));
        }
    }
}
