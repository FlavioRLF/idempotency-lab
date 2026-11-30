package com.flaviorlf.lab.consumeridempotent;

import com.flaviorlf.lab.common.messaging.EventWireFormat;
import org.springframework.context.annotation.Import;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@Import(EventWireFormat.class)
@SpringBootApplication
public class ConsumerIdempotentApplication {

    public static void main(String[] args) {
        SpringApplication.run(ConsumerIdempotentApplication.class, args);
    }
}
