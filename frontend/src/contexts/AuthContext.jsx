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

  const atualizarSessao = useCallback((resposta) => {
    setSessao(resposta);
    if (resposta.accessToken) setToken(resposta.accessToken);
    if (resposta.usuario) setUsuario(resposta.usuario);
    return resposta.usuario;
  }, []);

  const atualizarUsuarioLocal = useCallback((dados) => {
    salvarUsuarioLocal(dados);
    setUsuario(dados);
    return dados;
  }, []);

  const login = useCallback(async (email, senha) => {
    const resposta = await api.login(email, senha);
    return atualizarSessao(resposta);
  }, [atualizarSessao]);

  const registrar = useCallback(async (dados) => {
    const resposta = await api.registrar(dados);
    return atualizarSessao(resposta);
  }, [atualizarSessao]);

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
    return atualizarUsuarioLocal(dados);
  }, [atualizarUsuarioLocal]);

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
      recarregarUsuario,
      atualizarSessao,
      atualizarUsuarioLocal
    }),
    [
      token,
      usuario,
      carregando,
      login,
      registrar,
      logout,
      recarregarUsuario,
      atualizarSessao,
      atualizarUsuarioLocal
    ]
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
