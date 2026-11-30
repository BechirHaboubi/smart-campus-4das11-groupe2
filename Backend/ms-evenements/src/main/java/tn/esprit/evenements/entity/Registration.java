package tn.esprit.evenements.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import tn.esprit.evenements.entity.enums.RegistrationStatus;

import java.time.LocalDateTime;

@Entity
public class Registration {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "event_id")
    @JsonIgnore
    private Event event;

    private String userId;

    @Enumerated(EnumType.STRING)
    private RegistrationStatus status;

    private Integer waitlistRank;
    private LocalDateTime registeredAt;

    public Registration() {}

    // ---- Getters & Setters ----

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Event getEvent() { return event; }
    public void setEvent(Event event) { this.event = event; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public RegistrationStatus getStatus() { return status; }
    public void setStatus(RegistrationStatus status) { this.status = status; }

    public Integer getWaitlistRank() { return waitlistRank; }
    public void setWaitlistRank(Integer waitlistRank) { this.waitlistRank = waitlistRank; }

    public LocalDateTime getRegisteredAt() { return registeredAt; }
    public void setRegisteredAt(LocalDateTime registeredAt) { this.registeredAt = registeredAt; }

    // Helper to get eventId without exposing the whole Event in JSON
    public Long getEventId() {
        return event != null ? event.getId() : null;
    }
}
