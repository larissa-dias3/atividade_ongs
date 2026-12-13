import { useEffect, useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../contexts/AuthContext.jsx';
import { PERFIS, rotaDoPerfil } from '../lib/state.js';
import IconePata from './IconePata.jsx';

const SECOES = [
  { id: 'como-funciona', rotulo: 'Como funciona' },
  { id: 'aguardando', rotulo: 'Aguardando ajuda' },
  { id: 'ongs-parceiras', rotulo: 'ONGs' }
];

export default function Header() {
  const { pathname } = useLocation();
  const navigate = useNavigate();
  const { usuario, perfil, estaAutenticado, logout } = useAuth();
  const info = perfil ? PERFIS[perfil] : null;
  const naHome = pathname === '/';
  const naConta = pathname === '/conta';
  const [ativa, setAtiva] = useState('');

  useEffect(() => {
    if (!naHome) return undefined;
    function atualizar() {
      let atual = '';
      for (const item of SECOES) {
        const el = document.getElementById(item.id);
        if (el && el.getBoundingClientRect().top <= 120) atual = item.id;
      }
      setAtiva(atual);
    }
    atualizar();
    window.addEventListener('scroll', atualizar, { passive: true });
    return () => window.removeEventListener('scroll', atualizar);
  }, [naHome]);

  async function sair(evento) {
    evento.preventDefault();
    await logout();
    navigate('/');
  }

  function irParaTopo(evento) {
    if (!naHome) return;
    evento.preventDefault();
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }

  function irParaSecao(evento, id) {
    evento.preventDefault();
    setAtiva(id);
    document.getElementById(id)?.scrollIntoView({ behavior: 'smooth' });
  }

  const rotaPainel = rotaDoPerfil(perfil);

  return (
    <header className="site-header">
      <div className="wrap header-inner">
        <Link className="brand" to="/" onClick={irParaTopo}>
          <span className="brand-mark"><IconePata /></span>
          <span>CentralPets</span>
        </Link>
        <div className="header-right">
          {naHome && (
            <nav className="nav-principal">
              {SECOES.map((item) => (
                <a
                  key={item.id}
                  href={`#${item.id}`}
                  className={`nav-link ${ativa === item.id ? 'ativo' : ''}`}
                  onClick={(e) => irParaSecao(e, item.id)}
                >
                  {item.rotulo}
                </a>
              ))}
              {estaAutenticado ? (
                <Link className="btn btn-primary btn-sm" to={rotaPainel}>Meu painel</Link>
              ) : (
                <>
                  <Link className="nav-link" to="/login">Entrar</Link>
                  <Link className="btn btn-primary btn-sm" to="/cadastro">Criar conta</Link>
                </>
              )}
            </nav>
          )}
          {estaAutenticado && info && (
            <>
              {naConta && (
                <Link className="link" to={rotaPainel}>Meu painel</Link>
              )}
              <Link className="link" to="/conta">Minha conta</Link>
              <span className="badge" title={usuario?.email || ''}>
                {usuario?.nome ? `${usuario.nome} · ${info.label}` : info.label}
              </span>
              <a href="#/" className="link" onClick={sair}>Sair</a>
            </>
          )}
        </div>
      </div>
    </header>
  );
}
