import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import * as api from '../lib/api.js';
import { fmtMoeda, srcFoto } from '../utils.js';
import ConfirmarModal from './ConfirmarModal.jsx';
import IconePata from './IconePata.jsx';
import { useToast } from './Toast.jsx';
import './Apadrinhamentos.css';

function proximaCobranca(inicio) {
  const dia = inicio ? Math.min(new Date(`${inicio}T12:00:00`).getDate(), 28) : 10;
  const hoje = new Date();
  hoje.setHours(0, 0, 0, 0);
  let data = new Date(hoje.getFullYear(), hoje.getMonth(), dia);
  if (data <= hoje) data = new Date(hoje.getFullYear(), hoje.getMonth() + 1, dia);
  return data;
}

function situacao(item) {
  if (item.status === 'PENDENTE') return { rotulo: 'Pendente', classe: 'badge-muted' };
  if (item.status === 'CANCELADA') return { rotulo: 'Cancelada', classe: 'badge-muted' };
  if (item.animal && item.animal.status !== 'ATIVO') return { rotulo: 'Encerrada', classe: 'badge-muted' };
  return { rotulo: 'Ativa', classe: 'badge-ok' };
}

function rotaInternaCheckout(invoiceUrl) {
  if (!invoiceUrl || !invoiceUrl.startsWith('#/')) return null;
  return invoiceUrl.slice(1);
}

export default function AbaApadrinhamentos() {
  const toast = useToast();
  const [itens, setItens] = useState(null);
  const [erro, setErro] = useState('');
  const [cancelando, setCancelando] = useState(null);
  const [sincronizandoId, setSincronizandoId] = useState(null);

  const carregar = useCallback(async () => {
    const [assinaturas, animais] = await Promise.all([
      api.listarAssinaturas(),
      api.listarAnimais()
    ]);
    const mapa = new Map(animais.map((animal) => [String(animal.id), animal]));
    setItens(assinaturas.map((item) => ({ ...item, animal: mapa.get(String(item.animalId)) || null })));
  }, []);

  useEffect(() => {
    carregar().catch((e) => setErro(e.message));
  }, [carregar]);

  const ordenados = useMemo(() => {
    if (!itens) return [];
    const peso = (item) => {
      const rotulo = situacao(item).rotulo;
      if (rotulo === 'Ativa') return 0;
      if (rotulo === 'Pendente') return 1;
      return 2;
    };
    return [...itens].sort((a, b) => peso(a) - peso(b));
  }, [itens]);

  if (erro) {
    return (
      <div className="empty-state">
        <h2>Não foi possível carregar</h2>
        <p className="muted">{erro}</p>
      </div>
    );
  }

  if (!itens) return <div className="loading">Carregando…</div>;

  const ativos = itens.filter((item) => situacao(item).rotulo === 'Ativa');
  const totalMensal = ativos.reduce((soma, item) => soma + Number(item.valor || 0), 0);

  async function sincronizar(item) {
    setSincronizandoId(item.id);
    try {
      const atualizada = await api.sincronizarAssinatura(item.id);
      if (atualizada.status === 'ATIVA') {
        toast(`Apadrinhamento de ${item.animal?.nome || 'animal'} confirmado!`);
      } else if (atualizada.status === 'CANCELADA') {
        toast('Assinatura cancelada.', 'erro');
      } else {
        toast('Pagamento ainda pendente de confirmação.');
      }
      await carregar();
    } catch (e) {
      toast(e.message || 'Não foi possível atualizar o status.', 'erro');
    } finally {
      setSincronizandoId(null);
    }
  }

  async function confirmarCancelamento() {
    const alvo = cancelando;
    setCancelando(null);
    try {
      await api.cancelarApadrinhamento(alvo.id);
      toast(`Apadrinhamento de ${alvo.animal?.nome || 'animal'} cancelado.`);
      await carregar();
    } catch (e) {
      toast(e.message, 'erro');
    }
  }

  return (
    <section>
      <div className="stats">
        <div className="stat">
          <div className="stat-label">Apadrinhamentos ativos</div>
          <div className="stat-value">{ativos.length}</div>
        </div>
        <div className="stat">
          <div className="stat-label">Total mensal</div>
          <div className="stat-value">{fmtMoeda(totalMensal)}</div>
        </div>
      </div>

      {ordenados.length > 0 ? (
        <div className="card table-wrap">
          <table className="table table-responsive">
            <thead>
              <tr>
                <th>Animal</th>
                <th>Valor mensal</th>
                <th>Próxima cobrança</th>
                <th>Situação</th>
                <th>Ações</th>
              </tr>
            </thead>
            <tbody>
              {ordenados.map((item) => {
                const estado = situacao(item);
                const ativa = estado.rotulo === 'Ativa';
                const pendente = estado.rotulo === 'Pendente';
                const rotaInterna = rotaInternaCheckout(item.invoiceUrl);

                return (
                  <tr key={item.id}>
                    <td data-label="Animal" className="td-destaque">
                      <div className="assin-animal">
                        <span className="assin-foto">
                          {(item.animal?.fotoUrl || item.animal?.foto)
                            ? <img src={srcFoto(item.animal.fotoUrl || item.animal.foto)} alt="" />
                            : <IconePata />}
                        </span>
                        <span>{item.animal?.nome || 'Animal removido'}</span>
                      </div>
                    </td>
                    <td data-label="Valor mensal" className="valor">{fmtMoeda(item.valor)}</td>
                    <td data-label="Próxima cobrança">
                      {ativa ? proximaCobranca(item.inicio).toLocaleDateString('pt-BR') : '—'}
                    </td>
                    <td data-label="Situação">
                      <span className={`badge ${estado.classe}`}>{estado.rotulo}</span>
                    </td>
                    <td data-label="Ações" className="td-acoes">
                      {pendente && rotaInterna && (
                        <Link className="btn btn-sm btn-primary" to={rotaInterna}>
                          Finalizar pagamento
                        </Link>
                      )}
                      {pendente && !rotaInterna && item.invoiceUrl && (
                        <>
                          <a
                            className="btn btn-sm btn-primary"
                            href={item.invoiceUrl}
                            target="_blank"
                            rel="noopener noreferrer"
                          >
                            Pagar no Asaas
                          </a>
                          <button
                            className="btn btn-sm btn-ghost"
                            type="button"
                            disabled={sincronizandoId === item.id}
                            onClick={() => sincronizar(item)}
                          >
                            {sincronizandoId === item.id ? 'Atualizando...' : 'Atualizar'}
                          </button>
                        </>
                      )}
                      {(ativa || pendente) && (
                        <button
                          className="btn btn-sm btn-danger"
                          type="button"
                          onClick={() => setCancelando(item)}
                        >
                          Cancelar apadrinhamento
                        </button>
                      )}
                      {!ativa && !pendente && '—'}
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      ) : (
        <div className="empty-state">
          <p>Você ainda não apadrinha nenhum animal. Clique em “Apadrinhar” no card de um animal para começar.</p>
        </div>
      )}

      <p className="hint small">
        Você pode cancelar o apadrinhamento a qualquer momento; nenhuma nova cobrança mensal será gerada após o
        cancelamento.
      </p>

      {cancelando && (
        <ConfirmarModal
          titulo="Cancelar apadrinhamento"
          mensagem={`Cancelar o apadrinhamento de ${cancelando.animal?.nome || 'este animal'}? As próximas cobranças mensais de ${fmtMoeda(cancelando.valor)} deixarão de ser feitas.`}
          textoConfirmar="Cancelar apadrinhamento"
          perigo
          onConfirmar={confirmarCancelamento}
          onCancelar={() => setCancelando(null)}
        />
      )}
    </section>
  );
}
