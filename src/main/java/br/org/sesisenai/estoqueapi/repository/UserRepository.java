package br.org.sesisenai.estoqueapi.repository;

import br.org.sesisenai.estoqueapi.entity.User;
import br.org.sesisenai.estoqueapi.enums.RoleUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    Optional<User> findByEmailIgnoreCase(String email);

    List<User> findByNameContainingIgnoreCase(String name);

    List<User> findByRoleIn(List<RoleUser> role);

    // Destinatários de notificação: só usuários ativos.
    List<User> findByRoleInAndDeactivatedAtIsNull(List<RoleUser> roles);

    boolean existsByEmail(String email);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailAndIdNot(String email, Long id);

    @Query("""
        SELECT u FROM User u
        WHERE LOWER(u.name) LIKE LOWER(CONCAT('%', :term, '%'))
           OR LOWER(u.email) LIKE LOWER(CONCAT('%', :term, '%'))
        """)
    Page<User> search(@Param("term") String term, Pageable pageable);
}
