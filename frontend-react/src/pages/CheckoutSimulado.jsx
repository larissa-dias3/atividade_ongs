import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { useToast } from '../components/Toast.jsx';
import { useAuth } from '../contexts/AuthContext.jsx';
import * as api from '../lib/api.js';
import { rotaDoPerfil } from '../lib/state.js';
import { fmtData, fmtMoeda } from '../utils.js';

export default function CheckoutSimulado() {
  const { id } = useParams();
  const navigate = useNavigate();
  const toast = useToast();
  const { perfil } = useAuth();
  const [doacao, setDoacao] = useState(null);
  const [animal, setAnimal] = useState(null);
  const [erro, setErro] = useState('');
  const [processando, setProcessando] = useState(false);

  useEffect(() => {
    let ativo = true;
    api.obterDoacao(id)
      .then(async (dadosDoacao) => {
        if (!ativo) return;
        setDoacao(dadosDoacao);
        try {
          const dadosAnimal = await api.obterAnimal(dadosDoacao.animalId);
          if (ativo) setAnimal(dadosAnimal);
        } catch {
          /* animal opcional na tela de resumo */
        }
      })
      .catch((e) => {
        if (ativo) setErro(e.message || 'Não foi possível carregar a cobrança.');
      });
    return () => {
      ativo = false;
    };
  }, [id]);

  const destinoVolta = rotaDoPerfil(perfil);

  async function aprovar() {
    setProcessando(true);
    try {
      await api.confirmarPagamentoSimulado(id);
      toast('Pagamento confirmado! Obrigado pela sua contribuição.');
      navigate(destinoVolta, { replace: true });
    } catch (e) {
      toast(e.message || 'Não foi possível confirmar o pagamento.', 'erro');
      setProcessando(false);
    }
  }

  async function cancelar() {
    setProcessando(true);
    try {
      await api.cancelarPagamentoSimulado(id);
      toast('Cobrança cancelada.');
      navigate(destinoVolta, { replace: true });
    } catch (e) {
      toast(e.message || 'Não foi possível cancelar a cobrança.', 'erro');
      setProcessando(false);
    }
  }

  if (erro) {
    return (
      <section className="cadastro">
        <h1>Checkout</h1>
        <p className="muted">{erro}</p>
        <Link className="btn btn-ghost" to={destinoVolta}>Voltar ao painel</Link>
      </section>
    );
  }

  if (!doacao) {
    return <div className="loading">Carregando cobrança…</div>;
  }

  const modalidadeLabel = doacao.modalidade === 'PADRINHO' ? 'Apadrinhamento mensal' : 'Doação avulsa';
  const formaLabel = doacao.formaPagamento === 'CARTAO'
    ? (doacao.parcelas && doacao.parcelas > 1
      ? `Cartão de crédito (${doacao.parcelas}x)`
      : 'Cartão de crédito')
    : 'Pix';

  return (
    <section className="cadastro" style={{ maxWidth: '620px', margin: '1rem auto' }}>
      <div className="page-head">
        <div>
          <h1>Checkout Simulado</h1>
          <p className="muted">Ambiente local de demonstração (em modo Asaas, esta tela é hospedada no gateway).</p>
        </div>
      </div>

      <div className="card" style={{ padding: '1.25rem', display: 'grid', gap: '0.6rem' }}>
        <p style={{ margin: 0 }}>
          <strong>Cobrança #{doacao.id}</strong> ·{' '}
          <span className={`badge ${doacao.status === 'DOADO' ? 'badge-ok' : 'badge-muted'}`}>
            {doacao.status === 'DOADO' ? 'Confirmado' : doacao.status === 'CANCELADA' ? 'Cancelada' : 'Pendente'}
          </span>
        </p>
        {animal && <p style={{ margin: 0 }}>Animal: <strong>{animal.nome}</strong></p>}
        <p style={{ margin: 0 }}>Modalidade: <strong>{modalidadeLabel}</strong></p>
        <p style={{ margin: 0 }}>Forma de pagamento: <strong>{formaLabel}</strong></p>
        <p style={{ margin: 0 }}>Valor: <strong>{fmtMoeda(doacao.valor)}</strong></p>
        <p className="muted small" style={{ margin: 0 }}>Criada em {fmtData(doacao.data)}</p>
      </div>

      {doacao.status === 'PENDENTE' ? (
        <div className="form-actions" style={{ marginTop: '1.25rem', display: 'flex', gap: '0.75rem', flexWrap: 'wrap' }}>
          <button className="btn btn-primary" type="button" disabled={processando} onClick={aprovar}>
            {processando ? 'Processando...' : 'Simular pagamento aprovado'}
          </button>
          <button className="btn btn-danger" type="button" disabled={processando} onClick={cancelar}>
            Cancelar cobrança
          </button>
          <Link className="btn btn-ghost" to={destinoVolta}>Voltar depois</Link>
        </div>
      ) : (
        <div className="form-actions" style={{ marginTop: '1.25rem' }}>
          <Link className="btn btn-primary" to={destinoVolta}>Voltar ao painel</Link>
        </div>
      )}

      <p className="hint small" style={{ marginTop: '1rem' }}>
        Nenhum dado de cartão é coletado ou armazenado pelo CentralPets. No modo Asaas Sandbox, o pagamento é
        processado na página segura do gateway e confirmado automaticamente via Webhook.
      </p>
    </section>
  );
}
