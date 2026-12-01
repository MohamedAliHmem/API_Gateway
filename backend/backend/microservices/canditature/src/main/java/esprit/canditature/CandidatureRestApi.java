package esprit.canditature;

import esprit.canditature.Service.ICandidatureServices;
import esprit.canditature.dto.Candidat;
import esprit.canditature.dto.CandidatureRequest;
import esprit.canditature.dto.CandidatureResponse;
import esprit.canditature.dto.CandidatureUpdateRequest;
import esprit.canditature.entity.Candidature;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/mic3/candidature")
public class CandidatureRestApi {

    private final ICandidatureServices candidatureService;

    public CandidatureRestApi(ICandidatureServices candidatureService) {
        this.candidatureService = candidatureService;
    }

    @GetMapping("/hello")
    public String sayHello() {
        return "Hello Im microservice 3!";
    }

    @GetMapping("/candidat/{id}")
    public Candidat getCandidat(@PathVariable Long id) {
        return candidatureService.getCandidatById(id);
    }

    @GetMapping("/applications")
    public List<Candidature> findAll(
            @RequestParam(required = false) Long candidateId,
            @RequestParam(required = false) Long jobId) {
        return candidatureService.findAll(candidateId, jobId);
    }

    @GetMapping("/applications/{id}")
    public CandidatureResponse findById(@PathVariable Long id) {
        return candidatureService.findById(id);
    }

    @PostMapping("/applications")
    public ResponseEntity<Candidature> create(@Valid @RequestBody CandidatureRequest request) {
        Candidature created = candidatureService.add(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.getId())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/applications/{id}")
    public Candidature update(@PathVariable Long id, @RequestBody CandidatureUpdateRequest request) {
        return candidatureService.update(id, request);
    }

    @DeleteMapping("/applications/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        candidatureService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
