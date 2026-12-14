import { useCallback, useEffect, useMemo, useState } from 'react';
import * as api from '../lib/api.js';
import AnimalCard from '../components/AnimalCard.jsx';
import ConfirmarModal from '../components/ConfirmarModal.jsx';
import EditarAnimalModal from '../components/EditarAnimalModal.jsx';
import FormAnimal from '../components/FormAnimal.jsx';
import Modal from '../components/Modal.jsx';
import TabelaDoacoes from '../components/TabelaDoacoes.jsx';
import CamposEndereco from '../components/CamposEndereco.jsx';
import { useToast } from '../components/Toast.jsx';
import { fmtData, fmtMoeda } from '../utils.js';
import { especiesAnunciadas, filtrarEOrdenar } from '../filtros.js';

const ROTULOS_ABA = {
  animais: 'Animais',
  novo: 'Novo animal',
  doacoes: 'Doações',
  perfil: 'Perfil da ONG'
};

const TIPOS_PIX = ['CPF/CNPJ', 'E-mail', 'Telefone', 'Chave aleatória'];

function dataLocal(valor) {
  const bruto = String(valor ?? '');
  return new Date(/^\d{4}-\d{2}-\d{2}$/.test(bruto) ? `${bruto}T12:00:00` : bruto);
}

function AbaAnimais({ animais, onVerDoacoes, onAtualizacoes, onEditar, onInativar, onReativar }) {
  const [busca, setBusca] = useState('');
  const [ordem, setOrdem] = useState('padrao');
  const [status, setStatus] = useState('todos');
  const [urgentes, setUrgentes] = useState(false);
  const [especie, setEspecie] = useState('');
  const [filtrosAbertos, setFiltrosAbertos] = useState(false);

  const especies = useMemo(() => especiesAnunciadas(animais), [animais]);

  const visiveis = useMemo(
    () => filtrarEOrdenar(animais, { busca, ordem, urgentes, especie, status }),
    [animais, busca, ordem, status, urgentes, especie]
  );

  function limpar() {
    setBusca('');
    setOrdem('padrao');
    setStatus('todos');
    setUrgentes(false);
    setEspecie('');
  }

  if (!animais.length) {
    return (
      <div className="empty-state">
        <p>Nenhum animal cadastrado ainda.</p>
      </div>
    );
  }

  const qtdFiltrosAtivos =
    Number(ordem !== 'padrao') +
    Number(status !== 'todos') +
    Number(Boolean(especie)) +
    Number(urgentes);

  return (
    <>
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
            <span>Situação</span>
            <select value={status} onChange={(evento) => setStatus(evento.target.value)}>
              <option value="todos">Todos</option>
              <option value="ATIVO">Ativos</option>
              <option value="INATIVO">Inativos</option>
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
          <button className="btn btn-ghost btn-sm" type="button" onClick={limpar}>
            Limpar filtros
          </button>
        </div>
      </div>

      {visiveis.length > 0 ? (
        <div className="grid">
          {visiveis.map((animal) => (
            <AnimalCard key={animal.id} animal={animal}>
              <button className="btn btn-sm btn-ghost" type="button" onClick={() => onVerDoacoes(animal)}>
                Ver doações
              </button>
              <button className="btn btn-sm btn-ghost" type="button" onClick={() => onAtualizacoes(animal)}>
                Atualizações
              </button>
              <button className="btn btn-sm btn-ghost" type="button" onClick={() => onEditar(animal)}>
                Editar
              </button>
              {animal.status === 'ATIVO' ? (
            <button className="btn btn-sm btn-danger" type="button" onClick={() => onInativar(animal)}>
            Inativar
            </button>
              ) : (
                <button className="btn btn-sm btn-primary" type="button" onClick={() => onReativar(animal)}>
                  Reativar
                </button>
              )}
            </AnimalCard>
          ))}
        </div>
      ) : (
        <div className="empty-state">
          <p>Nenhum animal encontrado com esses filtros.</p>
        </div>
      )}
    </>
  );
}

function AbaDoacoes({ doacoes, animais }) {
  const [periodo, setPeriodo] = useState('todo');
  const [de, setDe] = useState('');
  const [ate, setAte] = useState('');

  const mapaAnimais = useMemo(
    () => new Map(animais.map((animal) => [String(animal.id), animal.nome])),
    [animais]
  );
  const ativos = animais.filter((animal) => animal.status === 'ATIVO').length;

  const visiveis = useMemo(() => {
    let inicio = null;
    let fim = null;

    if (de || ate) {
      if (de) inicio = new Date(`${de}T00:00:00`);
      if (ate) fim = new Date(`${ate}T23:59:59`);
    } else if (periodo !== 'todo') {
      inicio = new Date(Date.now() - Number(periodo) * 86400000);
    }

    return doacoes.filter((doacao) => {
      const data = dataLocal(doacao.data);
      if (inicio && data < inicio) return false;
      if (fim && data > fim) return false;
      return true;
    });
  }, [doacoes, periodo, de, ate]);

  const total = visiveis
    .filter((doacao) => doacao.status === 'DOADO')
    .reduce((soma, doacao) => soma + Number(doacao.valor || 0), 0);

  function limpar() {
    setPeriodo('todo');
    setDe('');
    setAte('');
  }

  return (
    <>
      <div className="filtros">
        <label className="field">
          <span>Período</span>
          <select value={periodo} onChange={(evento) => setPeriodo(evento.target.value)}>
            <option value="todo">Todo o período</option>
            <option value="7">Últimos 7 dias</option>
            <option value="30">Últimos 30 dias</option>
            <option value="90">Últimos 90 dias</option>
          </select>
        </label>
        <label className="field">
          <span>De</span>
          <input type="date" value={de} onChange={(evento) => setDe(evento.target.value)} />
        </label>
        <label className="field">
          <span>Até</span>
          <input type="date" value={ate} onChange={(evento) => setAte(evento.target.value)} />
        </label>
        <button className="btn btn-ghost btn-sm" type="button" onClick={limpar}>
          Limpar filtros
        </button>
      </div>
      <p className="hint small">Se você preencher De ou Até, o período acima é ignorado.</p>

      <div className="stats">
        <div className="stat">
          <div className="stat-label">Total no período</div>
          <div className="stat-value">{fmtMoeda(total)}</div>
        </div>
        <div className="stat">
          <div className="stat-label">Doações</div>
          <div className="stat-value">{visiveis.length}</div>
        </div>
        <div className="stat">
          <div className="stat-label">Animais ativos</div>
          <div className="stat-value">{ativos}</div>
        </div>
      </div>

      {visiveis.length > 0 ? (
        <TabelaDoacoes doacoes={visiveis} mapaAnimais={mapaAnimais} />
      ) : (
        <div className="empty-state">
          <p>Nenhuma doação encontrada neste período.</p>
        </div>
      )}
    </>
  );
}



function enderecoInicialOng(ong) {
  const det = ong?.enderecoDetalhes;
  return {
    cep: det?.cep || '',
    rua: det?.rua || '',
    numero: det?.numero || '',
    complemento: det?.complemento || '',
    cidade: det?.cidade || '',
    uf: det?.uf || ''
  };
}

function PerfilOng({ ong, onSalvar }) {
  const [form, setForm] = useState({
    nome: ong.nome || '',
    telefone: ong.telefone || '',
    descricao: ong.descricao || '',
    historia: ong.historia || '',
    chavePix: ong.chavePix || '',
    tipoChavePix: ong.tipoChavePix || TIPOS_PIX[0]
  });
  const [enderecoDetalhes, setEnderecoDetalhes] = useState(() => enderecoInicialOng(ong));

  const mudar = (campo) => (evento) =>
    setForm((atual) => ({ ...atual, [campo]: evento.target.value }));

  function enviar(evento) {
    evento.preventDefault();
    onSalvar({
      ...form,
      enderecoDetalhes
    });
  }

  return (
    <form className="card form" onSubmit={enviar}>
      <div className="form-grid">
        <label className="field">
          <span>Nome (ONG, protetor ou pessoa)</span>
          <input required maxLength={120} value={form.nome} onChange={mudar('nome')} />
        </label>
        <label className="field">
          <span>Telefone</span>
          <input maxLength={30} value={form.telefone} onChange={mudar('telefone')} />
        </label>
        <label className="field full">
          <span>
            Resumo da atuação <small className="field-opt">(exibido nos cards)</small>
          </span>
          <textarea
            maxLength={4000}
            placeholder="Descreva em poucas linhas a missão e o trabalho da ONG ou protetor."
            value={form.descricao}
            onChange={mudar('descricao')}
          />
        </label>
        <label className="field full">
          <span>
            História de vida <small className="field-opt">(exibida no perfil para os doadores)</small>
          </span>
          <textarea
            rows={5}
            maxLength={8000}
            placeholder="Conte como o projeto começou, os desafios superados e as vidas já transformadas."
            value={form.historia}
            onChange={mudar('historia')}
          />
          <span className="field-help">
            Compartilhar sua história aproxima os doadores e fortalece a confiança nas campanhas.
          </span>
        </label>
        <label className="field">
          <span>Chave PIX</span>
          <input required maxLength={160} value={form.chavePix} onChange={mudar('chavePix')} />
        </label>
        <label className="field">
          <span>Tipo de chave PIX</span>
          <select value={form.tipoChavePix} onChange={mudar('tipoChavePix')}>
            {TIPOS_PIX.map((tipo) => <option key={tipo}>{tipo}</option>)}
          </select>
        </label>

        <CamposEndereco valor={enderecoDetalhes} onChange={setEnderecoDetalhes} />
      </div>
      <div className="form-actions">
        <button className="btn btn-primary" type="submit">Salvar dados da ONG</button>
      </div>
    </form>
  );
}

function AtualizacoesModal({ animal, onAdicionar, onRemover, onFechar }) {
  const [texto, setTexto] = useState('');
  const [enviando, setEnviando] = useState(false);
  const lista = Array.isArray(animal.atualizacoes) ? animal.atualizacoes : [];

  async function enviar(evento) {
    evento.preventDefault();
    if (!texto.trim()) return;
    setEnviando(true);
    try {
      await onAdicionar(animal.id, texto.trim());
      setTexto('');
    } finally {
      setEnviando(false);
    }
  }

  return (
    <Modal titulo={`Atualizações — ${animal.nome}`} onFechar={onFechar} largo>
      <form className="form-grid" onSubmit={enviar} style={{ marginBottom: '1.25rem' }}>
        <label className="field full">
          <span>Nova atualização do tratamento</span>
          <textarea
            required
            maxLength={2000}
            placeholder="Ex.: Fez exame de sangue hoje e respondeu bem ao tratamento."
            value={texto}
            onChange={(e) => setTexto(e.target.value)}
          />
        </label>
        <div className="form-actions full">
          <button className="btn btn-primary btn-sm" type="submit" disabled={enviando}>
            {enviando ? 'Publicando...' : 'Publicar atualização'}
          </button>
        </div>
      </form>

      {lista.length > 0 ? (
        <ul className="itens-lista">
          {lista.map((item) => (
            <li key={item.id} style={{ display: 'flex', justifyContent: 'space-between', gap: '0.75rem', alignItems: 'flex-start' }}>
              <div>
                <p className="muted small" style={{ margin: 0 }}>{fmtData(item.data)}</p>
                <p style={{ margin: '0.2rem 0 0' }}>{item.texto}</p>
              </div>
              <button
                className="btn btn-ghost btn-sm"
                type="button"
                onClick={() => onRemover(animal.id, item.id)}
              >
                Remover
              </button>
            </li>
          ))}
        </ul>
      ) : (
        <div className="empty-state">
          <p>Nenhuma atualização publicada ainda.</p>
        </div>
      )}
    </Modal>
  );
}

export default function Adm() {
  const toast = useToast();
  const [aba, setAba] = useState('animais');
  const [dados, setDados] = useState(null);
  const [erro, setErro] = useState('');
  const [verDoacoes, setVerDoacoes] = useState(null);
  const [verAtualizacoesId, setVerAtualizacoesId] = useState(null);
  const [editando, setEditando] = useState(null);
  const [confirmando, setConfirmando] = useState(null);

  const carregar = useCallback(async () => {
    const [ong, animais, doacoes] = await Promise.all([
      api.getMinhaOng(),
      api.listarMeusAnimais(),
      api.listarDoacoes()
    ]);
    setDados({ ong, animais, doacoes });
  }, []);

  useEffect(() => {
    carregar().catch((e) => setErro(e.message));
  }, [carregar]);

  if (erro) {
    return (
      <div className="empty-state">
        <h2>Não foi possível carregar</h2>
        <p className="muted">{erro}</p>
      </div>
    );
  }

  if (!dados) return <div className="loading">Carregando…</div>;

  const { ong, animais, doacoes } = dados;

  async function criar(novo) {
    const { fotoArquivo, removerFoto: _removerFoto, ...payload } = novo;
    try {
      const criado = await api.criarAnimal(payload);
      if (fotoArquivo) {
        await api.uploadFotoAnimal(criado.id, fotoArquivo);
      }
      toast('Animal cadastrado com sucesso.');
      await carregar();
      setAba('animais');
    } catch (e) {
      toast(e.message, 'erro');
    }
  }

  async function salvarEdicao(animal, novo) {
    const { fotoArquivo, removerFoto, ...payload } = novo;
    try {
      await api.atualizarAnimal(animal.id, payload);
      if (fotoArquivo) {
        await api.uploadFotoAnimal(animal.id, fotoArquivo);
      } else if (removerFoto) {
        await api.removerFotoAnimal(animal.id);
      }
      toast(`${payload.nome} foi atualizado.`);
      setEditando(null);
      await carregar();
    } catch (e) {
      toast(e.message, 'erro');
    }
  }

  async function publicarAtualizacao(animalId, texto) {
    try {
      await api.adicionarAtualizacao(animalId, texto);
      toast('Atualização publicada.');
      await carregar();
    } catch (e) {
      toast(e.message, 'erro');
    }
  }

  async function excluirAtualizacao(animalId, atualizacaoId) {
    try {
      await api.removerAtualizacao(animalId, atualizacaoId);
      toast('Atualização removida.');
      await carregar();
    } catch (e) {
      toast(e.message, 'erro');
    }
  }

  async function executarConfirmacao() {
    const { tipo, animal } = confirmando;
    setConfirmando(null);
    try {
      if (tipo === 'inativar') {
        await api.inativarAnimal(animal.id);
        toast(`${animal.nome} foi inativado.`);
      } else {
        await api.reativarAnimal(animal.id);
        toast(`${animal.nome} foi reativado.`);
      }
      await carregar();
    } catch (e) {
      toast(e.message, 'erro');
    }
  }

  async function salvarOng(form) {
    try {
      await api.atualizarOng(form);
      toast('Dados da ONG atualizados.');
      await carregar();
    } catch (e) {
      toast(e.message, 'erro');
    }
  }

  const doacoesDoAnimal = verDoacoes
    ? doacoes.filter((doacao) => String(doacao.animalId) === String(verDoacoes.id))
    : [];
  const animalAtualizacoes = verAtualizacoesId == null
    ? null
    : animais.find((item) => String(item.id) === String(verAtualizacoesId)) || null;

  return (
    <>
      <div className="page-head">
        <div>
          <h1>Painel da ONG</h1>
          <p className="muted">{ong.nome} · gestão de animais, necessidades e doações</p>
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

      <section>
        {aba === 'animais' && (
          <AbaAnimais
            animais={animais}
            onVerDoacoes={setVerDoacoes}
            onAtualizacoes={(animal) => setVerAtualizacoesId(animal.id)}
            onEditar={setEditando}
            onInativar={(animal) => setConfirmando({ tipo: 'inativar', animal })}
            onReativar={(animal) => setConfirmando({ tipo: 'reativar', animal })}
          />
        )}

        {aba === 'novo' && (
          <div className="card form">
            <FormAnimal textoBotao="Cadastrar animal" onSalvar={criar} />
          </div>
        )}

        {aba === 'doacoes' && <AbaDoacoes doacoes={doacoes} animais={animais} />}

        {aba === 'perfil' && <PerfilOng ong={ong} onSalvar={salvarOng} />}
      </section>

      {verDoacoes && (
        <Modal titulo={`Doações para ${verDoacoes.nome}`} onFechar={() => setVerDoacoes(null)} largo>
          {doacoesDoAnimal.length > 0 ? (
            <TabelaDoacoes doacoes={doacoesDoAnimal} />
          ) : (
            <div className="empty-state">
              <p>Nenhuma doação registrada para este animal.</p>
            </div>
          )}
        </Modal>
      )}

      {animalAtualizacoes && (
        <AtualizacoesModal
          animal={animalAtualizacoes}
          onAdicionar={publicarAtualizacao}
          onRemover={excluirAtualizacao}
          onFechar={() => setVerAtualizacoesId(null)}
        />
      )}

      {editando && (
        <EditarAnimalModal
          animal={editando}
          onSalvar={(novo) => salvarEdicao(editando, novo)}
          onFechar={() => setEditando(null)}
        />
      )}

      {confirmando && (
        <ConfirmarModal
          titulo={confirmando.tipo === 'inativar' ? 'Inativar animal' : 'Reativar animal'}
        mensagem={
        confirmando.tipo === 'inativar'
        ? (confirmando.animal.metaAtingida
        ? `Inativar ${confirmando.animal.nome}? Ele deixará de aparecer para novas doações, mas o histórico permanece.`
        : `${confirmando.animal.nome} ainda não atingiu a meta. Inativar mesmo assim? Ele deixará de aparecer para novas doações, mas o histórico permanece e você pode reativá-lo depois.`)
        : `Reativar ${confirmando.animal.nome}? Ele voltará a aparecer para novas doações.`
        }
          textoConfirmar={confirmando.tipo === 'inativar' ? 'Inativar' : 'Reativar'}
          perigo={confirmando.tipo === 'inativar'}
          onConfirmar={executarConfirmacao}
          onCancelar={() => setConfirmando(null)}
        />
      )}
    </>
  );
}