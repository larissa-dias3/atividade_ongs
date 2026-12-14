import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import * as api from '../lib/api.js';
import { mesmoId } from '../lib/ids.js';
import { useAuth } from '../contexts/AuthContext.jsx';
import { useToast } from '../components/Toast.jsx';
import AbaApadrinhamentos from '../components/AbaApadrinhamentos.jsx';
import AnimalCard from '../components/AnimalCard.jsx';
import DetalhesAnimal from '../components/DetalhesAnimal.jsx';
import DoacaoModal from '../components/DoacaoModal.jsx';
import Modal from '../components/Modal.jsx';
import ItensModal from '../components/ItensModal.jsx';
import PerfilOngModal from '../components/PerfilOngModal.jsx';
import { fmtData, fmtMoeda } from '../utils.js';
import { especiesAnunciadas, filtrarEOrdenar, normalizar } from '../filtros.js';

const ROTULOS_ABA = {
  animais: 'Animais para ajudar',
  ongs: 'ONGs e protetores',
  doacoes: 'Minhas doações',
  apadrinhamentos: 'Meus apadrinhamentos'
};

const SUBTITULOS = {
  animais: 'Escolha um animal para apoiar com doação, apadrinhamento ou itens.',
  ongs: 'Conheça as ONGs cadastradas, suas histórias de vida e os animais sob seus cuidados.',
  doacoes: 'Acompanhe aqui suas doações avulsas.',
  apadrinhamentos: 'Acompanhe os animais que você apadrinha.'
};

function ehAvulsa(doacao) {
  if (doacao.modalidade) return doacao.modalidade === 'AVULSA';
  // Dados antigos: deduz pelo perfil da doação.
  return doacao.perfil !== 'PADRINHO';
}

function rotuloForma(doacao) {
  if (doacao.formaPagamento === 'CARTAO') {
    return doacao.parcelas && doacao.parcelas > 1
      ? `Cartão de crédito (${doacao.parcelas}x)`
      : 'Cartão de crédito';
  }
  return 'Pix';
}

function badgeStatus(status) {
  if (status === 'DOADO') return { texto: 'Doado', classe: 'badge-ok' };
  if (status === 'CANCELADA') return { texto: 'Cancelada', classe: 'badge-muted' };
  return { texto: 'Pendente', classe: 'badge-muted' };
}

function rotaInternaCheckout(invoiceUrl) {
  if (!invoiceUrl || !invoiceUrl.startsWith('#/')) return null;
  return invoiceUrl.slice(1);
}

export default function Usuario() {
  const { usuario } = useAuth();
  const toast = useToast();
  const [aba, setAba] = useState('animais');
  const [dados, setDados] = useState(null);
  const [erro, setErro] = useState('');
  const [busca, setBusca] = useState('');
  const [ordem, setOrdem] = useState('padrao');
  const [urgentes, setUrgentes] = useState(false);
  const [especie, setEspecie] = useState('');
  const [ongSelecionada, setOngSelecionada] = useState('');
  const [filtrosAbertos, setFiltrosAbertos] = useState(false);
  const [buscandoOng, setBuscandoOng] = useState(false);
  const [buscaOng, setBuscaOng] = useState('');
  const [perfilOngAberto, setPerfilOngAberto] = useState(null);
  const [detalhes, setDetalhes] = useState(null);
  const [doando, setDoando] = useState(null);
  const [escolhendoItens, setEscolhendoItens] = useState(null);

  const carregar = useCallback(async () => {
    const [ong, ongs, todos, doacoes] = await Promise.all([
      api.getOng(),
      api.listarOngs(),
      api.listarAnimais(),
      api.listarMinhasDoacoes()
    ]);
    setDados({ ong, ongs, todos, doacoes });
  }, []);

  useEffect(() => {
    carregar().catch((e) => setErro(e.message));
  }, [carregar]);

  const ativos = useMemo(
    () => (dados ? dados.todos.filter((animal) => animal.status === 'ATIVO') : []),
    [dados]
  );

  const especies = useMemo(() => especiesAnunciadas(ativos), [ativos]);

  const ongsLista = useMemo(() => (dados?.ongs || []), [dados]);

  const ongsFiltradas = useMemo(() => {
    const termo = normalizar(buscaOng);
    if (!termo) return ongsLista;
    return ongsLista.filter((item) => {
      const cidade = item.enderecoDetalhes?.cidade || '';
      const texto = `${item.nome || ''} ${cidade} ${item.endereco || ''}`;
      return normalizar(texto).includes(termo);
    });
  }, [ongsLista, buscaOng]);

  const ongsComAnuncios = useMemo(() => {
    if (ongsLista.length > 0) {
      return ongsLista.map((item) => ({
        id: item.id,
        nome: item.nome,
        total: Number(item.animaisAtivos ?? 0),
        ong: item
      }));
    }
    const contagem = new Map();
    ativos.forEach((animal) => {
      if (!animal.ongNome) return;
      contagem.set(animal.ongNome, (contagem.get(animal.ongNome) || 0) + 1);
    });
    return [...contagem.entries()]
      .map(([nome, total]) => ({ id: nome, nome, total, ong: null }))
      .sort((a, b) => a.nome.localeCompare(b.nome, 'pt-BR'));
  }, [ongsLista, ativos]);

  const visiveis = useMemo(
    () =>
      filtrarEOrdenar(ativos, { busca, ordem, urgentes, especie }).filter(
        (animal) => !ongSelecionada || animal.ongNome === ongSelecionada
      ),
    [ativos, busca, ordem, urgentes, especie, ongSelecionada]
  );

  if (erro) {
    return (
      <div className="empty-state">
        <h2>Não foi possível carregar</h2>
        <p className="muted">{erro}</p>
      </div>
    );
  }

  if (!dados) return <div className="loading">Carregando…</div>;

  const { ong, todos, doacoes } = dados;
  const mapaAnimais = new Map(todos.map((animal) => [String(animal.id), animal]));
  const minhas = doacoes.filter((doacao) => ehAvulsa(doacao));
  const confirmadas = minhas.filter((doacao) => doacao.status === 'DOADO');
  const totalDoado = confirmadas.reduce((soma, doacao) => soma + Number(doacao.valor || 0), 0);

  async function sincronizar(doacaoId) {
    try {
      const atualizada = await api.sincronizarDoacao(doacaoId);
      if (atualizada.status === 'DOADO') {
        toast('Pagamento confirmado!');
      } else if (atualizada.status === 'CANCELADA') {
        toast('Cobrança cancelada.', 'erro');
      } else {
        toast('Pagamento ainda pendente.');
      }
      await carregar();
    } catch (e) {
      toast(e.message || 'Não foi possível atualizar o status.', 'erro');
    }
  }

  function limparFiltros() {
    setBusca('');
    setOrdem('padrao');
    setUrgentes(false);
    setEspecie('');
    setOngSelecionada('');
  }

  function escolherOng(nome) {
    setOngSelecionada(nome);
    setBuscandoOng(false);
    setPerfilOngAberto(null);
    setAba('animais');
  }

  function abrirOngDoAnimal(animal) {
    const encontrada = ongsLista.find(
      (item) => (animal.ongId != null && mesmoId(item.id, animal.ongId))
        || (animal.ongNome && item.nome === animal.ongNome)
    );
    if (encontrada) {
      setDetalhes(null);
      setPerfilOngAberto(encontrada);
    }
  }

  const qtdFiltrosAtivos =
    Number(ordem !== 'padrao') +
    Number(Boolean(especie)) +
    Number(urgentes) +
    Number(Boolean(ongSelecionada));

  return (
    <>
      <div className="page-head">
        <div>
          <h1>{usuario?.nome ? `Olá, ${usuario.nome}` : 'Doador'}</h1>
          <p className="muted">{SUBTITULOS[aba]}</p>
        </div>
      </div>

      <nav className="tabs">
        {Object.entries(ROTULOS_ABA).map(([chave, rotulo]) => (
          <button
            key={chave}
            className={`tab ${aba === chave ? 'active' : ''}`}
            type="button"
            onClick={() => setAba(chave)}
          >
            {rotulo}
          </button>
        ))}
      </nav>

      {aba === 'animais' && (
        <section>
          <div className="filtros">
            <div className="filtros-topo">
              <label className="field">
                <span>Buscar por nome</span>
                <input
                  type="search"
                  placeholder="Nome do animal"
                  value={busca}
                  onChange={(evento) => setBusca(evento.target.value)}
                />
              </label>
              <button
                className={`btn btn-sm filtros-toggle-mobile ${filtrosAbertos || qtdFiltrosAtivos > 0 ? 'btn-soft' : 'btn-ghost'}`}
                type="button"
                aria-expanded={filtrosAbertos}
                onClick={() => setFiltrosAbertos((aberto) => !aberto)}
              >
                {filtrosAbertos ? 'Ocultar filtros' : 'Filtros'}
                {qtdFiltrosAtivos > 0 && ` (${qtdFiltrosAtivos})`}
              </button>
            </div>
            <div className={`filtros-extras ${filtrosAbertos ? 'abertos' : ''}`}>
              <label className="field">
                <span>Ordenar por</span>
                <select value={ordem} onChange={(evento) => setOrdem(evento.target.value)}>
                  <option value="padrao">Padrão</option>
                  <option value="nome">Nome (A–Z)</option>
                  <option value="menor">Menos arrecadado primeiro</option>
                  <option value="meta">Maior meta</option>
                  <option value="urgentes">Casos urgentes</option>
                  <option value="recentes">Anúncios mais recentes</option>
                  <option value="antigos">Anúncios mais antigos</option>
                </select>
              </label>
              <label className="field">
                <span>Espécie</span>
                <select value={especie} onChange={(evento) => setEspecie(evento.target.value)}>
                  <option value="">Todas</option>
                  {especies.map((e) => <option key={e} value={e}>{e}</option>)}
                </select>
              </label>
              <label className="filtro-check">
                <input
                  type="checkbox"
                  checked={urgentes}
                  onChange={(evento) => setUrgentes(evento.target.checked)}
                />
                Só casos urgentes
              </label>
              <button className="btn btn-ghost btn-sm" type="button" onClick={() => setBuscandoOng(true)}>
                Buscar por ONG/Tutor
              </button>
              <button className="btn btn-ghost btn-sm" type="button" onClick={limparFiltros}>
                Limpar filtros
              </button>
            </div>
          </div>

          {ongSelecionada && (
            <p className="muted">
              Mostrando animais de <strong>{ongSelecionada}</strong>{' '}
              <button className="btn btn-ghost btn-sm" type="button" onClick={() => setOngSelecionada('')}>
                Remover filtro
              </button>
            </p>
          )}

          <p className="muted">
            {visiveis.length
              ? `${visiveis.length} ${visiveis.length === 1 ? 'animal precisa' : 'animais precisam'} de ajuda.`
              : 'Nenhum animal encontrado.'}
          </p>

          {visiveis.length > 0 ? (
            <div className="grid">
              {visiveis.map((animal) => {
                const jaApadrinha = (animal.padrinhoIds || []).some((id) => mesmoId(id, usuario?.id));
                return (
                  <AnimalCard key={animal.id} animal={animal}>
                    <button className="btn btn-ghost btn-sm" type="button" onClick={() => setDetalhes(animal)}>
                      Ver detalhes
                    </button>
                    <button className="btn btn-ghost btn-sm" type="button" onClick={() => setEscolhendoItens(animal)}>
                      Ver itens
                    </button>
                    {jaApadrinha ? (
                      <button
                        className="btn btn-soft btn-sm"
                        type="button"
                        onClick={() => setAba('apadrinhamentos')}
                      >
                        Apadrinhado ✓
                      </button>
                    ) : (
                      <button
                        className="btn btn-soft btn-sm"
                        type="button"
                        onClick={() => setDoando({ animal, modalidade: 'PADRINHO' })}
                      >
                        Apadrinhar
                      </button>
                    )}
                    <button
                      className="btn btn-primary btn-sm"
                      type="button"
                      onClick={() => setDoando({ animal, modalidade: 'AVULSA' })}
                    >
                      Doar para {animal.nome}
                    </button>
                  </AnimalCard>
                );
              })}
            </div>
          ) : (
            <div className="empty-state">
              <p>Nenhum animal encontrado com esses filtros.</p>
            </div>
          )}
        </section>
      )}

      {aba === 'ongs' && (
        <section>
          <div className="filtros">
            <label className="field">
              <span>Buscar ONG ou cidade</span>
              <input
                type="search"
                placeholder="Nome da ONG, protetor ou cidade"
                value={buscaOng}
                onChange={(evento) => setBuscaOng(evento.target.value)}
              />
            </label>
            {buscaOng && (
              <button className="btn btn-ghost btn-sm" type="button" onClick={() => setBuscaOng('')}>
                Limpar busca
              </button>
            )}
          </div>

          <p className="muted">
            {ongsFiltradas.length
              ? `${ongsFiltradas.length} ${ongsFiltradas.length === 1 ? 'ONG cadastrada' : 'ONGs cadastradas'}.`
              : 'Nenhuma ONG encontrada.'}
          </p>

          {ongsFiltradas.length > 0 ? (
            <div className="grid">
              {ongsFiltradas.map((item) => {
                const localizacao = item.enderecoDetalhes?.cidade
                  ? [item.enderecoDetalhes.cidade, item.enderecoDetalhes.uf].filter(Boolean).join('/')
                  : '';
                const ativosOng = Number(item.animaisAtivos ?? 0);
                const totalOng = Number(item.totalAnimais ?? 0);
                const resumo = item.descricao || item.historia || 'Conheça o perfil desta instituição e os animais que ela cuida.';

                return (
                  <article className="card ong-card" key={item.id}>
                    <div className="ong-card-head">
                      <div>
                        <h3>{item.nome}</h3>
                        {localizacao && <p className="muted small">{localizacao}</p>}
                      </div>
                      <span className="badge badge-ok">
                        {ativosOng} {ativosOng === 1 ? 'animal ativo' : 'animais ativos'}
                      </span>
                    </div>

                    <p className="ong-card-desc">{resumo}</p>

                    <div className="ong-stats">
                      <span>{totalOng} {totalOng === 1 ? 'animal acolhido' : 'animais acolhidos'}</span>
                      {item.telefone && <span>· {item.telefone}</span>}
                    </div>

                    <div className="card-actions">
                      <button
                        className="btn btn-primary btn-sm"
                        type="button"
                        onClick={() => setPerfilOngAberto(item)}
                      >
                        Ver perfil e história
                      </button>
                      {ativosOng > 0 && (
                        <button
                          className="btn btn-ghost btn-sm"
                          type="button"
                          onClick={() => escolherOng(item.nome)}
                        >
                          Ver animais ({ativosOng})
                        </button>
                      )}
                    </div>
                  </article>
                );
              })}
            </div>
          ) : (
            <div className="empty-state">
              <p>Nenhuma ONG ou protetor encontrado.</p>
            </div>
          )}
        </section>
      )}

      {aba === 'doacoes' && (
        <section>
          <div className="stats">
            <div className="stat">
              <div className="stat-label">Total confirmado (R$)</div>
              <div className="stat-value">{fmtMoeda(totalDoado)}</div>
            </div>
            <div className="stat">
              <div className="stat-label">Doações confirmadas</div>
              <div className="stat-value">{confirmadas.length}</div>
            </div>
          </div>

          {minhas.length > 0 ? (
            <div className="card table-wrap">
              <table className="table table-responsive">
                <thead>
                  <tr>
                    <th>Data</th>
                    <th>Cód</th>
                    <th>Animal</th>
                    <th>Forma de pagamento</th>
                    <th>Valor (R$)</th>
                    <th>Status</th>
                    <th>Ações</th>
                  </tr>
                </thead>
                <tbody>
                  {minhas.map((doacao) => {
                    const animal = mapaAnimais.get(String(doacao.animalId));
                    const st = badgeStatus(doacao.status);
                    const pendente = doacao.status === 'PENDENTE';
                    const rotaInterna = rotaInternaCheckout(doacao.invoiceUrl);

                    return (
                      <tr key={doacao.id}>
                        <td data-label="Data">{fmtData(doacao.data)}</td>
                        <td data-label="Código">#{doacao.id}</td>
                        <td data-label="Animal">{animal?.nome || '—'}</td>
                        <td data-label="Forma">{rotuloForma(doacao)}</td>
                        <td data-label="Valor" className="valor">{fmtMoeda(doacao.valor)}</td>
                        <td data-label="Status"><span className={`badge ${st.classe}`}>{st.texto}</span></td>
                        <td data-label="Ações" className="td-acoes">
                          {pendente && rotaInterna && (
                            <Link className="btn btn-primary btn-sm" to={rotaInterna}>Pagar</Link>
                          )}
                          {pendente && !rotaInterna && doacao.invoiceUrl && (
                            <>
                              <a
                                className="btn btn-primary btn-sm"
                                href={doacao.invoiceUrl}
                                target="_blank"
                                rel="noopener noreferrer"
                              >
                                Pagar
                              </a>
                              <button
                                className="btn btn-ghost btn-sm"
                                type="button"
                                onClick={() => sincronizar(doacao.id)}
                              >
                                Atualizar
                              </button>
                            </>
                          )}
                          {!pendente && '—'}
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>
          ) : (
            <div className="empty-state">
              <p>Você ainda não fez nenhuma doação avulsa.</p>
            </div>
          )}

          <p className="hint small">
            Os apadrinhamentos (doações mensais) aparecem na aba Meus apadrinhamentos.
          </p>
        </section>
      )}

      {aba === 'apadrinhamentos' && <AbaApadrinhamentos />}

      {buscandoOng && (
        <Modal titulo="Buscar por ONG/Tutor" onFechar={() => setBuscandoOng(false)}>
          {ongsComAnuncios.length > 0 ? (
            <div style={{ display: 'grid', gap: '0.5rem' }}>
              <button className="btn btn-ghost" type="button" onClick={() => escolherOng('')}>
                Todas as ONGs e tutores
              </button>
              {ongsComAnuncios.map((item) => (
                <div key={item.id} className="ong-busca-linha">
                  <button
                    className="btn btn-ghost"
                    type="button"
                    style={{ flex: 1, justifyContent: 'space-between' }}
                    onClick={() => escolherOng(item.nome)}
                  >
                    <span>{item.nome}</span>
                    <span className="muted small">
                      {item.total} {item.total === 1 ? 'animal' : 'animais'}
                    </span>
                  </button>
                  {item.ong && (
                    <button
                      className="btn btn-sm"
                      type="button"
                      onClick={() => {
                        setBuscandoOng(false);
                        setPerfilOngAberto(item.ong);
                      }}
                    >
                      Perfil
                    </button>
                  )}
                </div>
              ))}
            </div>
          ) : (
            <div className="empty-state">
              <p>Nenhuma ONG ou tutor cadastrado ainda.</p>
            </div>
          )}
        </Modal>
      )}

      {perfilOngAberto && (
        <PerfilOngModal
          ong={perfilOngAberto}
          onFechar={() => setPerfilOngAberto(null)}
          onVerAnimais={escolherOng}
        />
      )}

      {detalhes && (
        <DetalhesAnimal
          animal={detalhes}
          ong={ong}
          onFechar={() => setDetalhes(null)}
          onVerOng={
            ongsLista.some(
              (item) => (detalhes.ongId != null && mesmoId(item.id, detalhes.ongId))
                || (detalhes.ongNome && item.nome === detalhes.ongNome)
            )
              ? () => abrirOngDoAnimal(detalhes)
              : undefined
          }
          onDoar={() => {
            setDoando({ animal: detalhes, modalidade: 'AVULSA' });
            setDetalhes(null);
          }}
        />
      )}
      {escolhendoItens && (
        <ItensModal
          animal={escolhendoItens}
          ong={ong}
          onFechar={() => setEscolhendoItens(null)}
          onConcluir={carregar}
        />
      )}
      {doando && (
        <DoacaoModal
          animal={doando.animal}
          ong={ong}
          modalidade={doando.modalidade}
          onFechar={() => setDoando(null)}
          onConcluir={carregar}
        />
      )}
    </>
  );
}