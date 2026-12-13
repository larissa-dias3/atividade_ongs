import { CONFIG } from './lib/config.js';

export function fmtMoeda(valor) {
  return Number(valor || 0).toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' });
}

export function fmtData(valor) {
  if (!valor) return '—';
  const bruto = String(valor);
  const data = new Date(/^\d{4}-\d{2}-\d{2}$/.test(bruto) ? `${bruto}T12:00:00` : bruto);
  if (Number.isNaN(data.getTime())) return '—';
  return data.toLocaleDateString('pt-BR');
}

function origemApi() {
  return CONFIG.BASE_URL.replace(/\/api\/?$/, '');
}

// Resolve caminhos /api/... contra a origem do back-end, ou mantém URLs absolutas/blob/data.
export function srcFoto(foto) {
  if (!foto) return '';
  if (/^(blob:|data:|https?:)/.test(foto)) return foto;
  if (foto.startsWith('/api/')) return `${origemApi()}${foto}`;
  return foto.startsWith('/') ? foto : `/${foto}`;
}

// Redimensiona a foto escolhida (máx. 800 px) e devolve um File JPEG leve para upload multipart.
export function prepararArquivoFoto(arquivo, larguraMax = 800) {
  return new Promise((resolve, reject) => {
    if (!arquivo) {
      resolve(null);
      return;
    }
    if (!arquivo.type.startsWith('image/')) {
      reject(new Error('Escolha um arquivo de imagem.'));
      return;
    }
    const url = URL.createObjectURL(arquivo);
    const imagem = new Image();
    imagem.onerror = () => {
      URL.revokeObjectURL(url);
      reject(new Error('Não foi possível abrir a foto.'));
    };
    imagem.onload = () => {
      URL.revokeObjectURL(url);
      const escala = Math.min(1, larguraMax / imagem.width);
      const canvas = document.createElement('canvas');
      canvas.width = Math.round(imagem.width * escala);
      canvas.height = Math.round(imagem.height * escala);
      canvas.getContext('2d').drawImage(imagem, 0, 0, canvas.width, canvas.height);
      canvas.toBlob(
        (blob) => {
          if (!blob) {
            reject(new Error('Não foi possível processar a foto.'));
            return;
          }
          const nomeBase = (arquivo.name || 'foto').replace(/\.[^.]+$/, '');
          resolve(new File([blob], `${nomeBase}.jpg`, { type: 'image/jpeg' }));
        },
        'image/jpeg',
        0.82
      );
    };
    imagem.src = url;
  });
}
