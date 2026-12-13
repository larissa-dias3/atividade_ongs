package br.com.ongs.atividadeongs.service;

import br.com.ongs.atividadeongs.dto.AlterarSenhaRequest;
import br.com.ongs.atividadeongs.dto.AtualizarUsuarioRequest;
import br.com.ongs.atividadeongs.dto.AuthResponse;
import br.com.ongs.atividadeongs.dto.EnderecoDto;
import br.com.ongs.atividadeongs.dto.LoginRequest;
import br.com.ongs.atividadeongs.dto.RegistroRequest;
import br.com.ongs.atividadeongs.dto.UsuarioResponse;
import br.com.ongs.atividadeongs.exception.CredenciaisInvalidasException;
import br.com.ongs.atividadeongs.exception.MuitasTentativasException;
import br.com.ongs.atividadeongs.exception.RegraNegocioException;
import br.com.ongs.atividadeongs.models.Ong;
import br.com.ongs.atividadeongs.models.PerfilUsuario;
import br.com.ongs.atividadeongs.models.TipoChavePix;
import br.com.ongs.atividadeongs.models.Usuario;
import br.com.ongs.atividadeongs.repository.OngRepository;
import br.com.ongs.atividadeongs.repository.UsuarioRepository;
import br.com.ongs.atividadeongs.security.JwtService;
import br.com.ongs.atividadeongs.security.LoginAttemptService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Locale;

@Service
public class AuthService {

    private static final int SENHA_MAX_BYTES = 72;

    private final UsuarioRepository usuarioRepository;
    private final OngRepository ongRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final LoginAttemptService loginAttemptService;

    public AuthService(UsuarioRepository usuarioRepository,
                       OngRepository ongRepository,
                       PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager,
                       JwtService jwtService,
                       LoginAttemptService loginAttemptService) {
        this.usuarioRepository = usuarioRepository;
        this.ongRepository = ongRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.loginAttemptService = loginAttemptService;
    }

    @Transactional
    public AuthResponse registrar(RegistroRequest dados) {
        String nome = obrigatorio(dados.nome(), "nome");
        String email = normalizarEmail(dados.email());
        validarSenha(dados.senha());
        PerfilUsuario perfil = resolverPerfilRegistro(dados.perfil());

        TipoChavePix tipoChavePix = null;
        String chavePix = null;
        if (perfil == PerfilUsuario.PROTETOR) {
            tipoChavePix = TipoChavePix.fromValor(dados.tipoChavePix());
            if (tipoChavePix == null) {
                throw new IllegalArgumentException("O campo 'tipoChavePix' é obrigatório para ONG/Protetor.");
            }
            chavePix = obrigatorio(dados.chavePix(), "chavePix");
        }

        if (usuarioRepository.findByEmailIgnoreCase(email).isPresent()) {
            throw new RegraNegocioException("E-mail já cadastrado.");
        }

        Usuario usuario = new Usuario();
        usuario.setNome(nome);
        usuario.setEmail(email);
        usuario.setTelefone(textoOuNull(dados.telefone()));
        usuario.setDocumento(textoOuNull(dados.documento()));
        if (perfil == PerfilUsuario.PROTETOR) {
            aplicarEnderecoUsuario(usuario, dados.endereco());
        }
        usuario.setSenhaHash(passwordEncoder.encode(dados.senha()));
        usuario.setPerfil(perfil);
        usuario.setAtivo(Boolean.TRUE);
        usuario.setCriadoEm(Instant.now());

        Usuario salvo = usuarioRepository.save(usuario);
        Long ongId = null;

        if (perfil == PerfilUsuario.PROTETOR) {
            Ong ong = new Ong();
            ong.setResponsavel(salvo);
            ong.setNome(nome);
            ong.setTelefone(salvo.getTelefone());
            ong.setTipoChavePix(tipoChavePix);
            ong.setChavePix(chavePix);
            aplicarEnderecoOng(ong, dados.endereco());
            ongId = ongRepository.save(ong).getId();
        }

        return respostaAutenticacao(salvo, ongId);
    }

    @Transactional
    public AuthResponse login(LoginRequest dados, String ip) {
        String email = normalizarEmail(dados.email());
        String chaveTentativa = chaveTentativa(email, ip);

        if (loginAttemptService.estaBloqueado(chaveTentativa)) {
            throw new MuitasTentativasException();
        }

        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(email, dados.senha())
            );
        } catch (AuthenticationException e) {
            loginAttemptService.registrarFalha(chaveTentativa);
            throw new CredenciaisInvalidasException();
        }

        loginAttemptService.limpar(chaveTentativa);

        Usuario usuario = buscarPorEmail(email);
        usuario.setUltimoLoginEm(Instant.now());
        usuarioRepository.save(usuario);

        return respostaAutenticacao(usuario, buscarOngId(usuario));
    }

    /**
     * Revoga os tokens emitidos até agora incrementando a versão do usuário.
     */
    @Transactional
    public void logout(String email) {
        Usuario usuario = buscarPorEmail(normalizarEmail(email));
        usuario.incrementarTokenVersion();
        usuarioRepository.save(usuario);
    }

    @Transactional(readOnly = true)
    public UsuarioResponse me(String email) {
        Usuario usuario = buscarPorEmail(normalizarEmail(email));
        return UsuarioResponse.from(usuario, buscarOngId(usuario));
    }

    @Transactional
    public UsuarioResponse atualizar(String email, AtualizarUsuarioRequest dados) {
        Usuario usuario = buscarPorEmail(normalizarEmail(email));

        if (dados.nome() != null) {
            usuario.setNome(obrigatorio(dados.nome(), "nome"));
        }
        if (dados.telefone() != null) {
            usuario.setTelefone(textoOuNull(dados.telefone()));
        }
        if (dados.documento() != null) {
            usuario.setDocumento(textoOuNull(dados.documento()));
        }
        if (dados.endereco() != null
                && (usuario.getPerfil() == PerfilUsuario.PROTETOR || usuario.getPerfil() == PerfilUsuario.ADM)) {
            aplicarEnderecoUsuario(usuario, dados.endereco());
        }

        Usuario salvo = usuarioRepository.save(usuario);
        return UsuarioResponse.from(salvo, buscarOngId(salvo));
    }

    /**
     * Altera a senha, invalida todos os tokens antigos incrementando tokenVersion
     * e devolve um novo AuthResponse para manter a sessão atual autenticada.
     */
    @Transactional
    public AuthResponse alterarSenha(String email, AlterarSenhaRequest dados) {
        Usuario usuario = buscarPorEmail(normalizarEmail(email));

        if (usuario.getSenhaHash() == null
                || !passwordEncoder.matches(dados.senhaAtual(), usuario.getSenhaHash())) {
            throw new IllegalArgumentException("Senha atual inválida.");
        }

        validarSenha(dados.novaSenha());

        usuario.setSenhaHash(passwordEncoder.encode(dados.novaSenha()));
        usuario.incrementarTokenVersion();
        Usuario salvo = usuarioRepository.save(usuario);

        return respostaAutenticacao(salvo, buscarOngId(salvo));
    }

    private AuthResponse respostaAutenticacao(Usuario usuario, Long ongId) {
        return new AuthResponse(
                jwtService.gerarToken(usuario),
                "Bearer",
                jwtService.expiracaoSegundos(),
                UsuarioResponse.from(usuario, ongId)
        );
    }

    private Long buscarOngId(Usuario usuario) {
        return ongRepository.findByResponsavelId(usuario.getId())
                .map(Ong::getId)
                .orElseGet(() -> usuario.getPerfil() == PerfilUsuario.ADM
                        ? ongRepository.findFirstByOrderByIdAsc().map(Ong::getId).orElse(null)
                        : null);
    }

    private PerfilUsuario resolverPerfilRegistro(String perfilBruto) {
        String valor = textoOuNull(perfilBruto);
        if (valor == null || valor.equalsIgnoreCase("DOADOR") || valor.equalsIgnoreCase("USUARIO")) {
            return PerfilUsuario.USUARIO;
        }
        if (valor.equalsIgnoreCase("PROTETOR")) {
            return PerfilUsuario.PROTETOR;
        }
        throw new IllegalArgumentException("Perfil inválido para cadastro. Use 'DOADOR' ou 'PROTETOR'.");
    }

    private void aplicarEnderecoUsuario(Usuario usuario, EnderecoDto endereco) {
        if (endereco == null) {
            return;
        }
        usuario.setCep(EnderecoDto.limpar(endereco.cep()));
        usuario.setRua(EnderecoDto.limpar(endereco.rua()));
        usuario.setNumero(EnderecoDto.limpar(endereco.numero()));
        usuario.setComplemento(EnderecoDto.limpar(endereco.complemento()));
        usuario.setCidade(EnderecoDto.limpar(endereco.cidade()));
        usuario.setUf(EnderecoDto.limparUf(endereco.uf()));
    }

    private void aplicarEnderecoOng(Ong ong, EnderecoDto endereco) {
        if (endereco == null) {
            return;
        }
        ong.setCep(EnderecoDto.limpar(endereco.cep()));
        ong.setRua(EnderecoDto.limpar(endereco.rua()));
        ong.setNumero(EnderecoDto.limpar(endereco.numero()));
        ong.setComplemento(EnderecoDto.limpar(endereco.complemento()));
        ong.setCidade(EnderecoDto.limpar(endereco.cidade()));
        ong.setUf(EnderecoDto.limparUf(endereco.uf()));
        ong.setEndereco(endereco.formatarTexto());
    }

    private Usuario buscarPorEmail(String email) {
        return usuarioRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new CredenciaisInvalidasException("Usuário não encontrado."));
    }

    private String chaveTentativa(String email, String ip) {
        String origem = ip == null || ip.isBlank() ? "desconhecido" : ip;
        return origem + "|" + email;
    }

    private String normalizarEmail(String email) {
        return obrigatorio(email, "e-mail").toLowerCase(Locale.ROOT);
    }

    private String obrigatorio(String valor, String campo) {
        String texto = valor == null ? "" : valor.trim();
        if (texto.isEmpty()) {
            throw new IllegalArgumentException("O campo '" + campo + "' é obrigatório.");
        }
        return texto;
    }

    private String textoOuNull(String valor) {
        if (valor == null) {
            return null;
        }
        String texto = valor.trim();
        return texto.isEmpty() ? null : texto;
    }

    /**
     * BCrypt considera no máximo 72 bytes; limitar por bytes evita truncamento
     * silencioso em senhas com caracteres multibyte.
     */
    private void validarSenha(String senha) {
        if (senha == null) {
            throw new IllegalArgumentException("A senha é obrigatória.");
        }
        if (senha.getBytes(StandardCharsets.UTF_8).length > SENHA_MAX_BYTES) {
            throw new IllegalArgumentException("A senha deve ter no máximo 72 bytes.");
        }
    }
}
