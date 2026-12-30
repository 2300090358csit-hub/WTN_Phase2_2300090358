package lab.broker;

import org.springframework.kafka.test.EmbeddedKafkaKraftBroker;
import java.util.concurrent.CountDownLatch;

// Standalone, single-node Apache Kafka for local demonstrations.
public class Application {
    public static void main(String[] args) throws Exception {
        var broker = new EmbeddedKafkaKraftBroker(1, 1, "student-events");
        broker.afterPropertiesSet();
        Runtime.getRuntime().addShutdownHook(new Thread(broker::destroy));
        System.out.println("KAFKA_BOOTSTRAP=" + broker.getBrokersAsString());
        new CountDownLatch(1).await();
    }
}
