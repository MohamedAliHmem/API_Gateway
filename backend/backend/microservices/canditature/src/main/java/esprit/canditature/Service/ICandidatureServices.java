package esprit.canditature.Service;

import esprit.canditature.dto.CandidatureRequest;

public interface ICandidatureServices {
    default CandidatureRequest add(CandidatureRequest request) {
        return null;
    }
}
