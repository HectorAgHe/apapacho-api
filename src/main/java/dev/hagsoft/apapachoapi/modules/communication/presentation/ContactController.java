package dev.hagsoft.apapachoapi.modules.communication.presentation;

import dev.hagsoft.apapachoapi.modules.communication.business.ContactPhotoService;
import dev.hagsoft.apapachoapi.modules.communication.business.ContactService;
import dev.hagsoft.apapachoapi.modules.communication.business.dto.ContactOrderRequest;
import dev.hagsoft.apapachoapi.modules.communication.business.dto.ContactPhoto;
import dev.hagsoft.apapachoapi.modules.communication.business.dto.ContactResponse;
import dev.hagsoft.apapachoapi.modules.communication.business.dto.CreateContactRequest;
import dev.hagsoft.apapachoapi.modules.communication.business.dto.UpdateContactRequest;
import dev.hagsoft.apapachoapi.shared.security.CurrentAccountProvider;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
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
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/care-recipients/{recipientId}/contacts")
@RequiredArgsConstructor
public class ContactController {

    private final ContactService service;
    private final ContactPhotoService photoService;
    private final CurrentAccountProvider currentAccount;

    @GetMapping
    public ResponseEntity<List<ContactResponse>> findAll(@PathVariable UUID recipientId) {
        return ResponseEntity.ok(service.findAll(recipientId, currentAccount.currentAccountId()));
    }

    @PostMapping
    public ResponseEntity<ContactResponse> create(@PathVariable UUID recipientId,
                                                  @Valid @RequestBody CreateContactRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.create(recipientId, currentAccount.currentAccountId(), request));
    }

    @PutMapping("/{contactId}")
    public ResponseEntity<ContactResponse> update(@PathVariable UUID recipientId, @PathVariable UUID contactId,
                                                  @Valid @RequestBody UpdateContactRequest request) {
        return ResponseEntity.ok(
                service.update(recipientId, contactId, currentAccount.currentAccountId(), request));
    }

    @DeleteMapping("/{contactId}")
    public ResponseEntity<Void> delete(@PathVariable UUID recipientId, @PathVariable UUID contactId) {
        service.delete(recipientId, contactId, currentAccount.currentAccountId());
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/order")
    public ResponseEntity<List<ContactResponse>> reorder(@PathVariable UUID recipientId,
                                                         @Valid @RequestBody ContactOrderRequest request) {
        return ResponseEntity.ok(service.reorder(recipientId, currentAccount.currentAccountId(), request));
    }

    /** La foto llega como formulario con archivo (multipart/form-data), en el campo "file". */
    @PutMapping(path = "/{contactId}/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ContactResponse> replacePhoto(@PathVariable UUID recipientId,
                                                        @PathVariable UUID contactId,
                                                        @RequestParam("file") MultipartFile file) throws IOException {
        return ResponseEntity.ok(photoService.replace(
                recipientId, contactId, currentAccount.currentAccountId(), file.getBytes()));
    }

    @GetMapping("/{contactId}/photo")
    public ResponseEntity<byte[]> findPhoto(@PathVariable UUID recipientId, @PathVariable UUID contactId) {
        ContactPhoto photo = photoService.find(recipientId, contactId, currentAccount.currentAccountId());
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(photo.contentType()))
                .cacheControl(CacheControl.noStore())
                .header("X-Content-Type-Options", "nosniff")
                .body(photo.content());
    }

    @DeleteMapping("/{contactId}/photo")
    public ResponseEntity<Void> removePhoto(@PathVariable UUID recipientId, @PathVariable UUID contactId) {
        photoService.remove(recipientId, contactId, currentAccount.currentAccountId());
        return ResponseEntity.noContent().build();
    }
}
