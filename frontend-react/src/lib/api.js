import { CONFIG } from './config.js';
import { mesmoId } from './ids.js';
import { getToken, limparSessao } from './state.js';

let onNaoAutorizado = null;

export function registrarHandlerNaoAutorizado(handler) {
  onNaoAutorizado = handler;
}

function extrairMensagemErro(corpo, fallback) {
  if (!corpo || typeof corpo !== 'object') return fallback;
  if (corpo.campos && typeof corpo.campos === 'object') {
    const detalhes = Object.values(corpo.campos).filter(Boolean);
    if (detalhes.length > 0) return detalhes.join(' ');
  }
  return corpo.mensagem || corpo.message || corpo.detail || fallback;
}

async function http(caminho, opcoes = {}) {
  const { ignorar401 = false, headers: headersCustom = {}, ...resto } = opcoes;
  const headers = { ...headersCustom };

  if (resto.body !== undefined && !(resto.body instanceof FormData) && !headers['Content-Type']) {
    headers['Content-Type'] = 'application/json';
  }

  const token = getToken();
  if (token && !headers.Authorization) {
    headers.Authorization = `Bearer ${token}`;
  }

  const resposta = await fetch(`${CONFIG.BASE_URL}${caminho}`, {
    ...resto,
    headers
  });

  if (!resposta.ok) {
    let mensagem = `Erro ${resposta.status} ao chamar ${caminho}.`;
    try {
      const corpo = await resposta.json();
      mensagem = extrairMensagemErro(corpo, mensagem);
    } catch {
      /* resposta sem corpo JSON */
    }

    if (resposta.status === 401 && !ignorar401) {
      limparSessao();
      if (typeof onNaoAutorizado === 'function') {
        onNaoAutorizado();
      }
    }

    const erro = new Error(mensagem);
    erro.status = resposta.status;
    throw erro;
  }

  if (resposta.status === 204) return null;
  return resposta.json();
}

/* ===== Autenticação ===== */

export async function login(email, senha) {
  return http('/auth/login', {
    method: 'POST',
    body: JSON.stringify({ email, senha }),
    ignorar401: true
  });
}

export async function registrar({
  nome,
  email,
  senha,
  telefone,
  perfil = 'DOADOR',
  documento = null,
  endereco = null,
  tipoChavePix = null,
  chavePix = null
}) {
  return http('/auth/registrar', {
    method: 'POST',
    body: JSON.stringify({
      nome,
      email,
      senha,
      telefone: telefone || null,
      perfil,
      documento: documento || null,
      endereco,
      tipoChavePix: tipoChavePix || null,
      chavePix: chavePix || null
    }),
    ignorar401: true
  });
}

export async function me() {
  return http('/auth/me');
}

export async function logout() {
  return http('/auth/logout', { method: 'POST', ignorar401: true });
}

/* ===== Usuários ===== */

export async function listarUsuarios() {
  return http('/usuarios/todos');
}

export async function atualizarMe({ nome, telefone, documento, endereco }) {
  return http('/usuarios/me', {
    method: 'PATCH',
    body: JSON.stringify({ nome, telefone, documento, endereco })
  });
}

export async function alterarSenha({ senhaAtual, novaSenha }) {
  return http('/usuarios/me/senha', {
    method: 'PUT',
    body: JSON.stringify({ senhaAtual, novaSenha })
  });
}

/* ===== ONG ===== */

export async function listarOngs() {
  return http('/ongs');
}

export async function obterOng(id) {
  return http(`/ongs/${id}`);
}

export async function getOng() {
  return http('/ong');
}

export async function getMinhaOng() {
  return http('/ong/minha');
}

export async function atualizarOng(dados) {
  return http('/ong', { method: 'PUT', body: JSON.stringify(dados) });
}

/* ===== Animais ===== */

export async function listarAnimais(filtro = {}) {
  let lista = await http('/animais');
  if (filtro.status) {
    lista = lista.filter((animal) => animal.status === filtro.status);
  }
  return lista;
}

export async function listarMeusAnimais() {
  return http('/animais/meus');
}

export async function obterAnimal(id) {
  return http(`/animais/${id}`);
}

export async function criarAnimal(dados) {
  const payload = { ...dados, status: 'ATIVO' };
  return http('/animais', { method: 'POST', body: JSON.stringify(payload) });
}

export async function atualizarAnimal(id, dados) {
  return http(`/animais/${id}`, { method: 'PUT', body: JSON.stringify(dados) });
}

export async function uploadFotoAnimal(animalId, arquivo) {
  const formData = new FormData();
  formData.append('arquivo', arquivo);
  return http(`/animais/${animalId}/foto`, {
    method: 'POST',
    body: formData
  });
}

export async function removerFotoAnimal(animalId) {
  return http(`/animais/${animalId}/foto`, { method: 'DELETE' });
}

export async function doarItens(animalId, itemIds) {
  return http(`/animais/${animalId}/itens/doar`, {
    method: 'POST',
    body: JSON.stringify({ itemIds })
  });
}

export async function adicionarAtualizacao(animalId, texto) {
  return http(`/animais/${animalId}/atualizacoes`, {
    method: 'POST',
    body: JSON.stringify({ texto })
  });
}

export async function removerAtualizacao(animalId, atualizacaoId) {
  return http(`/animais/${animalId}/atualizacoes/${atualizacaoId}`, { method: 'DELETE' });
}

export async function inativarAnimal(id) {
  return http(`/animais/${id}/status`, {
    method: 'PATCH',
    body: JSON.stringify({ status: 'INATIVO' })
  });
}

export async function reativarAnimal(id) {
  return http(`/animais/${id}/status`, {
    method: 'PATCH',
    body: JSON.stringify({ status: 'ATIVO' })
  });
}

/* ===== Doações e Pagamentos ===== */

export async function listarDoacoes(filtro = {}) {
  let doacoes = await http('/doacoes');
  doacoes = [...doacoes].sort((a, b) => new Date(b.data) - new Date(a.data));
  if (filtro.animalId != null) {
    doacoes = doacoes.filter((d) => mesmoId(d.animalId, filtro.animalId));
  }
  if (filtro.padrinhoId != null) {
    doacoes = doacoes.filter((d) => mesmoId(d.padrinhoId, filtro.padrinhoId));
  }
  return doacoes;
}

export async function listarMinhasDoacoes() {
  const doacoes = await http('/doacoes/minhas');
  return [...doacoes].sort((a, b) => new Date(b.data) - new Date(a.data));
}

export async function obterDoacao(id) {
  return http(`/doacoes/${id}`);
}

export async function criarDoacao({
  animalId,
  valor,
  modalidade = 'AVULSA',
  formaPagamento = 'PIX',
  parcelas = null
}) {
  return http('/doacoes', {
    method: 'POST',
    body: JSON.stringify({
      animalId,
      valor,
      modalidade,
      formaPagamento,
      parcelas
    })
  });
}

export async function sincronizarDoacao(id) {
  return http(`/doacoes/${id}/sincronizar`, { method: 'POST' });
}

export async function confirmarPagamentoSimulado(id) {
  return http(`/pagamentos/simulado/doacoes/${id}/confirmar`, { method: 'POST' });
}

export async function cancelarPagamentoSimulado(id) {
  return http(`/pagamentos/simulado/doacoes/${id}/cancelar`, { method: 'POST' });
}

/* ===== Apadrinhamentos e Assinaturas ===== */

export async function listarAfilhados(padrinhoId) {
  if (padrinhoId == null) return [];
  const animais = await listarAnimais();
  return animais.filter((animal) =>
    (animal.padrinhoIds || []).some((id) => mesmoId(id, padrinhoId))
  );
}

export async function apadrinharAnimal(animalId, padrinhoId) {
  return http(`/animais/${animalId}/padrinhos`, {
    method: 'POST',
    body: JSON.stringify({ usuarioId: padrinhoId })
  });
}

export async function desapadrinharAnimal(animalId, padrinhoId) {
  return http(`/animais/${animalId}/padrinhos/${padrinhoId}`, { method: 'DELETE' });
}

export async function listarAssinaturas() {
  return http('/assinaturas/minhas');
}

export async function criarAssinatura({ animalId, valor }) {
  return http('/assinaturas', {
    method: 'POST',
    body: JSON.stringify({ animalId, valor })
  });
}

export async function sincronizarAssinatura(assinaturaId) {
  return http(`/assinaturas/${assinaturaId}/sincronizar`, { method: 'POST' });
}

export async function cancelarApadrinhamento(assinaturaId) {
  return http(`/assinaturas/${assinaturaId}`, { method: 'DELETE' });
}
