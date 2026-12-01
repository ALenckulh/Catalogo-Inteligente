package com.catalogo.lgpd.service;

import com.catalogo.auth.security.JwtService;
import com.catalogo.catalog.entity.Compra;
import com.catalogo.catalog.repository.CompraRepository;
import com.catalogo.lgpd.dto.ExportCompraItem;
import com.catalogo.shared.DadosConta;
import com.catalogo.visitante.repository.SessaoRepository;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.catalogo.auth.domain.TipoConsentimento;
import com.catalogo.auth.domain.TipoUsuario;
import com.catalogo.auth.dto.MessageResponse;
import com.catalogo.auth.dto.UsuarioResponse;
import com.catalogo.auth.entity.ConsentimentoLgpd;
import com.catalogo.auth.entity.Usuario;
import com.catalogo.auth.repository.ConsentimentoLgpdRepository;
import com.catalogo.auth.repository.UsuarioRepository;
import com.catalogo.catalog.entity.Favorito;
import com.catalogo.catalog.repository.FavoritoRepository;
import com.catalogo.eventos.entity.Evento;
import com.catalogo.eventos.repository.EventoRepository;
import com.catalogo.lgpd.domain.StatusSolicitacaoLgpd;
import com.catalogo.lgpd.domain.TipoSolicitacaoLgpd;
import com.catalogo.lgpd.dto.ConsentimentoItemRequest;
import com.catalogo.lgpd.dto.ConsentimentoResponse;
import com.catalogo.lgpd.dto.ConsentimentosBatchRequest;
import com.catalogo.lgpd.dto.ContaResponse;
import com.catalogo.lgpd.dto.ExportEventoItem;
import com.catalogo.lgpd.dto.ExportacaoResponse;
import com.catalogo.lgpd.dto.PatchContaRequest;
import com.catalogo.lgpd.dto.SolicitacaoLgpdRequest;
import com.catalogo.lgpd.dto.SolicitacaoLgpdResponse;
import com.catalogo.lgpd.entity.SolicitacaoLgpd;
import com.catalogo.lgpd.repository.CompraAnonymizeRepository;
import com.catalogo.lgpd.repository.SolicitacaoLgpdRepository;
import com.catalogo.shared.ApiException;

/**
 * "Minha conta" do cliente (PF/PJ) e os direitos do titular na LGPD: ver e corrigir os dados,
 * escolher os consentimentos, exportar tudo (portabilidade), pedir algo ao admin e excluir a conta.
 * Também usado pelo admin: exportação de um cliente e atendimento de solicitações (anonimizar, revogar).
 */
@Service
public class ContaService {

    private final UsuarioRepository usuarioRepository;
    private final ConsentimentoLgpdRepository consentimentoRepository;
    private final SolicitacaoLgpdRepository solicitacaoRepository;
    private final FavoritoRepository favoritoRepository;
    private final EventoRepository eventoRepository;
    private final CompraAnonymizeRepository compraAnonymizeRepository;
    private final CompraRepository compraRepository;
    private final SessaoRepository sessaoRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public ContaService(
            UsuarioRepository usuarioRepository,
            ConsentimentoLgpdRepository consentimentoRepository,
            SolicitacaoLgpdRepository solicitacaoRepository,
            FavoritoRepository favoritoRepository,
            EventoRepository eventoRepository,
            CompraAnonymizeRepository compraAnonymizeRepository,
            CompraRepository compraRepository,
            SessaoRepository sessaoRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService
    ) {
        this.usuarioRepository = usuarioRepository;
        this.consentimentoRepository = consentimentoRepository;
        this.solicitacaoRepository = solicitacaoRepository;
        this.favoritoRepository = favoritoRepository;
        this.eventoRepository = eventoRepository;
        this.compraAnonymizeRepository = compraAnonymizeRepository;
        this.compraRepository = compraRepository;
        this.sessaoRepository = sessaoRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    /** Dados da conta e consentimentos vigentes, para a tela /conta. Sem token novo (só a troca de senha gera). */
    @Transactional(readOnly = true)
    public ContaResponse getConta(Long usuarioId) {
        Usuario usuario = requireUsuario(usuarioId);
        return new ContaResponse(UsuarioResponse.from(usuario), latestConsentimentos(usuarioId), null);
    }

    /** Campo nulo = não altera; telefone ou e-mail alternativo em branco = limpa. */
    @Transactional
    public ContaResponse patchConta(Long usuarioId, PatchContaRequest request) {
        Usuario usuario = requireUsuario(usuarioId);
        // PJ é identificada pela razão social; nome e idade são só de pessoa física.
        if (usuario.getTipo() == TipoUsuario.PJ && (request.nomeCompleto() != null || request.idade() != null)) {
            throw new ApiException(
                    "VALIDATION_ERROR", "Nome e idade não se aplicam a pessoa jurídica", HttpStatus.BAD_REQUEST);
        }

        // Cada campo enviado passa pelas mesmas regras do cadastro (DadosConta), que também normalizam
        // (telefone só com dígitos, e-mail em minúsculas). E-mail principal, CPF e CNPJ não são editáveis aqui.
        if (request.telefone() != null) {
            usuario.setTelefone(DadosConta.telefone(request.telefone()));
        }
        if (request.emailAlternativo() != null) {
            usuario.setEmailAlternativo(DadosConta.emailAlternativo(request.emailAlternativo()));
        }
        if (request.nomeCompleto() != null) {
            usuario.setNomeCompleto(DadosConta.nomeCompleto(request.nomeCompleto()));
        }
        if (request.idade() != null) {
            usuario.setIdade(DadosConta.idade(request.idade()));
        }

        // Trocar a senha exige a atual: quem pegou o computador aberto não consegue trocar e tomar a conta.
        boolean changingPassword = request.novaSenha() != null && !request.novaSenha().isBlank();
        if (changingPassword) {
            if (request.senhaAtual() == null || request.senhaAtual().isBlank()) {
                throw new ApiException("VALIDATION_ERROR", "senhaAtual obrigatória para trocar senha", HttpStatus.BAD_REQUEST);
            }
            // 400, não 401: o front trata 401 como sessão expirada e deslogaria o usuário.
            if (!passwordEncoder.matches(request.senhaAtual(), usuario.getSenhaHash())) {
                throw new ApiException("INVALID_PASSWORD", "Senha atual inválida", HttpStatus.BAD_REQUEST);
            }
            // trocarSenha grava o hash BCrypt e marca sessoesValidasDesde = agora: todo token emitido antes
            // (outros navegadores, um token vazado) passa a ser recusado pelo JwtAuthenticationFilter.
            usuario.trocarSenha(passwordEncoder.encode(DadosConta.senha(request.novaSenha())));
        }

        usuarioRepository.save(usuario);
        // Com troca de senha, devolve um token novo: sem ele, quem acabou de trocar também seria deslogado.
        return new ContaResponse(
                UsuarioResponse.from(usuario),
                latestConsentimentos(usuarioId),
                changingPassword ? jwtService.generate(usuario) : null);
    }

    /**
     * Consentimento é append-only: cada aceite ou revogação vira uma linha nova (tipo, aceito, versão, data),
     * nunca um UPDATE. O histórico serve de prova; o vigente é o mais recente de cada tipo.
     */
    @Transactional
    public List<ConsentimentoResponse> salvarConsentimentos(Long usuarioId, ConsentimentosBatchRequest request) {
        Usuario usuario = requireUsuario(usuarioId);
        List<ConsentimentoResponse> saved = new ArrayList<>();
        for (ConsentimentoItemRequest item : request.consentimentos()) {
            ConsentimentoLgpd c = new ConsentimentoLgpd();
            c.setUsuario(usuario);
            c.setTipo(item.tipo());
            // Só true explícito é aceite; nulo conta como recusa (na dúvida, o mais restritivo).
            c.setAceito(Boolean.TRUE.equals(item.aceito()));
            c.setVersaoTermos(item.versaoTermos());
            // Hora do servidor: a do navegador decidia qual linha era a vigente e podia anular uma revogação.
            c.setAceitoEm(OffsetDateTime.now());
            consentimentoRepository.save(c);
            saved.add(ConsentimentoResponse.from(c));
        }
        return saved;
    }

    /** Exportação em JSON (pelo cliente em /conta ou pelo admin para um cliente). */
    @Transactional
    public ExportacaoResponse exportar(Long usuarioId) {
        return buildExportAndMarkSolicitacao(usuarioId);
    }

    /**
     * Mesma exportação em CSV, para abrir numa planilha. Formato "longo" de 3 colunas (seção, campo, valor):
     * uma linha por dado, porque usuário, eventos e compras têm colunas diferentes e não cabem numa tabela só.
     * Quando o valor tem várias partes (ex.: consentimento), elas vão juntas separadas por "|".
     */
    @Transactional
    public String exportarCsv(Long usuarioId) {
        ExportacaoResponse data = buildExportAndMarkSolicitacao(usuarioId);
        StringBuilder sb = new StringBuilder();
        sb.append("secao,campo,valor\n");
        UsuarioResponse u = data.usuario();
        csvRow(sb, "usuario", "id", u.id());
        csvRow(sb, "usuario", "email", u.email());
        csvRow(sb, "usuario", "nomeCompleto", u.nomeCompleto());
        csvRow(sb, "usuario", "telefone", u.telefone());
        csvRow(sb, "usuario", "emailAlternativo", u.emailAlternativo());
        csvRow(sb, "usuario", "cpf", u.cpf());
        csvRow(sb, "usuario", "cnpj", u.cnpj());
        csvRow(sb, "usuario", "razaoSocial", u.razaoSocial());
        csvRow(sb, "usuario", "idade", u.idade());
        for (ConsentimentoResponse c : data.consentimentos()) {
            csvRow(sb, "consentimento", c.tipo().name(), c.aceito() + "|" + c.versaoTermos() + "|" + c.aceitoEm());
        }
        for (Long produtoId : data.favoritosProdutoIds()) {
            csvRow(sb, "favorito", "produtoId", produtoId);
        }
        for (ExportEventoItem e : data.eventos()) {
            csvRow(sb, "evento", e.tipo().name(), e.ocorridoEm() + "|produtoId=" + e.produtoId());
        }
        for (ExportCompraItem c : data.compras()) {
            csvRow(sb, "compra", c.produtoNome(),
                    c.data() + "|" + c.quantidade() + " x " + c.precoUnitario() + "|total=" + c.valorTotal());
        }
        for (SolicitacaoLgpdResponse s : data.solicitacoes()) {
            csvRow(sb, "solicitacao", s.tipo().name(),
                    s.status() + "|" + s.solicitadoEm() + "|atendida=" + s.atendidoEm() + "|" + s.observacoes());
        }
        return sb.toString();
    }

    /**
     * Portabilidade (LGPD): junta usuário, consentimentos vigentes, favoritos, eventos, compras e
     * solicitações, e registra uma solicitacao_lgpd EXPORTACAO já ATENDIDA (a exportação é síncrona).
     */
    private ExportacaoResponse buildExportAndMarkSolicitacao(Long usuarioId) {
        Usuario usuario = requireUsuario(usuarioId);
        // Só dados ativos: o que já foi apagado (deleted_at) não pertence mais ao titular.
        List<ConsentimentoResponse> consents = latestConsentimentos(usuarioId);
        List<Long> favoritoIds = favoritoRepository.findAtivosByUsuarioId(usuarioId).stream()
                .map(Favorito::getProdutoId)
                .toList();
        List<ExportEventoItem> eventos = eventoRepository.findAtivosByUsuarioId(usuarioId).stream()
                .map(this::toExportEvento)
                .toList();
        // Compras da mais recente para a mais antiga (no mesmo dia, a registrada por último primeiro).
        List<ExportCompraItem> compras = compraRepository.findByUsuarioIdAndDeletedAtIsNull(usuarioId).stream()
                .sorted(Comparator.comparing(Compra::getDataCompra).thenComparing(Compra::getId).reversed())
                .map(ExportCompraItem::from)
                .toList();
        List<SolicitacaoLgpdResponse> solicitacoes = solicitacaoRepository
                .findByUsuario_IdOrderBySolicitadoEmDescIdDesc(usuarioId).stream()
                .map(SolicitacaoLgpdResponse::from)
                .toList();

        // Registro do atendimento: a LGPD pede que o controlador consiga provar que atendeu o titular.
        SolicitacaoLgpd solicitacao = newSolicitacao(usuario, TipoSolicitacaoLgpd.EXPORTACAO, "Exportação síncrona");
        solicitacao.setStatus(StatusSolicitacaoLgpd.ATENDIDA);
        solicitacao.setAtendidoEm(OffsetDateTime.now());
        solicitacaoRepository.save(solicitacao);

        return new ExportacaoResponse(
                UsuarioResponse.from(usuario), consents, favoritoIds, eventos, compras, solicitacoes);
    }

    /**
     * Pedido do cliente que depende do admin (ex.: correção, revogação, exclusão por pedido). Nasce PENDENTE;
     * o admin atende em AdminSolicitacaoLgpdService, que chama anonymizeUsuario ou revogarConsentimentos.
     */
    @Transactional
    public SolicitacaoLgpdResponse criarSolicitacao(Long usuarioId, SolicitacaoLgpdRequest request) {
        Usuario usuario = requireUsuario(usuarioId);
        SolicitacaoLgpd s = newSolicitacao(usuario, request.tipo(), request.detalhes());
        solicitacaoRepository.save(s);
        return SolicitacaoLgpdResponse.from(s);
    }

    /** O próprio cliente exclui a conta em /conta: anonimiza na hora e registra a solicitação já ATENDIDA. */
    @Transactional
    public MessageResponse excluirConta(Long usuarioId) {
        Usuario usuario = requireUsuario(usuarioId);
        anonymizeUsuario(usuario);

        // A solicitação fica ligada à linha anonimizada: prova que a exclusão foi feita, sem guardar quem era.
        SolicitacaoLgpd solicitacao = newSolicitacao(usuario, TipoSolicitacaoLgpd.EXCLUSAO, "Exclusão via DELETE /api/conta");
        solicitacao.setStatus(StatusSolicitacaoLgpd.ATENDIDA);
        solicitacao.setAtendidoEm(OffsetDateTime.now());
        solicitacaoRepository.save(solicitacao);

        return new MessageResponse("Conta anonimizada");
    }

    /**
     * Soft-delete + PII wipe (08 §5.2). Idempotent if already deleted.
     * Exclusão = anonimização, não DELETE físico: compra é histórico comercial (FK RESTRICT, guarda fiscal)
     * e as métricas agregadas continuam íntegras. E-mail vira anon_{id}@removido.local (mantém o UNIQUE e
     * libera o original); senha "!" nunca bate com BCrypt; deleted_at faz o filtro JWT recusar o token.
     */
    @Transactional
    public void anonymizeUsuario(Usuario usuario) {
        if (usuario.getDeletedAt() != null) {
            return;
        }
        if (usuario.getTipo() == TipoUsuario.ADMIN) {
            throw new ApiException("FORBIDDEN", "A conta do admin não pode ser excluída", HttpStatus.FORBIDDEN);
        }
        Long usuarioId = usuario.getId();
        // Antes de apagar os eventos: espera o worker que está gravando um, e os próximos encontram a conta excluída.
        // (SELECT ... FOR UPDATE na linha do usuário, até o fim desta transação.)
        usuarioRepository.travarParaExcluir(usuarioId);
        // Soft-delete: marca deleted_at. Some das telas, do score e da exportação, mas a linha continua.
        favoritoRepository.softDeleteByUsuarioId(usuarioId);
        eventoRepository.softDeleteByUsuarioId(usuarioId);
        // Compra também só ganha deleted_at: o registro comercial fica, ligado a uma conta sem dados pessoais.
        compraAnonymizeRepository.softDeleteByUsuarioId(usuarioId);
        // Navegador e sistema (user agent) ajudam a identificar a pessoa: apagados das sessões dela.
        sessaoRepository.limparUserAgentByUsuarioId(usuarioId);

        // Apaga os dados pessoais da própria conta. Ficam id, tipo (PF/PJ) e datas, que não identificam ninguém.
        usuario.setDeletedAt(OffsetDateTime.now());
        usuario.setNomeCompleto(null);
        usuario.setCpf(null);
        usuario.setCnpj(null);
        usuario.setRazaoSocial(null);
        usuario.setEmail("anon_" + usuarioId + "@removido.local");
        usuario.setSenhaHash("!");
        usuario.setTelefone(null);
        usuario.setEmailAlternativo(null);
        usuario.setIdade(null);
        usuarioRepository.save(usuario);
    }

    /** Solicitação de revogação atendida: recusa a coleta e o contato, com uma linha nova para cada um que ainda valia. */
    @Transactional
    public void revogarConsentimentos(Usuario usuario) {
        List<ConsentimentoResponse> vigentes = latestConsentimentos(usuario.getId());
        // Só os opcionais. Termos e política não entram: sem eles não há conta (para isso, a exclusão).
        for (TipoConsentimento tipo : List.of(
                TipoConsentimento.COOKIES_COMPORTAMENTAIS, TipoConsentimento.CONTATO_PROATIVO)) {
            // Já recusado: não grava outra linha igual (o histórico guarda só mudanças).
            if (vigentes.stream().anyMatch(c -> c.tipo() == tipo && !c.aceito())) {
                continue;
            }
            ConsentimentoLgpd c = new ConsentimentoLgpd();
            c.setUsuario(usuario);
            c.setTipo(tipo);
            c.setAceito(false);
            c.setVersaoTermos(ConsentimentoLgpd.VERSAO_TERMOS);
            c.setAceitoEm(OffsetDateTime.now());
            consentimentoRepository.save(c);
        }
    }

    /** Consentimento vigente = linha mais recente de cada tipo (lista vem ordenada por data desc). */
    private List<ConsentimentoResponse> latestConsentimentos(Long usuarioId) {
        Map<TipoConsentimento, ConsentimentoLgpd> latest = new EnumMap<>(TipoConsentimento.class);
        for (ConsentimentoLgpd c : consentimentoRepository.findByUsuario_IdOrderByAceitoEmDescIdDesc(usuarioId)) {
            // putIfAbsent: a primeira linha de cada tipo é a mais recente; as seguintes são histórico.
            latest.putIfAbsent(c.getTipo(), c);
        }
        return latest.values().stream().map(ConsentimentoResponse::from).toList();
    }

    /** Conta excluída responde 404 como uma que não existe: não revela que o id já foi de alguém. */
    private Usuario requireUsuario(Long usuarioId) {
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new ApiException("NOT_FOUND", "Usuário não encontrado", HttpStatus.NOT_FOUND));
        if (usuario.getDeletedAt() != null) {
            throw new ApiException("NOT_FOUND", "Usuário não encontrado", HttpStatus.NOT_FOUND);
        }
        return usuario;
    }

    /** Solicitação nova, PENDENTE; quem atende na hora (exportação, exclusão) muda para ATENDIDA. */
    private SolicitacaoLgpd newSolicitacao(Usuario usuario, TipoSolicitacaoLgpd tipo, String observacoes) {
        SolicitacaoLgpd s = new SolicitacaoLgpd();
        s.setUsuario(usuario);
        s.setTipo(tipo);
        s.setStatus(StatusSolicitacaoLgpd.PENDENTE);
        s.setSolicitadoEm(OffsetDateTime.now());
        s.setObservacoes(observacoes);
        return s;
    }

    /** Evento para a exportação: só tipo, data e produto (sem metadados internos nem sessão). */
    private ExportEventoItem toExportEvento(Evento e) {
        Long produtoId = e.getProduto() != null ? e.getProduto().getId() : null;
        return new ExportEventoItem(e.getTipo(), e.getOcorridoEm(), produtoId);
    }

    /** Uma linha do CSV; nulo vira célula vazia. A seção é fixa no código, então não precisa de escape. */
    private static void csvRow(StringBuilder sb, String secao, String campo, Object valor) {
        sb.append(secao).append(',')
                .append(escapeCsv(campo)).append(',')
                .append(escapeCsv(valor == null ? "" : String.valueOf(valor)))
                .append('\n');
    }

    /** O apóstrofo impede a planilha de executar como fórmula um texto que comece com =, +, - ou @. */
    private static String escapeCsv(String value) {
        if (!value.isEmpty() && "=+-@\t\r".indexOf(value.charAt(0)) >= 0) {
            value = "'" + value;
        }
        // Vírgula, aspas ou quebra de linha quebrariam a coluna: o valor vai entre aspas, e aspas internas viram "".
        if (value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")) {
            return '"' + value.replace("\"", "\"\"") + '"';
        }
        return value;
    }
}
