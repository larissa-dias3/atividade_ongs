const BASE = 'https://viacep.com.br/ws';

const ABREVIACOES = {
  r: 'rua',
  av: 'avenida',
  tv: 'travessa',
  al: 'alameda',
  pc: 'praca',
  pca: 'praca',
  est: 'estrada',
  rod: 'rodovia'
};

export function soDigitos(texto, max = 8) {
  return String(texto ?? '').replace(/\D/g, '').slice(0, max);
}

export function mascaraCep(texto) {
  const digitos = soDigitos(texto, 8);
  return digitos.length > 5 ? `${digitos.slice(0, 5)}-${digitos.slice(5)}` : digitos;
}

// Tira "Rua", "Avenida" etc. do começo.
export function limparLogradouro(texto) {
  return String(texto ?? '')
    .trim()
    .replace(/^(rua|r\.|avenida|av\.?|travessa|tv\.?|alameda|al\.?|praça|praca|estrada|rodovia)\s+/i, '');
}

// Deixa o nome da rua em minúsculas, sem acento, e expande "Av." para "avenida".
function normalizarRua(texto) {
  const palavras = String(texto ?? '')
    .toLowerCase()
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .replace(/[^a-z0-9\s]/g, ' ')
    .split(/\s+/)
    .filter(Boolean);
  if (palavras.length > 0 && ABREVIACOES[palavras[0]]) palavras[0] = ABREVIACOES[palavras[0]];
  return palavras.join(' ');
}

// Fica só com as ruas que têm o mesmo nome da digitada (ou que contêm o nome).
export function filtrarPorRua(lista, ruaDigitada) {
  const alvo = normalizarRua(ruaDigitada);
  const exatas = lista.filter((item) => normalizarRua(item.rua) === alvo);
  if (exatas.length > 0) return exatas;

  const nome = normalizarRua(limparLogradouro(ruaDigitada));
  const contem = lista.filter((item) => ` ${normalizarRua(item.rua)} `.includes(` ${nome} `));
  return contem.length > 0 ? contem : lista;
}

// Diz se o número cabe na faixa que o ViaCEP informa (ex.: "de 1 a 99 - lado ímpar").
// Devolve true (cabe), false (não cabe) ou null (não dá para saber).
export function combinaNumero(complemento, numero) {
  const n = Number(numero);
  if (!Number.isFinite(n) || n <= 0) return null;

  const texto = String(complemento ?? '').toLowerCase();
  if (!texto.trim()) return null;

  if (/lado\s+par/.test(texto) && n % 2 !== 0) return false;
  if (/lado\s+[ií]mpar/.test(texto) && n % 2 === 0) return false;

  const numeros = (texto.match(/\d+/g) || []).map(Number);
  if (numeros.length === 0) return null;
  const menor = Math.min(...numeros);
  const maior = Math.max(...numeros);

  if (/ao\s+fim/.test(texto)) return n >= menor;
  if (/\bde\s+\d/.test(texto)) return n >= menor && n <= maior;
  if (/at[eé]\s+\d/.test(texto)) return n <= maior;
  return null;
}

// Prefere os CEPs cuja faixa contém o número; depois os que não informam faixa.
export function filtrarPorNumero(lista, numero) {
  const pontos = lista.map((item) => ({ item, ok: combinaNumero(item.complemento, numero) }));

  const certos = pontos.filter((p) => p.ok === true).map((p) => p.item);
  if (certos.length > 0) return certos;

  const incertos = pontos.filter((p) => p.ok === null).map((p) => p.item);
  if (incertos.length > 0) return incertos;

  return lista;
}

export async function buscarPorCep(cep, signal) {
  const resposta = await fetch(`${BASE}/${cep}/json/`, { signal });
  if (!resposta.ok) throw new Error('Falha na consulta do CEP.');
  const dados = await resposta.json();
  if (dados.erro) return null;
  return {
    cep: dados.cep,
    rua: dados.logradouro || '',
    bairro: dados.bairro || '',
    cidade: dados.localidade || '',
    uf: dados.uf || ''
  };
}

export async function buscarCeps(uf, cidade, rua, signal) {
  const url = `${BASE}/${encodeURIComponent(uf)}/${encodeURIComponent(cidade)}/${encodeURIComponent(rua)}/json/`;
  const resposta = await fetch(url, { signal });
  if (!resposta.ok) throw new Error('Falha na consulta de endereço.');
  const dados = await resposta.json();
  if (!Array.isArray(dados)) return [];
  return dados.map((item) => ({
    cep: item.cep,
    rua: item.logradouro || '',
    bairro: item.bairro || '',
    complemento: item.complemento || ''
  }));
}

// Procura primeiro com o nome completo ("Avenida Paulista"); se não achar, só com "Paulista".
export async function buscarCepsDaRua(uf, cidade, ruaDigitada, signal) {
  const completa = String(ruaDigitada ?? '').trim();
  let lista = await buscarCeps(uf, cidade, completa, signal);

  if (lista.length === 0) {
    const curta = limparLogradouro(completa);
    if (curta && curta !== completa) lista = await buscarCeps(uf, cidade, curta, signal);
  }

  return filtrarPorRua(lista, completa);
}