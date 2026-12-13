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

// Aceita caminho de arquivo (img/animais/mel.jpg), endereço completo ou foto enviada no formulário.
export function srcFoto(foto) {
  if (!foto) return '';
  return /^(data:|https?:|\/)/.test(foto) ? foto : `/${foto}`;
}

// Lê a foto escolhida e a reduz (máx. 800 px) para caber no armazenamento do navegador.
export function lerFoto(arquivo, larguraMax = 800) {
  return new Promise((resolve, reject) => {
    if (!arquivo) {
      resolve(null);
      return;
    }
    if (!arquivo.type.startsWith('image/')) {
      reject(new Error('Escolha um arquivo de imagem.'));
      return;
    }
    const leitor = new FileReader();
    leitor.onerror = () => reject(new Error('Não foi possível ler a foto.'));
    leitor.onload = () => {
      const imagem = new Image();
      imagem.onerror = () => reject(new Error('Não foi possível abrir a foto.'));
      imagem.onload = () => {
        const escala = Math.min(1, larguraMax / imagem.width);
        const canvas = document.createElement('canvas');
        canvas.width = Math.round(imagem.width * escala);
        canvas.height = Math.round(imagem.height * escala);
        canvas.getContext('2d').drawImage(imagem, 0, 0, canvas.width, canvas.height);
        resolve(canvas.toDataURL('image/jpeg', 0.8));
      };
      imagem.src = leitor.result;
    };
    leitor.readAsDataURL(arquivo);
  });
}