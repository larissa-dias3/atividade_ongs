const TOKEN_KEY = 'ong_access_token';
const USUARIO_KEY = 'ong_usuario';
const LEGACY_PERFIL_KEY = 'ong_perfil_ativo';

export const PERFIS = {
  ADM: {
    label: 'Administrador (ONG)',
    descricao: 'Cadastre animais, defina necessidades, acompanhe metas e veja todas as doações recebidas.'
  },
  PROTETOR: {
    label: 'ONG / Protetor',
    descricao: 'Gerencie os animais da sua ONG, acompanhe metas e visualize as doações recebidas.'
  },
  USUARIO: {
    label: 'Doador',
    descricao: 'Faça doações via PIX ou cartão para qualquer animal e acompanhe as metas.'
  },
  PADRINHO: {
    label: 'Padrinho',
    descricao: 'Acompanhe seus afilhados e contribua mensalmente com cada um.'
  }
};

export function rotaDoPerfil(perfil) {
  if (perfil === 'ADM' || perfil === 'PROTETOR') return '/adm';
  if (perfil === 'USUARIO' || perfil === 'PADRINHO') return '/usuario';
  return '/';
}

export function getToken() {
  return localStorage.getItem(TOKEN_KEY) || null;
}

export function getUsuario() {
  const bruto = localStorage.getItem(USUARIO_KEY);
  if (!bruto) return null;
  try {
    return JSON.parse(bruto);
  } catch {
    localStorage.removeItem(USUARIO_KEY);
    return null;
  }
}

export function getPerfil() {
  const usuario = getUsuario();
  const perfil = usuario?.perfil;
  return perfil && Object.prototype.hasOwnProperty.call(PERFIS, perfil) ? perfil : null;
}

export function setSessao({ accessToken, usuario }) {
  if (accessToken) localStorage.setItem(TOKEN_KEY, accessToken);
  if (usuario) localStorage.setItem(USUARIO_KEY, JSON.stringify(usuario));
  localStorage.removeItem(LEGACY_PERFIL_KEY);
}

export function setUsuario(usuario) {
  if (usuario) localStorage.setItem(USUARIO_KEY, JSON.stringify(usuario));
  else localStorage.removeItem(USUARIO_KEY);
}

export function limparSessao() {
  localStorage.removeItem(TOKEN_KEY);
  localStorage.removeItem(USUARIO_KEY);
  localStorage.removeItem(LEGACY_PERFIL_KEY);
}
