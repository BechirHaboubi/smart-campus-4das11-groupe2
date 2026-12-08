package tn.esprit.evenements.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import tn.esprit.evenements.config.ReservationsFeignConfig;
import tn.esprit.evenements.dto.ResourceDto;

@FeignClient(
        name = "ms-reservations",
        configuration = ReservationsFeignConfig.class
)
public interface ReservationsClient {

    @GetMapping("/api/resources/{id}")
    ResourceDto getResourceById(@PathVariable("id") Long id);
}
