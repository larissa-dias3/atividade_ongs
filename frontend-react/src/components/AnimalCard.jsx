import { fmtData, srcFoto } from '../utils.js';
import BarraProgresso from './BarraProgresso.jsx';
import IconePata from './IconePata.jsx';

export default function AnimalCard({ animal, children }) {
  const dadosAnimal = [animal.especie, animal.genero, animal.idade, animal.ongNome]
    .filter(Boolean)
    .join(' • ');

  return (
    <article className="card animal-card">
      <div className="animal-photo">
        {animal.foto
        ? <img src={srcFoto(animal.foto)} alt={'Foto de ' + animal.nome} loading="lazy" />
          : <IconePata />}
        {animal.urgente && <span className="badge badge-urgente">Urgente</span>}
      </div>
      <div className="animal-body">
        <div className="animal-head">
          <div className="animal-id">
            <h3>{animal.nome}</h3>
            <p className="muted">{dadosAnimal}</p>
          </div>
          {animal.status === 'ATIVO'
            ? <span className="badge badge-ok">Ativo</span>
            : <span className="badge badge-muted">Inativo</span>}
        </div>
        {animal.publicadoEm && (
          <p className="animal-meta">Publicado em {fmtData(animal.publicadoEm)}</p>
        )}
        <p className="animal-desc">{animal.descricao}</p>
        <BarraProgresso animal={animal} />
        {children && <div className="card-actions">{children}</div>}
      </div>
    </article>
  );
}