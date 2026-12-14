import { Navigate, Route, Routes } from 'react-router-dom';
import Header from './components/Header.jsx';
import { ToastProvider } from './components/Toast.jsx';
import { AuthProvider, useAuth } from './contexts/AuthContext.jsx';
import { rotaDoPerfil } from './lib/state.js';
import Home from './pages/Home.jsx';
import Login from './pages/Login.jsx';
import Cadastro from './pages/Cadastro.jsx';
import Usuario from './pages/Usuario.jsx';
import Adm from './pages/Adm.jsx';
import Conta from './pages/Conta.jsx';
import CheckoutSimulado from './pages/CheckoutSimulado.jsx';

function RotaProtegida({ perfisPermitidos, children }) {
  const { estaAutenticado, perfil, carregando } = useAuth();

  if (carregando) {
    return <div className="loading">Verificando sessão…</div>;
  }

  if (!estaAutenticado) {
    return <Navigate to="/login" replace />;
  }

  if (perfisPermitidos && !perfisPermitidos.includes(perfil)) {
    return <Navigate to={rotaDoPerfil(perfil)} replace />;
  }

  return children;
}

export default function App() {
  return (
    <AuthProvider>
      <ToastProvider>
        <Header />
        <main className="wrap">
          <Routes>
            <Route path="/" element={<Home />} />
            <Route path="/login" element={<Login />} />
            <Route path="/cadastro" element={<Cadastro />} />
            <Route
              path="/conta"
              element={(
                <RotaProtegida>
                  <Conta />
                </RotaProtegida>
              )}
            />
            <Route
              path="/checkout-simulado/doacoes/:id"
              element={(
                <RotaProtegida>
                  <CheckoutSimulado />
                </RotaProtegida>
              )}
            />
            <Route
              path="/usuario"
              element={(
                <RotaProtegida perfisPermitidos={['USUARIO', 'PADRINHO']}>
                  <Usuario />
                </RotaProtegida>
              )}
            />
            <Route
              path="/adm"
              element={(
                <RotaProtegida perfisPermitidos={['ADM', 'PROTETOR']}>
                  <Adm />
                </RotaProtegida>
              )}
            />
            <Route path="*" element={<Navigate to="/" replace />} />
          </Routes>
        </main>
        <footer className="site-footer wrap">
          CentralPets — plataforma de apoio a ONGs e protetores de animais.
        </footer>
      </ToastProvider>
    </AuthProvider>
  );
}
