import { fmtData, fmtMoeda } from '../utils.js';

function modalidade(doacao) {
  if (doacao.modalidade === 'PADRINHO') return 'Padrinho';
  if (doacao.modalidade === 'AVULSA') return 'Doação avulsa';
  return doacao.perfil === 'PADRINHO' ? 'Padrinho' : 'Doação avulsa';
}

function forma(doacao) {
  if (doacao.formaPagamento === 'CARTAO') {
    return doacao.parcelas && doacao.parcelas > 1
      ? `Cartão de crédito (${doacao.parcelas}x)`
      : 'Cartão de crédito';
  }
  return 'Pix';
}

function badgeStatus(status) {
  if (status === 'DOADO') return { texto: 'Doado', classe: 'badge-ok' };
  if (status === 'CANCELADA') return { texto: 'Cancelada', classe: 'badge-muted' };
  return { texto: 'Pendente', classe: 'badge-muted' };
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
          {doacoes.map((doacao) => {
            const st = badgeStatus(doacao.status);
            return (
              <tr key={doacao.id}>
                <td>{fmtData(doacao.data)}</td>
                <td>{doacao.id}</td>
                {mapaAnimais && <td>{mapaAnimais.get(String(doacao.animalId)) || '—'}</td>}
                <td>{doacao.doadorNome || 'Anônimo'}</td>
                <td>{modalidade(doacao)}</td>
                <td>{forma(doacao)}</td>
                <td className="valor">{fmtMoeda(doacao.valor)}</td>
                <td>
                  <span className={`badge ${st.classe}`}>{st.texto}</span>
                </td>
              </tr>
            );
          })}
        </tbody>
      </table>
    </div>
  );
}
