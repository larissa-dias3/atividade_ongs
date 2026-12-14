import Modal from './Modal.jsx';
import { useToast } from './Toast.jsx';

function cidadeUf(ong) {
  const det = ong?.enderecoDetalhes;
  if (det?.cidade && det?.uf) return `${det.cidade}/${det.uf}`;
  if (det?.cidade) return det.cidade;
  return '';
}

export default function PerfilOngModal({ ong, onFechar, onVerAnimais }) {
  const toast = useToast();

  if (!ong) return null;

  const localizacao = cidadeUf(ong);
  const ativos = Number(ong.animaisAtivos ?? 0);
  const total = Number(ong.totalAnimais ?? 0);

  async function copiarChave() {
    if (!ong.chavePix) return;
    try {
      await navigator.clipboard.writeText(ong.chavePix);
      toast('Chave PIX copiada.');
    } catch {
      toast('Não foi possível copiar. Selecione a chave manualmente.', 'erro');
    }
  }

  return (
    <Modal titulo={ong.nome} onFechar={onFechar} largo>
      {localizacao && <p className="muted" style={{ marginBottom: '0.75rem' }}>{localizacao}</p>}

      <div className="stats" style={{ marginBottom: '1rem' }}>
        <div className="stat">
          <div className="stat-label">Animais precisando de ajuda</div>
          <div className="stat-value">{ativos}</div>
        </div>
        <div className="stat">
          <div className="stat-label">Total de animais cadastrados</div>
          <div className="stat-value">{total}</div>
        </div>
      </div>

      {ong.descricao && (
        <div className="detalhe-bloco">
          <h4>Sobre a atuação</h4>
          <p>{ong.descricao}</p>
        </div>
      )}

      <div className="detalhe-bloco">
        <h4>História de vida</h4>
        {ong.historia ? (
          <p className="ong-historia">{ong.historia}</p>
        ) : (
          <p className="muted">Esta ONG ainda não cadastrou sua história de vida.</p>
        )}
      </div>

      {(ong.telefone || ong.endereco) && (
        <div className="detalhe-bloco">
          <h4>Contato e endereço</h4>
          {ong.telefone && <p>Telefone: {ong.telefone}</p>}
          {ong.endereco && <p>{ong.endereco}</p>}
        </div>
      )}

      {ong.chavePix && (
        <div className="pix-box">
          <span className="muted">Chave PIX ({ong.tipoChavePix || 'PIX'})</span>
          <div className="pix-key">
            <code>{ong.chavePix}</code>
            <button type="button" className="btn btn-sm" onClick={copiarChave}>
              Copiar
            </button>
          </div>
        </div>
      )}

      <div className="modal-actions">
        <button className="btn btn-ghost" type="button" onClick={onFechar}>
          Fechar
        </button>
        {onVerAnimais && ativos > 0 && (
          <button
            className="btn btn-primary"
            type="button"
            onClick={() => onVerAnimais(ong.nome)}
          >
            Ver animais desta ONG ({ativos})
          </button>
        )}
      </div>
    </Modal>
  );
}
