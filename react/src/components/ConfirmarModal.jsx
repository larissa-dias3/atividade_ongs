import Modal from './Modal.jsx';

export default function ConfirmarModal({
  titulo = 'Confirmar',
  mensagem,
  textoConfirmar = 'Confirmar',
  perigo = false,
  onConfirmar,
  onCancelar
}) {
  return (
    <Modal titulo={titulo} onFechar={onCancelar}>
      <p>{mensagem}</p>
      <div className="modal-actions">
        <button className="btn btn-ghost" type="button" onClick={onCancelar}>Cancelar</button>
        <button
          className={`btn ${perigo ? 'btn-danger' : 'btn-primary'}`}
          type="button"
          onClick={onConfirmar}
        >
          {textoConfirmar}
        </button>
      </div>
    </Modal>
  );
}