import { useState } from 'react';
import { useAuth } from '../contexts/AuthContext.jsx';
import * as api from '../lib/api.js';
import { fmtMoeda } from '../utils.js';
import Modal from './Modal.jsx';
import { useToast } from './Toast.jsx';

const VALORES_RAPIDOS = [20, 50, 100, 200];
const PARCELAS = Array.from({ length: 12 }, (_, indice) => indice + 1);

function soDigitos(texto, max) {
  return String(texto).replace(/\D/g, '').slice(0, max);
}

function mascaraCartao(texto) {
  return soDigitos(texto, 19).replace(/(\d{4})(?=\d)/g, '$1 ');
}

function mascaraValidade(texto) {
  const digitos = soDigitos(texto, 4);
  return digitos.length > 2 ? `${digitos.slice(0, 2)}/${digitos.slice(2)}` : digitos;
}

function validadeOk(texto) {
  const partes = /^(\d{2})\/(\d{2})$/.exec(texto);
  if (!partes) return false;
  const mes = Number(partes[1]);
  return mes >= 1 && mes <= 12;
}

export default function DoacaoModal({ animal, ong, onFechar, onConcluir }) {
  const toast = useToast();
  const { usuario } = useAuth();
  const [valor, setValor] = useState('');
  const [modalidade, setModalidade] = useState('AVULSA');
  const [formaEscolhida, setFormaEscolhida] = useState('PIX');
  const [titular, setTitular] = useState('');
  const [numeroCartao, setNumeroCartao] = useState('');
  const [validade, setValidade] = useState('');
  const [parcelas, setParcelas] = useState(1);
  const [enviando, setEnviando] = useState(false);

  const necessidades = animal.necessidades || [];
  const padrinho = modalidade === 'PADRINHO';
  // Pix só vale para doação avulsa: no apadrinhamento o cartão é obrigatório.
  const forma = padrinho ? 'CARTAO' : formaEscolhida;

  async function copiarChave() {
    try {
      await navigator.clipboard.writeText(ong.chavePix);
      toast('Chave PIX copiada.');
    } catch {
      toast('Não foi possível copiar. Selecione a chave manualmente.', 'erro');
    }
  }

  async function enviar(evento) {
    evento.preventDefault();
    const numero = Number(valor);

    if (!(numero > 0)) {
      toast('Informe um valor de doação válido.', 'erro');
      return;
    }

    if (forma === 'CARTAO') {
      const digitos = soDigitos(numeroCartao, 19);
      if (!titular.trim()) {
        toast('Informe o nome do titular do cartão.', 'erro');
        return;
      }
      if (digitos.length < 13) {
        toast('Informe o número do cartão completo.', 'erro');
        return;
      }
      if (!validadeOk(validade)) {
        toast('Informe a validade no formato MM/AA.', 'erro');
        return;
      }
    }

    setEnviando(true);
    try {
      // A identidade do doador vem do token JWT no back-end.
      await api.criarDoacao({
        animalId: animal.id,
        valor: numero
      });
      toast(`Doação de ${fmtMoeda(numero)} registrada. Obrigado!`);
      if (modalidade === 'PADRINHO' && usuario?.id != null) {
        try {
          await api.iniciarApadrinhamento({ animalId: animal.id, padrinhoId: usuario.id, valor: numero });
        } catch {
          /* caso o perfil ainda não tenha permissão de apadrinhamento direto, mantém a doação registrada */
        }
      }
      if (onConcluir) await onConcluir();
      onFechar();
    } catch (erro) {
      toast(erro.message, 'erro');
      setEnviando(false);
    }
  }

  return (
    <Modal titulo={`Doar para ${animal.nome}`} onFechar={onFechar} largo>
      <div className="donation-detail">
        <div>
          <p className="muted">{animal.especie} · {animal.idade}</p>
          <p>{animal.descricao}</p>
          {necessidades.length > 0 && (
            <div className="needs">
              <h4>Necessidades</h4>
              <ul className="needs-list">
                {necessidades.map((item) => <li key={item}>{item}</li>)}
              </ul>
            </div>
          )}
          {forma === 'PIX' && (
            <div className="pix-box">
              <span className="muted">Chave PIX — {ong.nome}</span>
              <div className="pix-key">
                <code>{ong.chavePix}</code>
                <button type="button" className="btn btn-sm" onClick={copiarChave}>Copiar</button>
              </div>
              <span className="muted">
                {ong.tipoChavePix}{ong.telefone ? ` · ${ong.telefone}` : ''}
              </span>
            </div>
          )}
        </div>

        <form className="donation-form" onSubmit={enviar}>
          <label className="field">
            <span>Doador</span>
            <input
              value={usuario?.nome || ''}
              readOnly
              disabled
            />
          </label>

          <div className="chips">
            {VALORES_RAPIDOS.map((item) => (
              <button
                key={item}
                type="button"
                className={`chip ${Number(valor) === item ? 'active' : ''}`}
                onClick={() => setValor(item)}
              >
                {fmtMoeda(item)}
              </button>
            ))}
          </div>

          <label className="field">
            <span>Valor (R$)</span>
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
            <legend>Modalidade</legend>
            <label className="opcao">
              <input
                type="radio"
                name="modalidade"
                checked={modalidade === 'AVULSA'}
                onChange={() => setModalidade('AVULSA')}
              />
              Doação avulsa
            </label>
            <label className="opcao">
              <input
                type="radio"
                name="modalidade"
                checked={modalidade === 'PADRINHO'}
                onChange={() => setModalidade('PADRINHO')}
              />
              Ser padrinho ou madrinha (doação mensal do valor escolhido acima)
            </label>
          </fieldset>

          <fieldset className="opcoes">
            <legend>Forma de pagamento</legend>
            <label className="opcao">
              <input
                type="radio"
                name="forma"
                checked={forma === 'PIX'}
                disabled={padrinho}
                onChange={() => setFormaEscolhida('PIX')}
              />
              Pix (apenas para doações avulsas)
            </label>
            <label className="opcao">
              <input
                type="radio"
                name="forma"
                checked={forma === 'CARTAO'}
                onChange={() => setFormaEscolhida('CARTAO')}
              />
              Cartão de crédito (doações avulsas ou mensais)
            </label>
          </fieldset>

          {forma === 'CARTAO' && (
            <div className="cartao-campos">
              <label className="field">
                <span>Nome do titular (conforme impresso no cartão)</span>
                <input
                  value={titular}
                  onChange={(evento) => setTitular(evento.target.value)}
                  autoComplete="cc-name"
                />
              </label>
              <label className="field">
                <span>Nº do cartão</span>
                <input
                  value={numeroCartao}
                  onChange={(evento) => setNumeroCartao(mascaraCartao(evento.target.value))}
                  inputMode="numeric"
                  autoComplete="cc-number"
                  placeholder="0000 0000 0000 0000"
                />
              </label>
              <div className="linha-dupla">
                <label className="field">
                  <span>Validade (MM/AA)</span>
                  <input
                    value={validade}
                    onChange={(evento) => setValidade(mascaraValidade(evento.target.value))}
                    inputMode="numeric"
                    autoComplete="cc-exp"
                    placeholder="MM/AA"
                  />
                </label>
                {!padrinho && (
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
              </div>
              <p className="hint small">
                Demonstração: os dados do cartão não são enviados nem salvos. Use números fictícios.
              </p>
            </div>
          )}

          <button className="btn btn-primary btn-block" type="submit" disabled={enviando}>
            {enviando ? 'Registrando...' : 'Concluir'}
          </button>
          <p className="hint small">
            Sem confirmação real de pagamento — o registro é feito por confiança (MVP).
          </p>
        </form>
      </div>
    </Modal>
  );
}