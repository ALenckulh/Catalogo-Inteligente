package com.catalogo.lgpd.repository;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.catalogo.lgpd.domain.StatusSolicitacaoLgpd;
import com.catalogo.lgpd.domain.TipoSolicitacaoLgpd;
import com.catalogo.lgpd.entity.SolicitacaoLgpd;

public interface SolicitacaoLgpdRepository extends JpaRepository<SolicitacaoLgpd, Long> {

    /** Solicitações do titular, da mais recente para a mais antiga (para a exportação). */
    List<SolicitacaoLgpd> findByUsuario_IdOrderBySolicitadoEmDescIdDesc(Long usuarioId);

    /** Lista do admin com filtros opcionais de status e tipo (nulo = todos). EntityGraph traz o usuário junto. */
    /** COALESCE, e não ":x IS NULL": o Postgres não descobre o tipo de um enum nulo sem uma coluna ao lado. */
    @EntityGraph(attributePaths = "usuario")
    @Query("""
            SELECT s FROM SolicitacaoLgpd s
            WHERE s.status = COALESCE(:status, s.status)
              AND s.tipo = COALESCE(:tipo, s.tipo)
            """)
    Page<SolicitacaoLgpd> search(
            @Param("status") StatusSolicitacaoLgpd status,
            @Param("tipo") TipoSolicitacaoLgpd tipo,
            Pageable pageable
    );
}
