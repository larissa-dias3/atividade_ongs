import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import * as api from '../lib/api.js';
import {
  getToken,
  getUsuario,
  limparSessao,
  setSessao,
  setUsuario as salvarUsuarioLocal
} from '../lib/state.js';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [token, setToken] = useState(() => getToken());
  const [usuario, setUsuario] = useState(() => getUsuario());
  const [carregando, setCarregando] = useState(() => Boolean(getToken()));

  const encerrarLocal = useCallback(() => {
    limparSessao();
    setToken(null);
    setUsuario(null);
  }, []);

  useEffect(() => {
    api.registrarHandlerNaoAutorizado(encerrarLocal);
    return () => api.registrarHandlerNaoAutorizado(null);
  }, [encerrarLocal]);

  useEffect(() => {
    const tokenSalvo = getToken();
    if (!tokenSalvo) {
      setCarregando(false);
      return undefined;
    }

    let ativo = true;
    api.me()
      .then((dados) => {
        if (!ativo) return;
        salvarUsuarioLocal(dados);
        setUsuario(dados);
      })
      .catch((erro) => {
        if (!ativo) return;
        if (erro.status === 401) {
          encerrarLocal();
        }
      })
      .finally(() => {
        if (ativo) setCarregando(false);
      });

    return () => {
      ativo = false;
    };
  }, [encerrarLocal]);

  const login = useCallback(async (email, senha) => {
    const resposta = await api.login(email, senha);
    setSessao(resposta);
    setToken(resposta.accessToken);
    setUsuario(resposta.usuario);
    return resposta.usuario;
  }, []);

  const registrar = useCallback(async (dados) => {
    const resposta = await api.registrar(dados);
    setSessao(resposta);
    setToken(resposta.accessToken);
    setUsuario(resposta.usuario);
    return resposta.usuario;
  }, []);

  const logout = useCallback(async () => {
    try {
      if (getToken()) {
        await api.logout();
      }
    } catch {
      /* mesmo que a API esteja indisponível, limpa a sessão local */
    } finally {
      encerrarLocal();
    }
  }, [encerrarLocal]);

  const recarregarUsuario = useCallback(async () => {
    const dados = await api.me();
    salvarUsuarioLocal(dados);
    setUsuario(dados);
    return dados;
  }, []);

  const valor = useMemo(
    () => ({
      token,
      usuario,
      perfil: usuario?.perfil ?? null,
      carregando,
      estaAutenticado: Boolean(token && usuario),
      login,
      registrar,
      logout,
      recarregarUsuario
    }),
    [token, usuario, carregando, login, registrar, logout, recarregarUsuario]
  );

  return <AuthContext.Provider value={valor}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const contexto = useContext(AuthContext);
  if (!contexto) {
    throw new Error('useAuth deve ser usado dentro de AuthProvider.');
  }
  return contexto;
}
