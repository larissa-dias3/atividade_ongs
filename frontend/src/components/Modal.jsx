import { useEffect } from 'react';

export default function Modal({ titulo, onFechar, largo = false, children }) {
  useEffect(() => {
    document.body.classList.add('modal-aberto');

    function aoTeclar(evento) {
      if (evento.key === 'Escape') onFechar();
    }

    document.addEventListener('keydown', aoTeclar);
    return () => {
      document.body.classList.remove('modal-aberto');
      document.removeEventListener('keydown', aoTeclar);
    };
  }, [onFechar]);

  return (
    <div
      className="modal-overlay"
      onClick={(evento) => {
        if (evento.target === evento.currentTarget) onFechar();
      }}
    >
      <div
        className={`modal ${largo ? 'modal-lg' : ''}`}
        role="dialog"
        aria-modal="true"
        aria-labelledby="modal-titulo"
      >
        <div className="modal-head">
          <h2 id="modal-titulo">{titulo}</h2>
          <button className="icon-btn" type="button" onClick={onFechar} aria-label="Fechar">
            &times;
          </button>
        </div>
        <div className="modal-body">{children}</div>
      </div>
    </div>
  );
}