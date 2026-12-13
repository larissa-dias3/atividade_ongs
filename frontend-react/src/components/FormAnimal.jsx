import { useState } from 'react';
import { lerFoto, srcFoto } from '../utils.js';
import { ESPECIES, GENEROS } from '../constantes.js';
import { useToast } from './Toast.jsx';

function especieInicial(valor) {
  if (!valor) return { escolha: '', outra: '' };
  if (ESPECIES.includes(valor)) return { escolha: valor, outra: '' };
  return { escolha: 'Outro', outra: valor };
}

export default function FormAnimal({ inicial = null, textoBotao, onSalvar, onCancelar }) {
  const toast = useToast();
  const esp = especieInicial(inicial?.especie);
  const [form, setForm] = useState({
    nome: inicial?.nome || '',
    especie: esp.escolha,
    outraEspecie: esp.outra,
    genero: inicial?.genero || '',
    idade: inicial?.idade && inicial.idade !== 'Não informada' ? inicial.idade : '',
    meta: inicial?.meta ?? '',
    descricao: inicial?.descricao || '',
    necessidades: (inicial?.necessidades || []).join(', '),
    urgente: Boolean(inicial?.urgente)
  });
  const [foto, setFoto] = useState(inicial?.foto || '');
  const [enviando, setEnviando] = useState(false);

  const mudar = (campo) => (evento) =>
    setForm((atual) => ({ ...atual, [campo]: evento.target.value }));

  async function escolherFoto(evento) {
    const arquivo = evento.target.files?.[0];
    if (!arquivo) return;
    try {
      setFoto(await lerFoto(arquivo));
    } catch (erro) {
      toast(erro.message, 'erro');
      evento.target.value = '';
    }
  }

  async function enviar(evento) {
    evento.preventDefault();
    setEnviando(true);
    try {
      const digitada = form.outraEspecie.trim();
      const especie = form.especie === 'Outro'
        ? digitada.charAt(0).toUpperCase() + digitada.slice(1)
        : form.especie;
      await onSalvar({
        nome: form.nome.trim(),
        especie,
        genero: form.genero,
        idade: form.idade.trim() || 'Não informada',
        descricao: form.descricao.trim(),
        meta: Number(form.meta),
        necessidades: form.necessidades
          .split(',')
          .map((item) => item.trim())
          .filter(Boolean),
        urgente: form.urgente,
        ...(foto ? { foto } : {})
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
        <input maxLength={30} placeholder="Ex.: 3 anos" value={form.idade} onChange={mudar('idade')} />
      </label>
      <label className="field">
        <span>Meta de arrecadação (R$)</span>
        <input type="number" min="1" step="0.01" required placeholder="1200" value={form.meta} onChange={mudar('meta')} />
      </label>
      <label className="field full">
        <span>Descrição</span>
        <textarea required placeholder="História e situação do animal" value={form.descricao} onChange={mudar('descricao')} />
      </label>
      <label className="field full">
        <span>Necessidades (separadas por vírgula)</span>
        <input placeholder="Ração, consultas, castração" value={form.necessidades} onChange={mudar('necessidades')} />
      </label>
      <label className="filtro-check full">
        <input
          type="checkbox"
          checked={form.urgente}
          onChange={(evento) => setForm((atual) => ({ ...atual, urgente: evento.target.checked }))}
        />
        Caso urgente
      </label>
      <label className="field full">
        <span>Foto do animal (opcional)</span>
        <input type="file" accept="image/*" onChange={escolherFoto} />
        {foto && <img className="foto-previa" src={srcFoto(foto)} alt="Prévia da foto" />}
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