import { useState } from 'react';
import { Link, Navigate, useNavigate } from 'react-router-dom';
import CamposEndereco from '../components/CamposEndereco.jsx';
import Modal from '../components/Modal.jsx';
import { useToast } from '../components/Toast.jsx';
import { useAuth } from '../contexts/AuthContext.jsx';
import { rotaDoPerfil } from '../lib/state.js';

const TIPOS_PIX = ['CPF/CNPJ', 'E-mail', 'Telefone', 'Chave aleatória'];

export default function Cadastro() {
  const navigate = useNavigate();
  const toast = useToast();
  const { estaAutenticado, perfil, carregando, registrar } = useAuth();
  const [tipoPerfil, setTipoPerfil] = useState('DOADOR');
  const [nome, setNome] = useState('');
  const [documento, setDocumento] = useState('');
  const [email, setEmail] = useState('');
  const [telefone, setTelefone] = useState('');
  const [senha, setSenha] = useState('');
  const [tipoChavePix, setTipoChavePix] = useState('');
  const [chavePix, setChavePix] = useState('');
  const [endereco, setEndereco] = useState({
    cep: '',
    rua: '',
    numero: '',
    complemento: '',
    cidade: '',
    uf: ''
  });
  const [erro, setErro] = useState('');
  const [enviando, setEnviando] = useState(false);
  const [usuarioCriado, setUsuarioCriado] = useState(null);

  if (carregando) {
    return <div className="loading">Verificando sessão…</div>;
  }

  if (estaAutenticado && !usuarioCriado) {
    return <Navigate to={rotaDoPerfil(perfil)} replace />;
  }

  async function enviar(evento) {
    evento.preventDefault();
    setErro('');

    const nomeLimpo = nome.trim();
    const emailLimpo = email.trim();

    if (!nomeLimpo) {
      setErro('O nome é obrigatório.');
      return;
    }
    if (!emailLimpo) {
      setErro('O e-mail é obrigatório.');
      return;
    }
    if (senha.length < 8) {
      setErro('A senha deve ter pelo menos 8 caracteres.');
      return;
    }
    if (tipoPerfil === 'PROTETOR') {
      if (!tipoChavePix) {
        setErro('Selecione o tipo da chave PIX da ONG/Protetor.');
        return;
      }
      if (!chavePix.trim()) {
        setErro('Informe a chave PIX para receber doações.');
        return;
      }
    }

    setEnviando(true);
    try {
      const criado = await registrar({
        nome: nomeLimpo,
        email: emailLimpo,
        senha,
        telefone: telefone.trim() || null,
        perfil: tipoPerfil,
        documento: documento.trim() || null,
        endereco,
        tipoChavePix: tipoPerfil === 'PROTETOR' ? tipoChavePix : null,
        chavePix: tipoPerfil === 'PROTETOR' ? chavePix.trim() : null
      });
      toast('Conta criada com sucesso!');
      setUsuarioCriado(criado);
    } catch (e) {
      const mensagem = e.message || 'Não foi possível concluir o cadastro.';
      setErro(mensagem);
      toast(mensagem, 'erro');
      setEnviando(false);
    }
  }

  function concluir() {
    const destino = rotaDoPerfil(usuarioCriado?.perfil);
    setUsuarioCriado(null);
    navigate(destino, { replace: true });
  }

  return (
    <section className="cadastro">
      <h1>Criar Conta</h1>
      <p className="muted">*Se ONG, digite os dados da ONG</p>

      <form className="form-grid" onSubmit={enviar} noValidate>
        <label className="field full">
          <span>Selecione seu perfil</span>
          <select
            name="perfil"
            value={tipoPerfil}
            onChange={(evento) => setTipoPerfil(evento.target.value)}
          >
            <option value="DOADOR">Doador</option>
            <option value="PROTETOR">ONG/Protetor/Tutor (para anunciar animais que precisam de ajuda)</option>
          </select>
        </label>
        <label className="field">
          <span>Nome completo</span>
          <input
            name="nome"
            required
            maxLength={120}
            value={nome}
            onChange={(e) => setNome(e.target.value)}
          />
        </label>
        <label className="field">
          <span>CPF ou CNPJ</span>
          <input
            name="documento"
            maxLength={30}
            value={documento}
            onChange={(e) => setDocumento(e.target.value)}
          />
        </label>
        <label className="field">
          <span>E-mail</span>
          <input
            name="email"
            type="email"
            required
            maxLength={160}
            autoComplete="email"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
          />
        </label>
        <label className="field">
          <span>Telefone</span>
          <input
            name="telefone"
            type="tel"
            maxLength={30}
            autoComplete="tel"
            placeholder="(11) 99999-0000"
            value={telefone}
            onChange={(e) => setTelefone(e.target.value)}
          />
        </label>
        <label className="field full">
          <span>Senha (mínimo 8 caracteres)</span>
          <input
            name="senha"
            type="password"
            required
            minLength={8}
            maxLength={72}
            autoComplete="new-password"
            value={senha}
            onChange={(e) => setSenha(e.target.value)}
          />
        </label>

        <CamposEndereco valor={endereco} onChange={setEndereco} />

        {tipoPerfil === 'PROTETOR' && (
          <>
            <label className="field">
              <span>Tipo da chave PIX para receber doações</span>
              <select
                name="tipoChavePix"
                required
                value={tipoChavePix}
                onChange={(e) => setTipoChavePix(e.target.value)}
              >
                <option value="">Selecione</option>
                {TIPOS_PIX.map((tipo) => (
                  <option key={tipo} value={tipo}>{tipo}</option>
                ))}
              </select>
            </label>
            <label className="field">
              <span>Chave PIX para receber as doações</span>
              <input
                name="chavePix"
                required
                maxLength={160}
                value={chavePix}
                onChange={(e) => setChavePix(e.target.value)}
              />
            </label>
          </>
        )}

        {erro && <p className="hint full" role="alert">{erro}</p>}

        <div className="form-actions">
          <button className="btn btn-primary" type="submit" disabled={enviando}>
            {enviando ? 'Cadastrando...' : 'Criar conta'}
          </button>
          <Link className="btn btn-ghost" to="/login">Já tenho conta</Link>
        </div>
      </form>

      {usuarioCriado && (
        <Modal titulo="Cadastro realizado" onFechar={concluir}>
          <p className="muted">
            Sua conta foi criada com sucesso, <strong>{usuarioCriado.nome}</strong>! Você já está conectado(a).
          </p>
          <div className="modal-actions">
            <button className="btn btn-primary" type="button" onClick={concluir}>Continuar</button>
          </div>
        </Modal>
      )}
    </section>
  );
}
