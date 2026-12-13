import { useState } from 'react';
import { Link } from 'react-router-dom';
import CamposEndereco from '../components/CamposEndereco.jsx';
import { useToast } from '../components/Toast.jsx';
import { useAuth } from '../contexts/AuthContext.jsx';
import * as api from '../lib/api.js';
import { PERFIS, rotaDoPerfil } from '../lib/state.js';

function enderecoInicial(end) {
  return {
    cep: end?.cep || '',
    rua: end?.rua || '',
    numero: end?.numero || '',
    complemento: end?.complemento || '',
    cidade: end?.cidade || '',
    uf: end?.uf || ''
  };
}

export default function Conta() {
  const toast = useToast();
  const { usuario, perfil, atualizarSessao, atualizarUsuarioLocal } = useAuth();
  const [nome, setNome] = useState(usuario?.nome || '');
  const [telefone, setTelefone] = useState(usuario?.telefone || '');
  const [documento, setDocumento] = useState(usuario?.documento || '');
  const [endereco, setEndereco] = useState(() => enderecoInicial(usuario?.endereco));
  const [salvandoDados, setSalvandoDados] = useState(false);

  const [senhaAtual, setSenhaAtual] = useState('');
  const [novaSenha, setNovaSenha] = useState('');
  const [confirmarNovaSenha, setConfirmarNovaSenha] = useState('');
  const [salvandoSenha, setSalvandoSenha] = useState(false);
  const [erroSenha, setErroSenha] = useState('');

  const ehGestorOng = perfil === 'PROTETOR' || perfil === 'ADM';

  async function salvarDados(evento) {
    evento.preventDefault();
    if (!nome.trim()) {
      toast('O nome é obrigatório.', 'erro');
      return;
    }

    setSalvandoDados(true);
    try {
      const payload = {
        nome: nome.trim(),
        telefone: telefone.trim() || null,
        documento: documento.trim() || null
      };
      if (ehGestorOng) {
        payload.endereco = endereco;
      }
      const atualizado = await api.atualizarMe(payload);
      atualizarUsuarioLocal(atualizado);
      toast('Dados da conta atualizados.');
    } catch (erro) {
      toast(erro.message || 'Não foi possível atualizar os dados.', 'erro');
    } finally {
      setSalvandoDados(false);
    }
  }

  async function salvarSenha(evento) {
    evento.preventDefault();
    setErroSenha('');

    if (!senhaAtual) {
      setErroSenha('Informe sua senha atual.');
      return;
    }
    if (novaSenha.length < 8) {
      setErroSenha('A nova senha deve ter pelo menos 8 caracteres.');
      return;
    }
    if (novaSenha !== confirmarNovaSenha) {
      setErroSenha('A confirmação não confere com a nova senha.');
      return;
    }

    setSalvandoSenha(true);
    try {
      const resposta = await api.alterarSenha({ senhaAtual, novaSenha });
      if (resposta?.accessToken) {
        atualizarSessao(resposta);
      }
      setSenhaAtual('');
      setNovaSenha('');
      setConfirmarNovaSenha('');
      toast('Senha alterada com sucesso. Sessões anteriores foram encerradas.');
    } catch (erro) {
      const mensagem = erro.message || 'Não foi possível alterar a senha.';
      setErroSenha(mensagem);
      toast(mensagem, 'erro');
    } finally {
      setSalvandoSenha(false);
    }
  }

  const labelPerfil = perfil && PERFIS[perfil] ? PERFIS[perfil].label : perfil;

  return (
    <section className="cadastro">
      <div className="page-head">
        <div>
          <h1>Minha conta</h1>
          <p className="muted">
            {usuario?.email} {labelPerfil ? `· ${labelPerfil}` : ''}
          </p>
        </div>
        <Link className="btn btn-ghost btn-sm" to={rotaDoPerfil(perfil)}>
          Voltar ao painel
        </Link>
      </div>

      <h2>Dados pessoais</h2>
      <form className="form-grid" onSubmit={salvarDados}>
        <label className="field">
          <span>Nome</span>
          <input
            required
            maxLength={120}
            value={nome}
            onChange={(e) => setNome(e.target.value)}
          />
        </label>
        <label className="field">
          <span>Telefone</span>
          <input
            type="tel"
            maxLength={30}
            placeholder="(11) 99999-0000"
            value={telefone}
            onChange={(e) => setTelefone(e.target.value)}
          />
        </label>
        <label className="field full">
          <span>
            {ehGestorOng ? 'CPF ou CNPJ' : 'CPF'}{' '}
            <small className="field-opt">(opcional)</small>
          </span>
          <input
            maxLength={30}
            placeholder={ehGestorOng ? '00.000.000/0001-00' : '000.000.000-00'}
            value={documento}
            onChange={(e) => setDocumento(e.target.value)}
          />
        </label>

        {ehGestorOng && <CamposEndereco valor={endereco} onChange={setEndereco} />}

        <div className="form-actions">
          <button className="btn btn-primary" type="submit" disabled={salvandoDados}>
            {salvandoDados ? 'Salvando...' : 'Salvar alterações'}
          </button>
        </div>
      </form>

      <h2 style={{ marginTop: '2rem' }}>Alterar senha</h2>
      <form className="form-grid" onSubmit={salvarSenha} noValidate>
        <label className="field full">
          <span>Senha atual</span>
          <input
            type="password"
            required
            autoComplete="current-password"
            value={senhaAtual}
            onChange={(e) => setSenhaAtual(e.target.value)}
          />
        </label>
        <label className="field">
          <span>Nova senha (mínimo 8 caracteres)</span>
          <input
            type="password"
            required
            minLength={8}
            maxLength={72}
            autoComplete="new-password"
            value={novaSenha}
            onChange={(e) => setNovaSenha(e.target.value)}
          />
        </label>
        <label className="field">
          <span>Confirmar nova senha</span>
          <input
            type="password"
            required
            minLength={8}
            maxLength={72}
            autoComplete="new-password"
            value={confirmarNovaSenha}
            onChange={(e) => setConfirmarNovaSenha(e.target.value)}
          />
        </label>

        {erroSenha && <p className="hint full" role="alert">{erroSenha}</p>}

        <div className="form-actions">
          <button className="btn btn-primary" type="submit" disabled={salvandoSenha}>
            {salvandoSenha ? 'Alterando...' : 'Alterar senha'}
          </button>
        </div>
      </form>
    </section>
  );
}
