import { fmtData, srcFoto } from '../utils.js';
import BarraProgresso from './BarraProgresso.jsx';
import IconePata from './IconePata.jsx';
import Modal from './Modal.jsx';

function textoAtualizacao(item) {
  if (typeof item === 'string') return item;
  const data = item.data ? `${fmtData(item.data)} — ` : '';
  return `${data}${item.texto || item.descricao || ''}`;
}

export default function DetalhesAnimal({ animal, ong, onFechar, onDoar }) {
  const necessidades = animal.necessidades || [];
  const atualizacoes = Array.isArray(animal.atualizacoes) ? animal.atualizacoes : [];

  return (
    <Modal titulo={animal.nome} onFechar={onFechar}>
      <div className="detalhe-foto">
        {animal.foto
        ? <img src={srcFoto(animal.foto)} alt={'Foto de ' + animal.nome} />
          : <IconePata />}
      </div>

      <p className="muted">
        {animal.especie} · {animal.idade}
        {animal.publicadoEm ? ` · Publicado em ${fmtData(animal.publicadoEm)}` : ''}
      </p>
      {animal.urgente && <span className="badge badge-urgente">Caso urgente</span>}
      <BarraProgresso animal={animal} />

      <div className="detalhe-bloco">
        <h4>Sobre {animal.nome}</h4>
        <p>{animal.descricao}</p>
      </div>

      {necessidades.length > 0 && (
        <div className="detalhe-bloco">
          <h4>Do que precisa</h4>
          <ul>
            {necessidades.map((item) => <li key={item}>{item}</li>)}
          </ul>
        </div>
      )}

      <div className="detalhe-bloco">
        <h4>Quem cuida</h4>
        <p>{animal.ongNome || ong.nome}</p>
        {ong.telefone && <p>Tel: {ong.telefone}</p>}
        {ong.endereco && <p>{ong.endereco}</p>}
      </div>

      <div className="detalhe-bloco">
        <h4>Atualizações do tratamento</h4>
        {atualizacoes.length > 0 ? (
          <ul>
            {atualizacoes.map((item, indice) => (
              <li key={indice}>{textoAtualizacao(item)}</li>
            ))}
          </ul>
        ) : (
          <p className="muted">Nenhuma atualização publicada ainda.</p>
        )}
      </div>

      {onDoar && (
        <div className="modal-actions">
          <button className="btn btn-primary" type="button" onClick={onDoar}>
            Doar para {animal.nome}
          </button>
        </div>
      )}
    </Modal>
  );
}