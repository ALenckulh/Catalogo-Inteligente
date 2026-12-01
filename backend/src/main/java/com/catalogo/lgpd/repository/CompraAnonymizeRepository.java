package com.catalogo.lgpd.repository;

import org.springframework.stereotype.Repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

/**
 * Soft-delete das compras na exclusão da conta. SQL nativo em lote: um UPDATE para todas,
 * sem carregar cada compra como entidade.
 */
@Repository
public class CompraAnonymizeRepository {

    @PersistenceContext
    private EntityManager em;

    /** Marca deleted_at nas compras ativas do usuário. A linha fica (histórico comercial). Devolve quantas mudou. */
    public int softDeleteByUsuarioId(Long usuarioId) {
        return em.createNativeQuery("""
                UPDATE compra SET deleted_at = now()
                WHERE usuario_id = :usuarioId AND deleted_at IS NULL
                """)
                .setParameter("usuarioId", usuarioId)
                .executeUpdate();
    }
}
