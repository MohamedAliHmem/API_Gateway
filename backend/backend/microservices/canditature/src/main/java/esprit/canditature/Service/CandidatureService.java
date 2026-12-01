package esprit.canditature.Service;

import esprit.canditature.dto.Candidat;
import esprit.canditature.dto.CandidatureRequest;
import esprit.canditature.dto.CandidatureResponse;
import esprit.canditature.dto.CandidatureUpdateRequest;
import esprit.canditature.dto.JobResponse;
import esprit.canditature.entity.Candidature;
import esprit.canditature.exception.BadRequestException;
import esprit.canditature.exception.ConflictException;
import esprit.canditature.exception.ResourceNotFoundException;
import esprit.canditature.feignclient.CandidatClient;
import esprit.canditature.feignclient.JobClient;
import esprit.canditature.repository.CandidatureRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class CandidatureService implements ICandidatureServices {

    private final CandidatureRepository repository;
    private final CandidatClient candidatClient;
    private final JobClient jobClient;

    public CandidatureService(CandidatureRepository repository,
                              CandidatClient candidatClient,
                              JobClient jobClient) {
        this.repository = repository;
        this.candidatClient = candidatClient;
        this.jobClient = jobClient;
    }

    @Override
    public Candidat getCandidatById(Long id) {
        return candidatClient.findById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Candidature> findAll(Long candidateId, Long jobId) {
        if (candidateId != null && jobId != null) {
            return repository.findByCandidateIdAndJobId(candidateId, jobId);
        }
        if (candidateId != null) {
            return repository.findByCandidateId(candidateId);
        }
        if (jobId != null) {
            return repository.findByJobId(jobId);
        }
        return repository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public CandidatureResponse findById(Long id) {
        Candidature candidature = getOrThrow(id);
        Candidat candidate = candidatClient.findById(candidature.getCandidateId());
        JobResponse job = jobClient.findById(candidature.getJobId());
        return new CandidatureResponse(
                candidature.getId(),
                candidature.getMotivation(),
                candidature.getApplicationDate(),
                candidate,
                job
        );
    }

    @Override
    @Transactional
    public Candidature add(CandidatureRequest request) {
        LocalDate applicationDate = resolveValidDate(request.applicationDate());

        // Rules 1 & 2: verify remote candidate and job exist (Feign NotFound -> 404, unavailable -> 503)
        candidatClient.findById(request.candidateId());
        JobResponse job = jobClient.findById(request.jobId());

        // Rule 3: job must be open for applications
        if (!Boolean.TRUE.equals(job.available())) {
            throw new ConflictException("Job with id " + request.jobId() + " is not available");
        }

        // Rule 4: a candidate can apply at most once to the same job
        if (repository.existsByCandidateIdAndJobId(request.candidateId(), request.jobId())) {
            throw new ConflictException(
                    "Candidate " + request.candidateId() + " has already applied to job " + request.jobId()
            );
        }

        Candidature candidature = new Candidature(
                request.candidateId(),
                request.jobId(),
                request.motivation().trim(),
                applicationDate
        );
        return repository.save(candidature);
    }

    @Override
    @Transactional
    public Candidature update(Long id, CandidatureUpdateRequest request) {
        Candidature candidature = getOrThrow(id);

        if (request.motivation() != null) {
            if (request.motivation().isBlank()) {
                throw new BadRequestException("motivation must not be blank");
            }
            candidature.setMotivation(request.motivation().trim());
        }

        if (request.applicationDate() != null) {
            candidature.setApplicationDate(resolveValidDate(request.applicationDate()));
        }

        return repository.save(candidature);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Candidature candidature = getOrThrow(id);
        repository.delete(candidature);
    }

    private Candidature getOrThrow(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Candidature", id));
    }

    // Rule 5: applicationDate defaults to today and cannot be in the future
    private LocalDate resolveValidDate(LocalDate date) {
        LocalDate effectiveDate = date != null ? date : LocalDate.now();
        if (effectiveDate.isAfter(LocalDate.now())) {
            throw new BadRequestException("applicationDate cannot be in the future");
        }
        return effectiveDate;
    }
}
