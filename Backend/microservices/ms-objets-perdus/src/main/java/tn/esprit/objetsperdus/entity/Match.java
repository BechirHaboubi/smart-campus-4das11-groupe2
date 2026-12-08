
package tn.esprit.objetsperdus.entity;

public class Match {

    private String otherItemId;
    private Double score;

    public Match() {
    }

    public Match(String otherItemId, Double score) {
        this.otherItemId = otherItemId;
        this.score = score;
    }

    public String getOtherItemId() {
        return otherItemId;
    }

    public void setOtherItemId(String otherItemId) {
        this.otherItemId = otherItemId;
    }

    public Double getScore() {
        return score;
    }

    public void setScore(Double score) {
        this.score = score;
    }
}
