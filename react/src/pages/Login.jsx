import { useState } from 'react';
import { Link, Navigate, useNavigate } from 'react-router-dom';
import { useAuth } from '../contexts/AuthContext.jsx';
import { useToast } from '../components/Toast.jsx';
import { rotaDoPerfil } from '../lib/state.js';

export default function Login() {
  const navigate = useNavigate();
  const toast = useToast();
  const { estaAutenticado, perfil, carregando, login } = useAuth();
  const [semFoto, setSemFoto] = useState(false);
  const [email, setEmail] = useState('');
  const [senha, setSenha] = useState('');
  const [erro, setErro] = useState('');
  const [enviando, setEnviando] = useState(false);

  if (carregando) {
    return <div className="loading">Verificando sessão…</div>;
  }

  if (estaAutenticado) {
    return <Navigate to={rotaDoPerfil(perfil)} replace />;
  }

  async function entrar(evento) {
    evento.preventDefault();
    setErro('');

    const emailLimpo = email.trim();
    if (!emailLimpo || !senha) {
      setErro('Informe seu e-mail e sua senha.');
      return;
    }

    setEnviando(true);
    try {
      const usuario = await login(emailLimpo, senha);
      toast(`Bem-vindo(a), ${usuario.nome}!`);
      navigate(rotaDoPerfil(usuario.perfil), { replace: true });
    } catch (e) {
      setErro(e.message || 'Não foi possível realizar o login.');
      setEnviando(false);
    }
  }

  return (
    <section className={`auth ${semFoto ? 'sem-foto' : ''}`}>
      {!semFoto && (
        <img
          className="auth-foto"
          src="/img/sobre.jpg"
          alt="Cachorro e gato brincando na grama"
          onError={() => setSemFoto(true)}
        />
      )}
      <div className="auth-form">
        <h1>Uma ajuda pode<br />mudar uma vida.</h1>
        <form onSubmit={entrar} noValidate>
          <label className="field">
            <span>E-mail</span>
            <input
              name="email"
              type="email"
              autoComplete="username"
              required
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder="seu@email.com"
            />
          </label>
          <label className="field">
            <span>Senha</span>
            <input
              name="senha"
              type="password"
              autoComplete="current-password"
              required
              value={senha}
              onChange={(e) => setSenha(e.target.value)}
              placeholder="••••••••"
            />
          </label>
          <button className="btn btn-light" type="submit" disabled={enviando}>
            {enviando ? 'Entrando...' : 'Entrar'}
          </button>
        </form>
        {erro && <p className="auth-demo" role="alert">{erro}</p>}
        <p className="auth-alt">Ainda não tem cadastro?</p>
        <Link className="btn btn-outline-light" to="/cadastro">
          Criar conta
        </Link>
      </div>
    </section>
  );
}
