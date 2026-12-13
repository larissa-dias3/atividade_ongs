export const ESPECIES = ['Gato', 'Cachorro', 'Coelho', 'Cavalo', 'Ave', 'Outro'];

export const ESPECIES_PLURAL = {
  Gato: 'Gatos',
  Cachorro: 'Cachorros',
  Coelho: 'Coelhos',
  Cavalo: 'Cavalos',
  Ave: 'Aves',
  Outro: 'Outros',
};

const SINONIMOS_ESPECIE = {
  cachorro: 'Cachorro',
  cachorros: 'Cachorro',
  cao: 'Cachorro',
  caes: 'Cachorro',
  gato: 'Gato',
  gatos: 'Gato',
  coelho: 'Coelho',
  coelhos: 'Coelho',
  cavalo: 'Cavalo',
  cavalos: 'Cavalo',
  ave: 'Ave',
  aves: 'Ave',
  passaro: 'Ave',
  passaros: 'Ave',
};

export function canonizarEspecie(valor) {
  const limpo = String(valor ?? '').trim().replace(/\s+/g, ' ');
  if (!limpo) return '';
  const chave = limpo
    .toLowerCase()
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '');
  if (SINONIMOS_ESPECIE[chave]) return SINONIMOS_ESPECIE[chave];
  return limpo.charAt(0).toUpperCase() + limpo.slice(1);
}

export const GENEROS = ['Macho', 'Fêmea', 'Não identificado'];