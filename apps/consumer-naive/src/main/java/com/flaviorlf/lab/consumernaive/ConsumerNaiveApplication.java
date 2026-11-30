package com.flaviorlf.lab.consumernaive;

import com.flaviorlf.lab.common.messaging.EventWireFormat;
import org.springframework.context.annotation.Import;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@Import(EventWireFormat.class)
@SpringBootApplication
public class ConsumerNaiveApplication {

    public static void main(String[] args) {
        SpringApplication.run(ConsumerNaiveApplication.class, args);
    }
}
