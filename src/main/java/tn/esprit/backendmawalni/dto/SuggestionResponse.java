package tn.esprit.backendmawalni.dto;

public class SuggestionResponse {

    private String content;
    private Double similarityScore;

    public SuggestionResponse() {}

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public Double getSimilarityScore() { return similarityScore; }
    public void setSimilarityScore(Double similarityScore) { this.similarityScore = similarityScore; }
}
