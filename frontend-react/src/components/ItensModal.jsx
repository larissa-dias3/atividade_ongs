import { useState } from 'react';
import * as api from '../lib/api.js';
import Modal from './Modal.jsx';
import { useToast } from './Toast.jsx';

export default function ItensModal({ animal, ong, onFechar, onConcluir }) {
  const toast = useToast();
  const [marcados, setMarcados] = useState([]);
  const [enviando, setEnviando] = useState(false);

  const itens = (Array.isArray(animal.itens) ? animal.itens : [])
    .filter((item) => item && item.id != null && item.nome && item.status !== 'DOADO');

  const ongNome = animal.ongNome || ong?.nome;
  const ongTelefone = animal.ongTelefone || ong?.telefone;
  const ongEndereco = animal.ongEndereco || ong?.endereco;

  function alternar(itemId) {
    setMarcados((atual) =>
      atual.includes(itemId) ? atual.filter((valor) => valor !== itemId) : [...atual, itemId]
    );
  }

  async function confirmar(evento) {
    evento.preventDefault();
    if (!marcados.length) {
      toast('Escolha pelo menos um item.', 'erro');
      return;
    }

    setEnviando(true);
    try {
      await api.doarItens(animal.id, marcados);
      const nomes = itens
        .filter((item) => marcados.includes(item.id))
        .map((item) => item.nome)
        .join(', ');
      toast(`Obrigado! Você marcou como doado: ${nomes}.`);
      if (typeof onConcluir === 'function') await onConcluir();
      onFechar();
    } catch (erro) {
      toast(erro.message || 'Não foi possível registrar os itens.', 'erro');
      setEnviando(false);
    }
  }

  return (
    <Modal titulo={`Itens para ${animal.nome}`} onFechar={onFechar}>
      {itens.length > 0 ? (
        <form onSubmit={confirmar}>
          <p className="muted">Escolha o que você quer levar para {animal.nome}.</p>
          <ul className="itens-lista">
            {itens.map((item) => (
              <li key={item.id}>
                <label className="item-opcao">
                  <input
                    type="checkbox"
                    checked={marcados.includes(item.id)}
                    onChange={() => alternar(item.id)}
                  />
                  <span>{item.nome}</span>
                </label>
              </li>
            ))}
          </ul>
          <div className="detalhe-bloco">
            <h4>Como entregar</h4>
            {ongNome && <p>{ongNome}</p>}
            {ongTelefone && <p>Tel: {ongTelefone}</p>}
            {ongEndereco && <p>{ongEndereco}</p>}
          </div>
          <div className="modal-actions">
            <button className="btn btn-ghost" type="button" onClick={onFechar} disabled={enviando}>
              Cancelar
            </button>
            <button className="btn btn-primary" type="submit" disabled={enviando}>
              {enviando ? 'Confirmando...' : 'Confirmar itens'}
            </button>
          </div>
        </form>
      ) : (
        <div className="empty-state">
          <p>Nenhum item disponível para doação no momento.</p>
        </div>
      )}
    </Modal>
  );
}
