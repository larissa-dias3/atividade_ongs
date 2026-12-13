import { canonizarEspecie, ESPECIES } from './constantes.js';

export function normalizar(texto) {
  return String(texto ?? '')
    .toLowerCase()
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '');
}

function dataDe(animal) {
  const tempo = Date.parse(animal.publicadoEm);
  return Number.isNaN(tempo) ? null : tempo;
}

function porData(sentido) {
  return (a, b) => {
    const da = dataDe(a);
    const db = dataDe(b);
    if (da === null && db === null) return 0;
    if (da === null) return 1;
    if (db === null) return -1;
    return sentido * (da - db);
  };
}

export function especiesAnunciadas(lista) {
  const presentes = new Set(lista.map((a) => canonizarEspecie(a.especie)).filter(Boolean));
  const conhecidas = ESPECIES.filter((e) => e !== 'Outro' && presentes.has(e));
  const outras = [...presentes]
    .filter((e) => !ESPECIES.includes(e))
    .sort((a, b) => a.localeCompare(b, 'pt-BR'));
  return [...conhecidas, ...outras];
}

export function filtrarEOrdenar(
  lista,
  { busca = '', ordem = 'padrao', urgentes = false, especie = '', status = 'todos' }
) {
  const termo = normalizar(busca);
  const especieAlvo = canonizarEspecie(especie);
  const filtrada = lista.filter((animal) => {
    if (status !== 'todos' && animal.status !== status) return false;
    if (urgentes && !animal.urgente) return false;
    if (especieAlvo && canonizarEspecie(animal.especie) !== especieAlvo) return false;
    if (!termo) return true;
    return normalizar(animal.nome).includes(termo);
  });

  if (ordem === 'nome') {
    return [...filtrada].sort((a, b) => String(a.nome).localeCompare(String(b.nome), 'pt-BR'));
  }
  if (ordem === 'menor') {
    return [...filtrada].sort((a, b) => (a.percentual ?? 0) - (b.percentual ?? 0));
  }
  if (ordem === 'meta') {
    return [...filtrada].sort((a, b) => (b.meta ?? 0) - (a.meta ?? 0));
  }
  if (ordem === 'urgentes') {
    return [...filtrada].sort(
      (a, b) => Number(Boolean(b.urgente)) - Number(Boolean(a.urgente))
    );
  }
  if (ordem === 'recentes') return [...filtrada].sort(porData(-1));
  if (ordem === 'antigos') return [...filtrada].sort(porData(1));
  return [...filtrada].sort((a, b) => Number(Boolean(b.urgente)) - Number(Boolean(a.urgente)));
}