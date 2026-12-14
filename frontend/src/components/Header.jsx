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

function IconeMenu({ aberto }) {
  if (aberto) {
    return (
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.2" strokeLinecap="round" aria-hidden="true">
        <path d="M6 6l12 12M18 6L6 18" />
      </svg>
    );
  }
  return (
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.2" strokeLinecap="round" aria-hidden="true">
      <path d="M4 7h16M4 12h16M4 17h16" />
    </svg>
  );
}

export default function Header() {
  const { pathname } = useLocation();
  const navigate = useNavigate();
  const { usuario, perfil, estaAutenticado, logout } = useAuth();
  const info = perfil ? PERFIS[perfil] : null;
  const naHome = pathname === '/';
  const naConta = pathname === '/conta';
  const [ativa, setAtiva] = useState('');
  const [menuPath, setMenuPath] = useState(null);
  const menuAberto = menuPath === pathname;

  const fecharMenu = () => setMenuPath(null);
  const alternarMenu = () => setMenuPath((atual) => (atual === pathname ? null : pathname));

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

  useEffect(() => {
    if (!menuAberto) return undefined;
    function aoTeclar(evento) {
      if (evento.key === 'Escape') setMenuPath(null);
    }
    document.addEventListener('keydown', aoTeclar);
    return () => document.removeEventListener('keydown', aoTeclar);
  }, [menuAberto]);

  async function sair(evento) {
    evento.preventDefault();
    fecharMenu();
    await logout();
    navigate('/');
  }

  function irParaTopo(evento) {
    fecharMenu();
    if (!naHome) return;
    evento.preventDefault();
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }

  function irParaSecao(evento, id) {
    evento.preventDefault();
    setAtiva(id);
    fecharMenu();
    document.getElementById(id)?.scrollIntoView({ behavior: 'smooth' });
  }

  const rotaPainel = rotaDoPerfil(perfil);
  const mostrarMenuMobile = naHome || estaAutenticado;

  return (
    <header className="site-header">
      <div className="wrap header-inner">
        <Link className="brand" to="/" onClick={irParaTopo}>
          <span className="brand-mark"><IconePata /></span>
          <span>CentralPets</span>
        </Link>

        {/* Navegação Desktop (> 768px) */}
        <div className="header-right header-desktop">
          {naHome && (
            <nav className="nav-principal" aria-label="Seções da página inicial">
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

        {/* Barra compacta Mobile (<= 768px) */}
        {mostrarMenuMobile && (
          <div className="header-mobile-acoes">
            {naHome && !estaAutenticado && (
              <Link className="btn btn-primary btn-sm" to="/cadastro" onClick={fecharMenu}>
                Criar conta
              </Link>
            )}
            {naHome && estaAutenticado && (
              <Link className="btn btn-primary btn-sm" to={rotaPainel} onClick={fecharMenu}>
                Painel
              </Link>
            )}
            <button
              className="menu-toggle"
              type="button"
              aria-expanded={menuAberto}
              aria-controls="menu-mobile"
              aria-label={menuAberto ? 'Fechar menu' : 'Abrir menu'}
              onClick={alternarMenu}
            >
              <IconeMenu aberto={menuAberto} />
            </button>
          </div>
        )}
      </div>

      {/* Painel expansível Mobile (<= 768px) */}
      {mostrarMenuMobile && menuAberto && (
        <nav id="menu-mobile" className="mobile-menu" aria-label="Menu principal">
          <div className="wrap mobile-menu-inner">
            {estaAutenticado && info && (
              <div className="mobile-user">
                <strong>{usuario?.nome || info.label}</strong>
                <span className="badge">{info.label}</span>
              </div>
            )}

            {naHome && (
              <div className="mobile-menu-grupo">
                {SECOES.map((item) => (
                  <a
                    key={item.id}
                    href={`#${item.id}`}
                    className={`mobile-menu-link ${ativa === item.id ? 'ativo' : ''}`}
                    onClick={(e) => irParaSecao(e, item.id)}
                  >
                    {item.rotulo}
                  </a>
                ))}
              </div>
            )}

            <div className="mobile-menu-grupo">
              {estaAutenticado ? (
                <>
                  <Link className="mobile-menu-link" to={rotaPainel} onClick={fecharMenu}>
                    Meu painel
                  </Link>
                  <Link className="mobile-menu-link" to="/conta" onClick={fecharMenu}>
                    Minha conta
                  </Link>
                  <a href="#/" className="mobile-menu-link mobile-menu-sair" onClick={sair}>
                    Sair da conta
                  </a>
                </>
              ) : (
                <>
                  <Link className="mobile-menu-link" to="/login" onClick={fecharMenu}>
                    Entrar na minha conta
                  </Link>
                  <Link className="btn btn-primary btn-block" to="/cadastro" onClick={fecharMenu}>
                    Criar conta
                  </Link>
                </>
              )}
            </div>
          </div>
        </nav>
      )}
    </header>
  );
}
