package com.catalogo.admin.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.catalogo.admin.dto.PatchProdutoRequest;
import com.catalogo.admin.dto.ProdutoInput;
import com.catalogo.admin.service.AdminProdutoService;
import com.catalogo.catalog.dto.ImagemUploadResponse;
import com.catalogo.catalog.dto.ProdutoResponse;
import com.catalogo.catalog.service.ImagemArquivoService;
import com.catalogo.shared.PageResponse;

import jakarta.validation.Valid;

/** Cadastro de produtos do catálogo pelo admin (inclui os inativos, que o público não vê). */
@RestController
@RequestMapping("/api/admin/produtos")
public class AdminProdutoController {

    private final AdminProdutoService produtoService;
    private final ImagemArquivoService imagemArquivoService;

    public AdminProdutoController(AdminProdutoService produtoService, ImagemArquivoService imagemArquivoService) {
        this.produtoService = produtoService;
        this.imagemArquivoService = imagemArquivoService;
    }

    /** Lista paginada com busca (q), filtro de ativo e ordenação "campo,asc|desc". */
    @GetMapping
    public PageResponse<ProdutoResponse> listar(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Boolean ativo,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer limit,
            @RequestParam(required = false) String sort
    ) {
        return produtoService.listar(q, ativo, page, limit, sort);
    }

    /** Produto completo para o formulário de edição. */
    @GetMapping("/{id}")
    public ProdutoResponse get(@PathVariable Long id) {
        return produtoService.getById(id);
    }

    /** Cria o produto; 409 se o slug (endereço na URL) já existir. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProdutoResponse criar(@Valid @RequestBody ProdutoInput input) {
        return produtoService.criar(input);
    }

    /**
     * Envio de uma imagem (multipart, só JPEG/PNG/WebP). O arquivo é gravado no banco e a resposta traz a URL
     * que o formulário coloca no campo imagens do produto.
     */
    @PostMapping(path = "/imagens", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ImagemUploadResponse uploadImagem(@RequestPart("arquivo") MultipartFile arquivo) {
        return imagemArquivoService.salvar(arquivo);
    }

    /** Altera só os campos enviados; imagens enviadas substituem a lista inteira. */
    @PatchMapping("/{id}")
    public ProdutoResponse patch(@PathVariable Long id, @Valid @RequestBody PatchProdutoRequest input) {
        return produtoService.patch(id, input);
    }

    /** "Excluir" desativa: o produto sai do catálogo, mas eventos, compras e notas continuam válidos. */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletar(@PathVariable Long id) {
        produtoService.deletar(id);
    }
}
