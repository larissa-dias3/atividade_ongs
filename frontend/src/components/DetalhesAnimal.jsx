import { fmtData, srcFoto } from '../utils.js';
import BarraProgresso from './BarraProgresso.jsx';
import IconePata from './IconePata.jsx';
import Modal from './Modal.jsx';

function textoAtualizacao(item) {
  if (typeof item === 'string') return item;
  const data = item.data ? `${fmtData(item.data)} — ` : '';
  return `${data}${item.texto || item.descricao || ''}`;
}

export default function DetalhesAnimal({ animal, ong, onFechar, onDoar, onVerOng }) {
  const necessidades = animal.necessidades || [];
  const atualizacoes = Array.isArray(animal.atualizacoes) ? animal.atualizacoes : [];
  const foto = animal.fotoUrl || animal.foto;
  const ongNome = animal.ongNome || ong?.nome;
  const ongTelefone = animal.ongTelefone || ong?.telefone;
  const ongEndereco = animal.ongEndereco || ong?.endereco;

  return (
    <Modal titulo={animal.nome} onFechar={onFechar}>
      <div className="detalhe-foto">
        {foto
          ? <img src={srcFoto(foto)} alt={'Foto de ' + animal.nome} />
          : <IconePata />}
      </div>

      <p className="muted">
        {[animal.especie, animal.genero, animal.idade].filter(Boolean).join(' · ')}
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
        {ongNome && <p><strong>{ongNome}</strong></p>}
        {ongTelefone && <p>Tel: {ongTelefone}</p>}
        {ongEndereco && <p>{ongEndereco}</p>}
        {onVerOng && (
          <button
            className="btn btn-ghost btn-sm"
            type="button"
            style={{ marginTop: '0.5rem' }}
            onClick={onVerOng}
          >
            Conhecer perfil e história da ONG
          </button>
        )}
      </div>

      <div className="detalhe-bloco">
        <h4>Atualizações do tratamento</h4>
        {atualizacoes.length > 0 ? (
          <ul>
            {atualizacoes.map((item, indice) => (
              <li key={item.id ?? indice}>{textoAtualizacao(item)}</li>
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
