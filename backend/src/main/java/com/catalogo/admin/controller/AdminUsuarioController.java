package com.catalogo.admin.controller;

import java.math.BigDecimal;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.catalogo.admin.domain.NivelInteresse;
import com.catalogo.admin.dto.AdminUsuarioDetalhe;
import com.catalogo.admin.dto.AdminUsuarioListItem;
import com.catalogo.admin.dto.CompraResponse;
import com.catalogo.admin.dto.RegistrarCompraRequest;
import com.catalogo.admin.service.AdminUsuarioService;
import com.catalogo.auth.domain.TipoUsuario;
import com.catalogo.auth.security.UsuarioPrincipal;
import com.catalogo.lgpd.dto.ExportacaoResponse;
import com.catalogo.lgpd.service.ContaService;
import com.catalogo.shared.ApiException;
import com.catalogo.shared.PageResponse;

import jakarta.validation.Valid;

/** Clientes (PF/PJ) no painel: lista com filtros, detalhe com notas, exportação LGPD e compras. */
@RestController
@RequestMapping("/api/admin/usuarios")
public class AdminUsuarioController {

    private final AdminUsuarioService usuarioService;
    private final ContaService contaService;

    public AdminUsuarioController(AdminUsuarioService usuarioService, ContaService contaService) {
        this.usuarioService = usuarioService;
        this.contaService = contaService;
    }

    /**
     * Lista paginada. Filtros opcionais: tipo, categoria favorita, nota mínima, nível, busca (q: nome ou razão
     * social; e-mail, documento e telefone só de quem consentiu contato) e ativo (true = não excluída,
     * false = excluída). sort = "campo,asc|desc".
     */
    @GetMapping
    public PageResponse<AdminUsuarioListItem> listar(
            @RequestParam(required = false) TipoUsuario tipo,
            @RequestParam(required = false) String categoria,
            @RequestParam(required = false) BigDecimal scoreMin,
            @RequestParam(required = false) NivelInteresse nivel,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Boolean ativo,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer limit,
            @RequestParam(required = false) String sort
    ) {
        return usuarioService.listar(tipo, categoria, scoreMin, nivel, q, ativo, page, limit, sort);
    }

    /** Ficha do cliente: dados, notas por produto e categoria, faixa de preço e compras. */
    @GetMapping("/{id}")
    public AdminUsuarioDetalhe detalhe(@PathVariable Long id) {
        return usuarioService.detalhe(id);
    }

    /** Cópia dos dados que o titular pediu por e-mail (LGPD art. 18); fica registrada como solicitação atendida. */
    @GetMapping("/{id}/exportar")
    public ExportacaoResponse exportar(@PathVariable Long id, Authentication authentication) {
        requireAdmin(authentication);
        return contaService.exportar(id);
    }

    /** Registra uma compra feita fora do sistema (venda pelo WhatsApp) e recalcula a nota. */
    @PostMapping("/{id}/compras")
    @ResponseStatus(HttpStatus.CREATED)
    public CompraResponse compra(
            @PathVariable Long id,
            @Valid @RequestBody RegistrarCompraRequest request,
            Authentication authentication
    ) {
        return usuarioService.registrarCompra(id, requireAdmin(authentication), request);
    }

    /** Corrige uma compra registrada (substitui todos os campos) e recalcula a nota. */
    @PutMapping("/{id}/compras/{compraId}")
    public CompraResponse atualizarCompra(
            @PathVariable Long id,
            @PathVariable Long compraId,
            @Valid @RequestBody RegistrarCompraRequest request,
            Authentication authentication
    ) {
        requireAdmin(authentication);
        return usuarioService.atualizarCompra(id, compraId, request);
    }

    /** Exclui (soft delete) uma compra registrada por engano e recalcula a nota. */
    @DeleteMapping("/{id}/compras/{compraId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluirCompra(
            @PathVariable Long id,
            @PathVariable Long compraId,
            Authentication authentication
    ) {
        requireAdmin(authentication);
        usuarioService.excluirCompra(id, compraId);
    }

    /**
     * Id do admin logado. O SecurityConfig já exige ROLE_ADMIN em /api/admin/**; aqui garante o tipo
     * e pega o id para gravar quem fez a alteração (atualizado_por, registrado_por).
     */
    private static Long requireAdmin(Authentication authentication) {
        if (authentication == null
                || !(authentication.getPrincipal() instanceof UsuarioPrincipal p)
                || p.getTipo() != TipoUsuario.ADMIN) {
            throw new ApiException("FORBIDDEN", "Admin obrigatório", HttpStatus.FORBIDDEN);
        }
        return p.getId();
    }
}
