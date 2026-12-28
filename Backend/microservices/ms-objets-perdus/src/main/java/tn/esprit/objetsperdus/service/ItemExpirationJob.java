package tn.esprit.objetsperdus.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Items nobody claimed within 30 days (expiresAt) pass to EXPIRED. */
@Component
public class ItemExpirationJob {

    private static final Logger log = LoggerFactory.getLogger(ItemExpirationJob.class);

    private final ItemService itemService;

    public ItemExpirationJob(ItemService itemService) {
        this.itemService = itemService;
    }

    // first run 1 minute after startup, then every hour
    @Scheduled(initialDelay = 60_000, fixedRate = 3_600_000)
    public void expireOverdueItems() {
        int count = itemService.expireOverdueItems();
        if (count > 0) {
            log.info("{} unclaimed item(s) expired", count);
        }
    }
}
