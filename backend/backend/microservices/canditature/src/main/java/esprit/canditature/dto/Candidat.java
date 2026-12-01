package esprit.canditature.dto;

public record Candidat(Long id, String firstName, String lastName, String email, String telephone, Address adresse) {
}
