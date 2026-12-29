package dev.hagsoft.apapachoapi.modules.carecircle.presentation;

import dev.hagsoft.apapachoapi.modules.carecircle.business.CareRecipientService;
import dev.hagsoft.apapachoapi.modules.carecircle.business.dto.CareRecipientResponse;
import dev.hagsoft.apapachoapi.modules.carecircle.business.dto.SaveCareRecipientRequest;
import dev.hagsoft.apapachoapi.shared.security.CurrentAccountProvider;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/** Traduce HTTP a llamadas al servicio. Sin reglas de negocio. */
@RestController
@RequestMapping("/api/v1/care-recipients")
@RequiredArgsConstructor
public class CareRecipientController {

    private final CareRecipientService service;
    private final CurrentAccountProvider currentAccount;

    @PostMapping
    public ResponseEntity<CareRecipientResponse> create(@Valid @RequestBody SaveCareRecipientRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.create(currentAccount.currentAccountId(), request));
    }

    @GetMapping
    public ResponseEntity<List<CareRecipientResponse>> findMine() {
        return ResponseEntity.ok(service.findMine(currentAccount.currentAccountId()));
    }

    @GetMapping("/{recipientId}")
    public ResponseEntity<CareRecipientResponse> findOne(@PathVariable UUID recipientId) {
        return ResponseEntity.ok(service.findOne(recipientId, currentAccount.currentAccountId()));
    }

    @PutMapping("/{recipientId}")
    public ResponseEntity<CareRecipientResponse> update(@PathVariable UUID recipientId,
                                                        @Valid @RequestBody SaveCareRecipientRequest request) {
        return ResponseEntity.ok(service.update(recipientId, currentAccount.currentAccountId(), request));
    }
}
