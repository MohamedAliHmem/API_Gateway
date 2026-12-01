package esprit.canditature.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Candidature {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long candidateId;

    private Long jobId;

    private String motivation;

    private LocalDate applicationDate;

    public Candidature(Long aLong, Long aLong1, String motivation, LocalDate now) {
        this.candidateId = aLong;
        this.jobId = aLong1;
        this.motivation = motivation;
        this.applicationDate = now;
    }
}