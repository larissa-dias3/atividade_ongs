import { createContext, useCallback, useContext, useState } from 'react';

const ToastContext = createContext(() => {});

export function ToastProvider({ children }) {
  const [itens, setItens] = useState([]);

  const toast = useCallback((mensagem, tipo = 'ok') => {
    const id = Date.now() + Math.random();
    setItens((atuais) => [...atuais, { id, mensagem, tipo }]);
    setTimeout(() => {
      setItens((atuais) => atuais.filter((item) => item.id !== id));
    }, 3200);
  }, []);

  return (
    <ToastContext.Provider value={toast}>
      {children}
      <div className="toast-root" aria-live="polite">
        {itens.map((item) => (
          <div key={item.id} className={`toast toast-${item.tipo}`}>
            {item.mensagem}
          </div>
        ))}
      </div>
    </ToastContext.Provider>
  );
}

export function useToast() {
  return useContext(ToastContext);
}