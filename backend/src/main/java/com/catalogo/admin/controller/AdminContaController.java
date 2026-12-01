package com.catalogo.admin.controller;

import com.catalogo.admin.dto.AdminContaResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.catalogo.admin.dto.PatchAdminContaRequest;
import com.catalogo.admin.service.AdminContaService;
import com.catalogo.auth.domain.TipoUsuario;
import com.catalogo.auth.dto.UsuarioResponse;
import com.catalogo.auth.security.UsuarioPrincipal;
import com.catalogo.shared.ApiException;

/** "Minha conta" do admin: e-mail, telefone e senha. */
@RestController
@RequestMapping("/api/admin/conta")
public class AdminContaController {

    private final AdminContaService contaService;

    public AdminContaController(AdminContaService contaService) {
        this.contaService = contaService;
    }

    /** Dados do admin logado. */
    @GetMapping
    public UsuarioResponse get(Authentication authentication) {
        return contaService.get(requireAdmin(authentication));
    }

    /** Altera e-mail, telefone e/ou senha; trocar a senha devolve um token novo. */
    @PatchMapping
    public AdminContaResponse patch(Authentication authentication, @Valid @RequestBody PatchAdminContaRequest request) {
        return contaService.patch(requireAdmin(authentication), request);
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
