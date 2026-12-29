package dev.hagsoft.apapachoapi.modules.carecircle.data;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CareMembershipRepository extends JpaRepository<CareMembership, UUID> {

    /** @EntityGraph trae también al adulto mayor en la misma consulta. */
    @EntityGraph(attributePaths = "recipient")
    Optional<CareMembership> findByRecipientIdAndAccountId(UUID recipientId, UUID accountId);

    @EntityGraph(attributePaths = "recipient")
    List<CareMembership> findByAccountIdOrderByCreatedAt(UUID accountId);

    /** Primero los contactos de emergencia en su orden, luego los demás por antigüedad. */
    @Query("""
            select m from CareMembership m
            where m.recipient.id = :recipientId
            order by m.escalationOrder asc nulls last, m.createdAt asc
            """)
    List<CareMembership> findCircle(UUID recipientId);
}
