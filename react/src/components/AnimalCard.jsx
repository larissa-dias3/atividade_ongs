import { fmtData, srcFoto } from '../utils.js';
import BarraProgresso from './BarraProgresso.jsx';
import IconePata from './IconePata.jsx';

const MAX_CHIPS = 4;

function Necessidades({ itens }) {
  if (!Array.isArray(itens) || itens.length === 0) return null;
  const visiveis = itens.slice(0, MAX_CHIPS);
  const extras = itens.length - visiveis.length;

  return (
    <div className="animal-needs">
      <span className="animal-needs-label">Precisa de</span>
      <ul className="chips-lista">
        {visiveis.map((item, indice) => (
          <li key={`${item}-${indice}`} className="chip-need">{item}</li>
        ))}
        {extras > 0 && <li className="chip-need chip-more">+{extras}</li>}
      </ul>
    </div>
  );
}

export default function AnimalCard({ animal, children }) {
  const dadosAnimal = [animal.especie, animal.genero, animal.idade, animal.ongNome]
    .filter(Boolean)
    .join(' • ');

  return (
    <article className="card animal-card">
      <div className="animal-photo">
        {(animal.fotoUrl || animal.foto)
          ? <img src={srcFoto(animal.fotoUrl || animal.foto)} alt={'Foto de ' + animal.nome} loading="lazy" />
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
            : animal.metaAtingida
              ? <span className="badge badge-meta">Meta atingida</span>
              : <span className="badge badge-muted">Inativo</span>}
        </div>
        {animal.publicadoEm && (
          <p className="animal-meta">Publicado em {fmtData(animal.publicadoEm)}</p>
        )}
        <p className="animal-desc">{animal.descricao}</p>
        <Necessidades itens={animal.necessidades} />
        <BarraProgresso animal={animal} />
        {children && <div className="card-actions">{children}</div>}
      </div>
    </article>
  );
}