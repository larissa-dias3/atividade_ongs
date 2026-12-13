import { fmtData, fmtMoeda } from '../utils.js';

function modalidade(doacao) {
  if (doacao.modalidade === 'PADRINHO') return 'Padrinho';
  if (doacao.modalidade === 'AVULSA') return 'Doação avulsa';
  return doacao.perfil === 'PADRINHO' ? 'Padrinho' : 'Doação avulsa';
}

function forma(doacao) {
  return doacao.formaPagamento === 'CARTAO' ? 'Cartão de crédito' : 'Pix';
}

export default function TabelaDoacoes({ doacoes, mapaAnimais = null }) {
  return (
    <div className="card table-wrap">
      <table className="table">
        <thead>
          <tr>
            <th>Data</th>
            <th>Cód</th>
            {mapaAnimais && <th>Animal</th>}
            <th>Doador</th>
            <th>Modalidade</th>
            <th>Forma de pagamento</th>
            <th>Valor</th>
            <th>Status</th>
          </tr>
        </thead>
        <tbody>
          {doacoes.map((doacao) => (
            <tr key={doacao.id}>
              <td>{fmtData(doacao.data)}</td>
              <td>{doacao.id}</td>
              {mapaAnimais && <td>{mapaAnimais.get(String(doacao.animalId)) || '—'}</td>}
              <td>{doacao.doadorNome || 'Anônimo'}</td>
              <td>{modalidade(doacao)}</td>
              <td>{forma(doacao)}</td>
              <td className="valor">{fmtMoeda(doacao.valor)}</td>
              <td>
                <span className="badge badge-ok">
                  {doacao.status === 'CANCELADA' ? 'Cancelada' : 'Doado'}
                </span>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}