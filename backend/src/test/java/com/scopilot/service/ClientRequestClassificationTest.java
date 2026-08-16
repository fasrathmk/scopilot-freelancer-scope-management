package com.scopilot.service;

import com.scopilot.entity.ScopeVersion;
import com.scopilot.entity.enums.RequestClassification;
import com.scopilot.repository.AnalysisResultRepository;
import com.scopilot.repository.ClientRequestRepository;
import com.scopilot.service.ai.GeminiService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

class ClientRequestClassificationTest {

    private final ClientRequestAnalysisService service = new ClientRequestAnalysisService(
            mock(GeminiService.class),
            mock(ScopeDNAService.class),
            mock(DigitalTwinService.class),
            mock(ReplySuggestionService.class),
            mock(ClientRequestRepository.class),
            mock(AnalysisResultRepository.class)
    );

    @Test
    void vagueRequestRequiresClarification() {
        var result = service.heuristic("Make it better.", new ScopeVersion());
        assertEquals(RequestClassification.CLARIFICATION_REQUIRED, result.classification());
    }

    @Test
    void businessCardIsNewScope() {
        ScopeVersion version = new ScopeVersion();
        version.setConceptLimit(2);
        var result = service.heuristic("Can you also design a business card using this logo?", version);
        assertEquals(RequestClassification.NEW_SCOPE, result.classification());
        assertEquals("Business card design", result.detectedScopeItems().get(0));
    }

    @Test
    void smallVisualTweakIsNormalRevision() {
        var result = service.heuristic("Please make the icon slightly bigger.", new ScopeVersion());
        assertEquals(RequestClassification.NORMAL_REVISION, result.classification());
    }
}
