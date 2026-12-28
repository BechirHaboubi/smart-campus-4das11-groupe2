package tn.esprit.objetsperdus.config;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * ms-objets-perdus only PUBLISHES. It declares the exchange; the queue (and its bindings,
 * retry and dead-letter settings) belong to the consumer, ms-notifications.
 */
@Configuration
public class RabbitConfig {

    public static final String EXCHANGE = "smartcampus.events";

    public static final String RK_MATCH_PROPOSED = "item.match-proposed";
    public static final String RK_CLAIM_APPROVED = "claim.approved";
    public static final String RK_CLAIM_REJECTED = "claim.rejected";
    public static final String RK_ITEM_RETURNED  = "item.returned";

    @Bean
    public TopicExchange smartCampusExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    // Spring Boot plugs this converter into RabbitTemplate automatically
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
