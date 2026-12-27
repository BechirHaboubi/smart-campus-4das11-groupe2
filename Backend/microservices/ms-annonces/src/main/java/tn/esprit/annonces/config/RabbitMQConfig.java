package tn.esprit.annonces.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.annotation.EnableRabbit;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.CachingConnectionFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableRabbit
public class RabbitMQConfig {

    public static final String EVENTS_EXCHANGE = "smartcampus.events";
    public static final String DLX_EXCHANGE = "smartcampus.events.dlx";
    public static final String DLQ_NAME = "smartcampus.events.dlq";
    public static final String RK_CONTENT_CREATED = "content.created";

    // Queue dédiée à ms-annonces (supprime la compétition avec ms-evenements sur annonceQueue)
    public static final String ANNONCES_AUDIT_QUEUE = "annonces.audit.queue";
    public static final String ANNONCE_QUEUE = "annonceQueue";

    @Bean
    public TopicExchange smartCampusEventsExchange() {
        return new TopicExchange(EVENTS_EXCHANGE, true, false);
    }

    @Bean
    public DirectExchange smartCampusDlxExchange() {
        return new DirectExchange(DLX_EXCHANGE, true, false);
    }

    @Bean
    public Queue smartCampusDlq() {
        return QueueBuilder.durable(DLQ_NAME).build();
    }

    @Bean
    public Binding dlqBinding(Queue smartCampusDlq, DirectExchange smartCampusDlxExchange) {
        return BindingBuilder.bind(smartCampusDlq).to(smartCampusDlxExchange).with(DLQ_NAME);
    }

    @Bean
    public Queue annoncesAuditQueue() {
        return QueueBuilder.durable(ANNONCES_AUDIT_QUEUE)
                .withArgument("x-dead-letter-exchange", DLX_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", DLQ_NAME)
                .build();
    }

    @Bean
    public Binding contentCreatedAuditBinding(Queue annoncesAuditQueue, TopicExchange smartCampusEventsExchange) {
        return BindingBuilder.bind(annoncesAuditQueue)
                .to(smartCampusEventsExchange)
                .with(RK_CONTENT_CREATED);
    }

    @Bean
    public ConnectionFactory connectionFactory(
            @Value("${spring.rabbitmq.host:localhost}") String host,
            @Value("${spring.rabbitmq.port:5672}") int port,
            @Value("${spring.rabbitmq.username:guest}") String username,
            @Value("${spring.rabbitmq.password:guest}") String password) {
        CachingConnectionFactory factory = new CachingConnectionFactory(host, port);
        factory.setUsername(username);
        factory.setPassword(password);
        return factory;
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        return new RabbitTemplate(connectionFactory);
    }

    @Bean
    public RabbitAdmin rabbitAdmin(ConnectionFactory connectionFactory) {
        return new RabbitAdmin(connectionFactory);
    }

    @Bean
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(ConnectionFactory connectionFactory) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        return factory;
    }
}
