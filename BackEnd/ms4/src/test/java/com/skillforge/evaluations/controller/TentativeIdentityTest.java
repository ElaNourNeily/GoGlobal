package com.skillforge.evaluations.controller;

import com.skillforge.evaluations.dto.TentativeResponse;
import com.skillforge.evaluations.entity.TentativeStatut;
import com.skillforge.evaluations.exception.ResourceNotFoundException;
import com.skillforge.evaluations.service.TentativeService;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class TentativeIdentityTest {
    private final TentativeService service = mock(TentativeService.class);
    private final TentativeController controller = new TentativeController(service);

    @Test
    void jwtSubjectTakesPrecedenceOverLegacyUserId() {
        UUID user = UUID.randomUUID(), spoof = UUID.randomUUID(), evaluation = UUID.randomUUID();
        controller.genererQuestionnaire(evaluation, spoof, user);
        verify(service).genererQuestionnaire(evaluation, user);
        when(service.findByUser(user)).thenReturn(List.of());
        controller.findByUser(spoof, user);
        verify(service).findByUser(user);
    }

    @Test
    void anotherUserCannotCorrectOrReadAnAttempt() {
        UUID id = UUID.randomUUID(), owner = UUID.randomUUID(), other = UUID.randomUUID();
        when(service.findById(id)).thenReturn(new TentativeResponse(id, UUID.randomUUID(), owner,
                Map.of(), 0.0, TentativeStatut.EN_COURS, null, null));
        assertThatThrownBy(() -> controller.findById(id, other)).isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> controller.corriger(id, other)).isInstanceOf(ResourceNotFoundException.class);
        verify(service, never()).corriger(id);
    }
}
