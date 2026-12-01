package esprit.canditature.Service;

import esprit.canditature.dto.Candidat;
import esprit.canditature.dto.CandidatureRequest;
import esprit.canditature.dto.CandidatureResponse;
import esprit.canditature.dto.CandidatureUpdateRequest;
import esprit.canditature.entity.Candidature;

import java.util.List;

public interface ICandidatureServices {

    Candidat getCandidatById(Long id);

    List<Candidature> findAll(Long candidateId, Long jobId);

    CandidatureResponse findById(Long id);

    Candidature add(CandidatureRequest request);

    Candidature update(Long id, CandidatureUpdateRequest request);

    void delete(Long id);
}
