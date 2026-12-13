import { useEffect, useState } from 'react';
import { prepararArquivoFoto, srcFoto } from '../utils.js';
import { ESPECIES, GENEROS } from '../constantes.js';
import { useToast } from './Toast.jsx';

function especieInicial(valor) {
  if (!valor) return { escolha: '', outra: '' };
  if (ESPECIES.includes(valor)) return { escolha: valor, outra: '' };
  return { escolha: 'Outro', outra: valor };
}

function itensIniciais(inicial) {
  const lista = (inicial?.itens || [])
    .map((item) => (typeof item === 'string'
      ? { id: null, nome: item, status: 'DISPONIVEL' }
      : { id: item.id ?? null, nome: item.nome || '', status: item.status || 'DISPONIVEL' }));
  return lista.length ? lista : [{ id: null, nome: '', status: 'DISPONIVEL' }];
}

const UNIDADES = { dias: ['dia', 'dias'], meses: ['mês', 'meses'], anos: ['ano', 'anos'] };

function idadeInicial(texto) {
  const partes = String(texto ?? '').trim().split(' ');
  if (!/^[0-9]+$/.test(partes[0])) return { numero: '', unidade: 'anos' };
  const u = (partes[1] || '').toLowerCase();
  const unidade = u.startsWith('d') ? 'dias' : u.startsWith('m') ? 'meses' : 'anos';
  return { numero: partes[0], unidade };
}

export default function FormAnimal({ inicial = null, textoBotao, onSalvar, onCancelar }) {
  const toast = useToast();
  const esp = especieInicial(inicial?.especie);
  const idadeIni = idadeInicial(inicial?.idade);
  const [form, setForm] = useState({
    nome: inicial?.nome || '',
    especie: esp.escolha,
    outraEspecie: esp.outra,
    genero: inicial?.genero || '',
    idadeNumero: idadeIni.numero,
    idadeUnidade: idadeIni.unidade,
    meta: inicial?.meta ?? '',
    mensalidadeSugerida: inicial?.mensalidadeSugerida ?? '',
    descricao: inicial?.descricao || '',
    necessidades: (inicial?.necessidades || []).join(', '),
    urgente: Boolean(inicial?.urgente)
  });
  const [itens, setItens] = useState(() => itensIniciais(inicial));
  const [fotoArquivo, setFotoArquivo] = useState(null);
  const [fotoPrevia, setFotoPrevia] = useState(inicial?.fotoUrl || inicial?.foto || '');
  const [removerFoto, setRemoverFoto] = useState(false);
  const [enviando, setEnviando] = useState(false);

  useEffect(() => () => {
    if (fotoPrevia && fotoPrevia.startsWith('blob:')) {
      URL.revokeObjectURL(fotoPrevia);
    }
  }, [fotoPrevia]);

  const mudar = (campo) => (evento) =>
    setForm((atual) => ({ ...atual, [campo]: evento.target.value }));

  function mudarItem(indice, nome) {
    setItens((atual) => atual.map((item, posicao) => (posicao === indice ? { ...item, nome } : item)));
  }

  function adicionarItem() {
    setItens((atual) => [...atual, { id: null, nome: '', status: 'DISPONIVEL' }]);
  }

  function removerItem(indice) {
    setItens((atual) => atual.filter((_, posicao) => posicao !== indice));
  }

  async function escolherFoto(evento) {
    const arquivo = evento.target.files?.[0];
    if (!arquivo) return;
    try {
      const pronto = await prepararArquivoFoto(arquivo);
      if (fotoPrevia && fotoPrevia.startsWith('blob:')) {
        URL.revokeObjectURL(fotoPrevia);
      }
      setFotoArquivo(pronto);
      setFotoPrevia(URL.createObjectURL(pronto));
      setRemoverFoto(false);
    } catch (erro) {
      toast(erro.message, 'erro');
      evento.target.value = '';
    }
  }

  function limparFoto() {
    if (fotoPrevia && fotoPrevia.startsWith('blob:')) {
      URL.revokeObjectURL(fotoPrevia);
    }
    setFotoArquivo(null);
    setFotoPrevia('');
    setRemoverFoto(Boolean(inicial?.fotoUrl || inicial?.foto));
  }

  async function enviar(evento) {
    evento.preventDefault();
    setEnviando(true);
    try {
      const digitada = form.outraEspecie.trim();
      const especie = form.especie === 'Outro'
        ? digitada.charAt(0).toUpperCase() + digitada.slice(1)
        : form.especie;
      const mensalidade = form.mensalidadeSugerida === '' ? null : Number(form.mensalidadeSugerida);

      await onSalvar({
        nome: form.nome.trim(),
        especie,
        genero: form.genero,
        idade: form.idadeNumero
          ? `${form.idadeNumero} ${UNIDADES[form.idadeUnidade][Number(form.idadeNumero) === 1 ? 0 : 1]}`
          : null,
        descricao: form.descricao.trim(),
        meta: Number(form.meta),
        mensalidadeSugerida: mensalidade,
        necessidades: form.necessidades
          .split(',')
          .map((item) => item.trim())
          .filter(Boolean),
        itens: itens
          .map((item) => ({ id: item.id ?? null, nome: item.nome.trim(), status: item.status }))
          .filter((item) => item.nome),
        urgente: form.urgente,
        fotoArquivo,
        removerFoto
      });
    } finally {
      setEnviando(false);
    }
  }

  return (
    <form className="form-grid" onSubmit={enviar}>
      <label className="field">
        <span>Nome</span>
        <input required maxLength={60} placeholder="Ex.: Mel" value={form.nome} onChange={mudar('nome')} />
      </label>
      <label className="field">
        <span>Espécie</span>
        <select required value={form.especie} onChange={mudar('especie')}>
          <option value="">Selecione</option>
          {ESPECIES.map((e) => <option key={e} value={e}>{e}</option>)}
        </select>
      </label>
      {form.especie === 'Outro' && (
        <label className="field">
          <span>Qual espécie?</span>
          <input required maxLength={40} placeholder="Ex.: Tartaruga" value={form.outraEspecie} onChange={mudar('outraEspecie')} />
        </label>
      )}
      <label className="field">
        <span>Gênero</span>
        <select required value={form.genero} onChange={mudar('genero')}>
          <option value="">Selecione</option>
          {GENEROS.map((g) => <option key={g} value={g}>{g}</option>)}
        </select>
      </label>
      <label className="field">
        <span>Idade</span>
        <div className="idade-campo">
          <input type="number" min="0" max="999" placeholder="Ex.: 3" value={form.idadeNumero} onChange={mudar('idadeNumero')} />
          <select value={form.idadeUnidade} onChange={mudar('idadeUnidade')}>
            <option value="dias">Dias</option>
            <option value="meses">Meses</option>
            <option value="anos">Anos</option>
          </select>
        </div>
      </label>
      <label className="field">
        <span>Meta de arrecadação (R$)</span>
        <input type="number" min="1" step="0.01" required placeholder="1200" value={form.meta} onChange={mudar('meta')} />
      </label>
      <label className="field">
        <span>Mensalidade sugerida para apadrinhamento (R$, opcional)</span>
        <input type="number" min="0" step="0.01" placeholder="50" value={form.mensalidadeSugerida} onChange={mudar('mensalidadeSugerida')} />
      </label>
      <label className="field full">
        <span>Descrição</span>
        <textarea required placeholder="História e situação do animal" value={form.descricao} onChange={mudar('descricao')} />
      </label>
      <label className="field full">
        <span>Necessidades (separadas por vírgula)</span>
        <input placeholder="Ração, consultas, castração" value={form.necessidades} onChange={mudar('necessidades')} />
      </label>

      <div className="field full">
        <span>Itens para doação (o doador escolhe o que quer levar)</span>
        <div className="itens-editor">
          {itens.map((item, indice) => {
            const doado = item.status === 'DOADO';
            return (
              <div className="item-linha" key={item.id ?? `novo-${indice}`}>
                <input
                  maxLength={80}
                  placeholder="Ex.: Ração 10 kg"
                  value={item.nome}
                  disabled={doado}
                  onChange={(evento) => mudarItem(indice, evento.target.value)}
                />
                {doado ? (
                  <span className="badge badge-ok">Doado</span>
                ) : (
                  <button
                    className="icon-btn"
                    type="button"
                    aria-label="Remover item"
                    onClick={() => removerItem(indice)}
                  >
                    &times;
                  </button>
                )}
              </div>
            );
          })}
        </div>
        <button className="btn btn-ghost btn-sm btn-adicionar-item" type="button" onClick={adicionarItem}>
          + Adicionar item
        </button>
      </div>

      <label className="filtro-check full">
        <input
          type="checkbox"
          checked={form.urgente}
          onChange={(evento) => setForm((atual) => ({ ...atual, urgente: evento.target.checked }))}
        />
        Caso urgente
      </label>
      <label className="field full">
        <span>Foto do animal (opcional, JPEG/PNG/WebP até 2 MB)</span>
        <input type="file" accept="image/jpeg,image/png,image/webp" onChange={escolherFoto} />
        {fotoPrevia && (
          <div>
            <img className="foto-previa" src={srcFoto(fotoPrevia)} alt="Prévia da foto" />
            <button
              className="btn btn-ghost btn-sm"
              type="button"
              style={{ marginTop: '0.5rem' }}
              onClick={limparFoto}
            >
              Remover foto
            </button>
          </div>
        )}
      </label>
      <div className="form-actions full">
        {onCancelar && (
          <button className="btn btn-ghost" type="button" onClick={onCancelar}>Cancelar</button>
        )}
        <button className="btn btn-primary" type="submit" disabled={enviando}>
          {enviando ? 'Salvando...' : textoBotao}
        </button>
      </div>
    </form>
  );
}
