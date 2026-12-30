package dev.hagsoft.apapachoapi.modules.agenda.presentation;

import dev.hagsoft.apapachoapi.modules.agenda.business.AgendaItemService;
import dev.hagsoft.apapachoapi.modules.agenda.business.AgendaService;
import dev.hagsoft.apapachoapi.modules.agenda.business.dto.AgendaItemResponse;
import dev.hagsoft.apapachoapi.modules.agenda.business.dto.CompleteOccurrenceRequest;
import dev.hagsoft.apapachoapi.modules.agenda.business.dto.CompletionResponse;
import dev.hagsoft.apapachoapi.modules.agenda.business.dto.CreateAgendaItemRequest;
import dev.hagsoft.apapachoapi.modules.agenda.business.dto.OccurrenceResponse;
import dev.hagsoft.apapachoapi.modules.agenda.business.dto.UpdateAgendaItemRequest;
import dev.hagsoft.apapachoapi.shared.security.CurrentAccountProvider;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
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

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** /agenda es la vista por días (calculada); /agenda-items son las actividades guardadas. */
@RestController
@RequestMapping("/api/v1/care-recipients/{recipientId}")
@RequiredArgsConstructor
public class AgendaController {

    private final AgendaService agendaService;
    private final AgendaItemService itemService;
    private final CurrentAccountProvider currentAccount;

    @GetMapping("/agenda")
    public ResponseEntity<List<OccurrenceResponse>> findBetween(@PathVariable UUID recipientId,
                                                                @RequestParam LocalDate from,
                                                                @RequestParam LocalDate to) {
        return ResponseEntity.ok(agendaService.findBetween(recipientId, currentAccount.currentAccountId(), from, to));
    }

    @PostMapping("/agenda-items")
    public ResponseEntity<AgendaItemResponse> create(@PathVariable UUID recipientId,
                                                     @Valid @RequestBody CreateAgendaItemRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(itemService.create(recipientId, currentAccount.currentAccountId(), request));
    }

    @GetMapping("/agenda-items/{itemId}")
    public ResponseEntity<AgendaItemResponse> findOne(@PathVariable UUID recipientId, @PathVariable UUID itemId) {
        return ResponseEntity.ok(itemService.findOne(recipientId, itemId, currentAccount.currentAccountId()));
    }

    @PutMapping("/agenda-items/{itemId}")
    public ResponseEntity<AgendaItemResponse> update(@PathVariable UUID recipientId, @PathVariable UUID itemId,
                                                     @Valid @RequestBody UpdateAgendaItemRequest request) {
        return ResponseEntity.ok(
                itemService.update(recipientId, itemId, currentAccount.currentAccountId(), request));
    }

    @DeleteMapping("/agenda-items/{itemId}")
    public ResponseEntity<Void> delete(@PathVariable UUID recipientId, @PathVariable UUID itemId) {
        itemService.delete(recipientId, itemId, currentAccount.currentAccountId());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/agenda-items/{itemId}/completions")
    public ResponseEntity<CompletionResponse> complete(@PathVariable UUID recipientId, @PathVariable UUID itemId,
                                                       @Valid @RequestBody CompleteOccurrenceRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(agendaService.complete(recipientId, itemId, currentAccount.currentAccountId(), request));
    }
}
