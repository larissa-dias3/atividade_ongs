import { fmtMoeda } from '../utils.js';

export default function BarraProgresso({ animal }) {
  const percentual = animal.percentual ?? 0;

  return (
    <div className="progress-block">
      <div className="progress-info">
        <strong>{fmtMoeda(animal.arrecadado)}</strong>
        <span className="muted">de {fmtMoeda(animal.meta)}</span>
        <span className="pct">{percentual}%</span>
      </div>
      <div
        className={`progress ${percentual >= 100 ? 'full' : ''}`}
        role="progressbar"
        aria-valuenow={percentual}
        aria-valuemin="0"
        aria-valuemax="100"
      >
        <span style={{ width: `${percentual}%` }} />
      </div>
    </div>
  );
}