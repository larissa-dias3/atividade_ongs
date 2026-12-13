package br.com.ongs.atividadeongs.controller;

import br.com.ongs.atividadeongs.dto.EnderecoDto;
import br.com.ongs.atividadeongs.dto.OngRequest;
import br.com.ongs.atividadeongs.dto.OngResponse;
import br.com.ongs.atividadeongs.exception.CredenciaisInvalidasException;
import br.com.ongs.atividadeongs.exception.RecursoNaoEncontradoException;
import br.com.ongs.atividadeongs.models.Ong;
import br.com.ongs.atividadeongs.models.PerfilUsuario;
import br.com.ongs.atividadeongs.models.StatusAnimal;
import br.com.ongs.atividadeongs.models.TipoChavePix;
import br.com.ongs.atividadeongs.models.Usuario;
import br.com.ongs.atividadeongs.repository.AnimalRepository;
import br.com.ongs.atividadeongs.repository.OngRepository;
import br.com.ongs.atividadeongs.repository.UsuarioRepository;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api")
public class OngController {

    private final OngRepository ongRepository;
    private final UsuarioRepository usuarioRepository;
    private final AnimalRepository animalRepository;

    public OngController(
            OngRepository ongRepository,
            UsuarioRepository usuarioRepository,
            AnimalRepository animalRepository
    ) {
        this.ongRepository = ongRepository;
        this.usuarioRepository = usuarioRepository;
        this.animalRepository = animalRepository;
    }

    @GetMapping("/ongs")
    public ResponseEntity<List<OngResponse>> listarTodas() {
        List<OngResponse> lista = ongRepository.findAllByOrderByNomeAsc()
                .stream()
                .map(this::toResponse)
                .toList();
        return ResponseEntity.ok(lista);
    }

    @GetMapping("/ongs/{id}")
    public ResponseEntity<OngResponse> obterPorId(@PathVariable Long id) {
        Ong ong = ongRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("ONG não encontrada."));
        return ResponseEntity.ok(toResponse(ong));
    }

    @GetMapping("/ong")
    public ResponseEntity<OngResponse> obter() {
        return ResponseEntity.ok(
                ongRepository.findFirstByOrderByIdAsc()
                        .map(this::toResponse)
                        .orElseGet(OngResponse::vazio)
        );
    }

    @GetMapping("/ong/minha")
    @PreAuthorize("hasAnyRole('ADM', 'PROTETOR')")
    public ResponseEntity<OngResponse> obterMinha(Authentication authentication) {
        Usuario usuario = buscarUsuario(authentication.getName());
        return ResponseEntity.ok(
                buscarOngDoUsuario(usuario)
                        .map(this::toResponse)
                        .orElseGet(OngResponse::vazio)
        );
    }

    @PutMapping("/ong")
    @PreAuthorize("hasAnyRole('ADM', 'PROTETOR')")
    public ResponseEntity<OngResponse> atualizar(
            @Valid @RequestBody OngRequest dados,
            Authentication authentication
    ) {
        Usuario usuario = buscarUsuario(authentication.getName());
        Ong ong = buscarOngDoUsuario(usuario).orElseGet(() -> {
            Ong criada = new Ong();
            criada.setResponsavel(usuario);
            return criada;
        });
        boolean nova = ong.getId() == null;

        if (dados.nome() != null) {
            ong.setNome(obrigatorio(dados.nome(), "nome"));
        }
        if (dados.chavePix() != null) {
            ong.setChavePix(obrigatorio(dados.chavePix(), "chavePix"));
        }
        if (dados.tipoChavePix() != null) {
            TipoChavePix tipo = TipoChavePix.fromValor(dados.tipoChavePix());
            if (tipo == null) {
                throw new IllegalArgumentException("O campo 'tipoChavePix' é obrigatório.");
            }
            ong.setTipoChavePix(tipo);
        }
        if (dados.descricao() != null) {
            ong.setDescricao(dados.descricao().trim());
        }
        if (dados.historia() != null) {
            String historiaLimpa = dados.historia().trim();
            ong.setHistoria(historiaLimpa.isEmpty() ? null : historiaLimpa);
        }
        if (dados.telefone() != null) {
            ong.setTelefone(dados.telefone().trim());
        }
        if (dados.enderecoDetalhes() != null) {
            EnderecoDto det = dados.enderecoDetalhes();
            ong.setCep(EnderecoDto.limpar(det.cep()));
            ong.setRua(EnderecoDto.limpar(det.rua()));
            ong.setNumero(EnderecoDto.limpar(det.numero()));
            ong.setComplemento(EnderecoDto.limpar(det.complemento()));
            ong.setCidade(EnderecoDto.limpar(det.cidade()));
            ong.setUf(EnderecoDto.limparUf(det.uf()));
            if (dados.endereco() == null) {
                ong.setEndereco(det.formatarTexto());
            }
        }
        if (dados.endereco() != null) {
            String enderecoTexto = dados.endereco().trim();
            ong.setEndereco(enderecoTexto.isEmpty() ? null : enderecoTexto);
        }

        if (nova) {
            exigirPreenchido(ong.getNome(), "nome");
            exigirPreenchido(ong.getChavePix(), "chavePix");
            if (ong.getTipoChavePix() == null) {
                throw new IllegalArgumentException("O campo 'tipoChavePix' é obrigatório.");
            }
        }

        Ong salva = ongRepository.save(ong);
        return ResponseEntity.ok(toResponse(salva));
    }

    private OngResponse toResponse(Ong ong) {
        long ativos = animalRepository.countByOngIdAndStatus(ong.getId(), StatusAnimal.ATIVO);
        long total = animalRepository.countByOngId(ong.getId());
        return OngResponse.from(ong, ativos, total);
    }

    private Optional<Ong> buscarOngDoUsuario(Usuario usuario) {
        Optional<Ong> propria = ongRepository.findByResponsavelId(usuario.getId());
        if (propria.isPresent()) {
            return propria;
        }
        if (usuario.getPerfil() == PerfilUsuario.ADM) {
            return ongRepository.findFirstByOrderByIdAsc();
        }
        return Optional.empty();
    }

    private Usuario buscarUsuario(String email) {
        return usuarioRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new CredenciaisInvalidasException("Usuário não encontrado."));
    }

    private String obrigatorio(String valor, String campo) {
        String texto = valor == null ? "" : valor.trim();
        if (texto.isEmpty()) {
            throw new IllegalArgumentException("O campo '" + campo + "' é obrigatório.");
        }
        return texto;
    }

    private void exigirPreenchido(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("O campo '" + campo + "' é obrigatório.");
        }
    }
}
