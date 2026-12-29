package dev.hagsoft.apapachoapi.modules.carecircle.data;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface CareRecipientRepository extends JpaRepository<CareRecipient, UUID> {

    /**
     * Lee al adulto mayor y bloquea su fila (SELECT ... FOR UPDATE) hasta terminar la transacción.
     * Así los cambios al mismo círculo pasan de uno en uno: sin esto, dos administradores podrían
     * salirse al mismo tiempo y dejar el círculo sin ninguno.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from CareRecipient r where r.id = :id")
    Optional<CareRecipient> findByIdForUpdate(UUID id);
}
