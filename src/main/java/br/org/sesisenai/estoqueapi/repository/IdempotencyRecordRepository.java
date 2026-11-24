package br.org.sesisenai.estoqueapi.repository;

import br.org.sesisenai.estoqueapi.entity.IdempotencyRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public interface IdempotencyRecordRepository extends JpaRepository<IdempotencyRecord, Long> {

    Optional<IdempotencyRecord> findByIdempotencyKeyAndUserId(String idempotencyKey, Long userId);

    @Modifying
    @Transactional
    @Query("delete from IdempotencyRecord r where r.createdAt < :limit")
    int deleteCreatedBefore(@Param("limit") LocalDateTime limit);
}
