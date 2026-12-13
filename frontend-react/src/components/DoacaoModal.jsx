import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../contexts/AuthContext.jsx';
import * as api from '../lib/api.js';
import { fmtMoeda } from '../utils.js';
import Modal from './Modal.jsx';
import { useToast } from './Toast.jsx';

const VALORES_RAPIDOS = [20, 50, 100, 200];
const PARCELAS = Array.from({ length: 12 }, (_, indice) => indice + 1);

export default function DoacaoModal({ animal, ong, modalidade = 'AVULSA', onFechar, onConcluir }) {
  const toast = useToast();
  const navigate = useNavigate();
  const { usuario, atualizarUsuarioLocal } = useAuth();
  const padrinho = modalidade === 'PADRINHO';

  const [valor, setValor] = useState(
    padrinho && animal.mensalidadeSugerida ? String(animal.mensalidadeSugerida) : ''
  );
  const [formaEscolhida, setFormaEscolhida] = useState(padrinho ? 'CARTAO' : 'PIX');
  const [parcelas, setParcelas] = useState(1);
  const [documento, setDocumento] = useState(usuario?.documento || '');
  const [enviando, setEnviando] = useState(false);
  const [cobrancaCriada, setCobrancaCriada] = useState(null);
  const [sincronizando, setSincronizando] = useState(false);

  const necessidades = animal.necessidades || [];
  const forma = padrinho ? 'CARTAO' : formaEscolhida;

  const ongNome = animal.ongNome || ong?.nome || '';
  const ongChavePix = animal.ongChavePix || ong?.chavePix || '';
  const ongTipoChavePix = animal.ongTipoChavePix || ong?.tipoChavePix || '';
  const ongTelefone = animal.ongTelefone || ong?.telefone || '';

  async function copiarChave() {
    if (!ongChavePix) return;
    try {
      await navigator.clipboard.writeText(ongChavePix);
      toast('Chave PIX copiada.');
    } catch {
      toast('Não foi possível copiar. Selecione a chave manualmente.', 'erro');
    }
  }

  async function enviar(evento) {
    evento.preventDefault();
    const numero = Number(valor);

    if (!(numero > 0)) {
      toast('Informe um valor válido.', 'erro');
      return;
    }

    setEnviando(true);
    try {
      const docLimpo = documento.trim();
      if (docLimpo && docLimpo !== (usuario?.documento || '')) {
        const atualizado = await api.atualizarMe({ documento: docLimpo });
        atualizarUsuarioLocal(atualizado);
      }

      const criada = await api.criarDoacao({
        animalId: animal.id,
        valor: numero,
        modalidade,
        formaPagamento: forma,
        parcelas: !padrinho && forma === 'CARTAO' ? parcelas : null
      });

      if (criada.gatewayProvider === 'SIMULADO') {
        if (onConcluir) await onConcluir();
        onFechar();
        navigate(`/checkout-simulado/doacoes/${criada.id}`);
        return;
      }

      setCobrancaCriada(criada);
      toast(
        padrinho
          ? 'Assinatura criada! Finalize o pagamento na página segura do Asaas.'
          : 'Cobrança gerada! Finalize o pagamento na página segura do Asaas.'
      );
      if (onConcluir) await onConcluir();
    } catch (erro) {
      toast(erro.message || 'Não foi possível iniciar o pagamento.', 'erro');
      setEnviando(false);
    }
  }

  async function atualizarStatus() {
    if (!cobrancaCriada) return;
    setSincronizando(true);
    try {
      const atualizada = await api.sincronizarDoacao(cobrancaCriada.id);
      setCobrancaCriada(atualizada);
      if (atualizada.status === 'DOADO') {
        toast(
          padrinho
            ? `Apadrinhamento de ${animal.nome} confirmado! Obrigado.`
            : 'Pagamento confirmado! Obrigado pela contribuição.'
        );
        if (onConcluir) await onConcluir();
        onFechar();
      } else if (atualizada.status === 'CANCELADA') {
        toast('Esta cobrança foi cancelada.', 'erro');
        if (onConcluir) await onConcluir();
      } else {
        toast('Pagamento ainda pendente. Assim que for aprovado, o status atualiza automaticamente.');
      }
    } catch (erro) {
      toast(erro.message || 'Não foi possível consultar o status.', 'erro');
    } finally {
      setSincronizando(false);
    }
  }

  const titulo = padrinho ? `Apadrinhar ${animal.nome}` : `Doar para ${animal.nome}`;

  return (
    <Modal titulo={titulo} onFechar={onFechar} largo>
      <div className="donation-detail">
        <div>
          <p className="muted">{[animal.especie, animal.genero, animal.idade].filter(Boolean).join(' · ')}</p>
          <p>{animal.descricao}</p>
          {necessidades.length > 0 && (
            <div className="needs">
              <h4>Necessidades</h4>
              <ul className="needs-list">
                {necessidades.map((item) => <li key={item}>{item}</li>)}
              </ul>
            </div>
          )}
          {ongChavePix && (
            <div className="pix-box">
              <span className="muted">ONG responsável — {ongNome}</span>
              <div className="pix-key">
                <code>{ongChavePix}</code>
                <button type="button" className="btn btn-sm" onClick={copiarChave}>Copiar</button>
              </div>
              <span className="muted">
                {ongTipoChavePix}{ongTelefone ? ` · ${ongTelefone}` : ''}
              </span>
            </div>
          )}
        </div>

        {cobrancaCriada ? (
          <div className="donation-form">
            <h3>{padrinho ? 'Assinatura gerada' : `Cobrança #${cobrancaCriada.id} gerada`}</h3>
            <p className="muted">
              Valor: <strong>{fmtMoeda(cobrancaCriada.valor)}{padrinho ? '/mês' : ''}</strong> · Status:{' '}
              <strong>{cobrancaCriada.status}</strong>
            </p>
            {cobrancaCriada.invoiceUrl && (
              <a
                className="btn btn-primary btn-block"
                href={cobrancaCriada.invoiceUrl}
                target="_blank"
                rel="noopener noreferrer"
              >
                Abrir página de pagamento (Asaas)
              </a>
            )}
            <button
              className="btn btn-ghost btn-block"
              type="button"
              disabled={sincronizando}
              onClick={atualizarStatus}
            >
              {sincronizando ? 'Consultando...' : 'Já paguei • Atualizar status'}
            </button>
            <p className="hint small">
              A confirmação também acontece automaticamente via Webhook assim que o pagamento é liquidado.
            </p>
          </div>
        ) : (
          <form className="donation-form" onSubmit={enviar}>
            <label className="field">
              <span>Doador</span>
              <input value={usuario?.nome || ''} readOnly disabled />
            </label>

            {!usuario?.documento && (
              <label className="field">
                <span>CPF ou CNPJ</span>
                <input
                  required
                  maxLength={30}
                  value={documento}
                  onChange={(e) => setDocumento(e.target.value)}
                  placeholder="000.000.000-00"
                />
                <span className="field-help">Usado para emitir sua cobrança com segurança.</span>
              </label>
            )}

            <div className="chips">
              {VALORES_RAPIDOS.map((item) => (
                <button
                  key={item}
                  type="button"
                  className={`chip ${Number(valor) === item ? 'active' : ''}`}
                  onClick={() => setValor(String(item))}
                >
                  {fmtMoeda(item)}
                </button>
              ))}
            </div>

            <label className="field">
              <span>{padrinho ? 'Valor mensal (R$)' : 'Valor (R$)'}</span>
              <input
                type="number"
                min="1"
                step="0.01"
                required
                value={valor}
                onChange={(evento) => setValor(evento.target.value)}
                placeholder="Digite o valor"
              />
            </label>

            <fieldset className="opcoes">
              <legend>Forma de pagamento</legend>
              {padrinho ? (
                <label className="opcao">
                  <input type="radio" name="forma" checked readOnly />
                  Cartão de crédito (assinatura mensal recorrente — cancele quando quiser)
                </label>
              ) : (
                <>
                  <label className="opcao">
                    <input
                      type="radio"
                      name="forma"
                      checked={forma === 'PIX'}
                      onChange={() => setFormaEscolhida('PIX')}
                    />
                    Pix
                  </label>
                  <label className="opcao">
                    <input
                      type="radio"
                      name="forma"
                      checked={forma === 'CARTAO'}
                      onChange={() => setFormaEscolhida('CARTAO')}
                    />
                    Cartão de crédito
                  </label>
                </>
              )}
            </fieldset>

            {forma === 'CARTAO' && !padrinho && (
              <label className="field">
                <span>Nº de parcelas</span>
                <select
                  value={parcelas}
                  onChange={(evento) => setParcelas(Number(evento.target.value))}
                >
                  {PARCELAS.map((item) => (
                    <option key={item} value={item}>{item}x</option>
                  ))}
                </select>
              </label>
            )}

            <button className="btn btn-primary btn-block" type="submit" disabled={enviando}>
              {enviando
                ? 'Gerando pagamento...'
                : padrinho ? 'Ir para pagamento da assinatura' : 'Ir para pagamento'}
            </button>
            <p className="hint small">
              Pagamento seguro via Asaas: os dados do seu cartão não são digitados nem salvos neste site. A meta do
              animal é atualizada assim que o pagamento é confirmado.
            </p>
          </form>
        )}
      </div>
    </Modal>
  );
}
