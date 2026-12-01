package esprit.canditature.Service;

import esprit.canditature.dto.Candidat;
import esprit.canditature.dto.CandidatureRequest;
import esprit.canditature.dto.JobResponse;
import esprit.canditature.entity.Candidature;
import esprit.canditature.feignclient.CandidatClient;
import esprit.canditature.feignclient.JobClient;
import esprit.canditature.repository.CandidatureRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

@Service
public class CandidatureService implements ICandidatureServices {
    private final CandidatureRepository repositoy;
    private final CandidatClient candidatClient;
    private final JobClient jobClient;

    public CandidatureService(CandidatClient condidatClient, CandidatureRepository repositoy, CandidatClient candidatClient, JobClient jobClient) {
        this.candidatClient = candidatClient;
        this.repositoy = repositoy;
        this.jobClient = jobClient;
    }

    public CandidatureRequest add(CandidatureRequest request) {

        Candidat candidat = candidatClient.findById(request.candidateId());
        JobResponse job = jobClient.findById(request.jobId());

        Candidature saved = repositoy.save(new Candidature(request.candidateId(), request.jobId(), request.motivation(), LocalDate.now()));
        return request;
    }
}
