import { useState } from 'react';
import Modal from './Modal.jsx';
import { useToast } from './Toast.jsx';

export default function ItensModal({ animal, ong, onFechar }) {
  const toast = useToast();
  const [marcados, setMarcados] = useState([]);

  const itens = (Array.isArray(animal.itens) && animal.itens.length ? animal.itens : (animal.necessidades || []))
    .map((item) => (typeof item === 'string' ? { nome: item } : item))
    .filter((item) => item && item.nome && item.status !== 'DOADO');

  function alternar(indice) {
    setMarcados((atual) =>
      atual.includes(indice) ? atual.filter((valor) => valor !== indice) : [...atual, indice]
    );
  }

  function confirmar(evento) {
    evento.preventDefault();
    if (!marcados.length) {
      toast('Escolha pelo menos um item.', 'erro');
      return;
    }
    const nomes = marcados.map((indice) => itens[indice].nome).join(', ');
    // TODO (back-end): enviar os itens escolhidos para a API.
    onFechar();
    toast(`Obrigado! Você escolheu: ${nomes}.`);
  }

  return (
    <Modal titulo={`Itens para ${animal.nome}`} onFechar={onFechar}>
      {itens.length > 0 ? (
        <form onSubmit={confirmar}>
          <p className="muted">Escolha o que você quer levar para {animal.nome}.</p>
          <ul className="itens-lista">
            {itens.map((item, indice) => (
              <li key={`${item.nome}-${indice}`}>
                <label className="item-opcao">
                  <input
                    type="checkbox"
                    checked={marcados.includes(indice)}
                    onChange={() => alternar(indice)}
                  />
                  <span>{item.nome}</span>
                </label>
              </li>
            ))}
          </ul>
          <div className="detalhe-bloco">
            <h4>Como entregar</h4>
            <p>{ong.nome}</p>
            {ong.telefone && <p>Tel: {ong.telefone}</p>}
            {ong.endereco && <p>{ong.endereco}</p>}
          </div>
          <div className="modal-actions">
            <button className="btn btn-ghost" type="button" onClick={onFechar}>Cancelar</button>
            <button className="btn btn-primary" type="submit">Confirmar itens</button>
          </div>
        </form>
      ) : (
        <div className="empty-state">
          <p>Nenhum item cadastrado para este animal.</p>
        </div>
      )}
    </Modal>
  );
}