package tn.esprit.annonces.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import tn.esprit.annonces.config.EventsFeignConfig;
import tn.esprit.annonces.dto.EventDto;

@FeignClient(
        name = "ms-evenements",
        configuration = EventsFeignConfig.class
)
public interface EventsClient {

    @GetMapping("/api/events/{id}")
    EventDto getEventById(@PathVariable("id") Long id);
}
