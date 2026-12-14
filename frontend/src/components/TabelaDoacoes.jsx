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
      <table className="table table-responsive">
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
                <td data-label="Data">{fmtData(doacao.data)}</td>
                <td data-label="Código">#{doacao.id}</td>
                {mapaAnimais && (
                  <td data-label="Animal">{mapaAnimais.get(String(doacao.animalId)) || '—'}</td>
                )}
                <td data-label="Doador">{doacao.doadorNome || 'Anônimo'}</td>
                <td data-label="Modalidade">{modalidade(doacao)}</td>
                <td data-label="Forma">{forma(doacao)}</td>
                <td data-label="Valor" className="valor">{fmtMoeda(doacao.valor)}</td>
                <td data-label="Status">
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
