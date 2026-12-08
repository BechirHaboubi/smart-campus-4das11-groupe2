
package tn.esprit.objetsperdus.entity;

import java.time.LocalDateTime;

public class Handover {

    private String point;
    private LocalDateTime handedAt;
    private String handedBy;

    public Handover() {
    }

    public Handover(String point, LocalDateTime handedAt, String handedBy) {
        this.point = point;
        this.handedAt = handedAt;
        this.handedBy = handedBy;
    }

    public String getPoint() {
        return point;
    }

    public void setPoint(String point) {
        this.point = point;
    }

    public LocalDateTime getHandedAt() {
        return handedAt;
    }

    public void setHandedAt(LocalDateTime handedAt) {
        this.handedAt = handedAt;
    }

    public String getHandedBy() {
        return handedBy;
    }

    public void setHandedBy(String handedBy) {
        this.handedBy = handedBy;
    }
}
