package esprit.canditature.dto;

import java.time.LocalDate;

public record CandidatureUpdateRequest(String motivation, LocalDate applicationDate) {
}
