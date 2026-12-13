import { useState } from 'react';
import { Link, Navigate, useNavigate, useSearchParams } from 'react-router-dom';
import CamposEndereco from '../components/CamposEndereco.jsx';
import Modal from '../components/Modal.jsx';
import { useToast } from '../components/Toast.jsx';
import { useAuth } from '../contexts/AuthContext.jsx';
import { rotaDoPerfil } from '../lib/state.js';

const TIPOS_PIX = ['CPF/CNPJ', 'E-mail', 'Telefone', 'Chave aleatória'];

export default function Cadastro() {
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const toast = useToast();
  const { estaAutenticado, perfil, carregando, registrar } = useAuth();
  const perfilInicial = searchParams.get('perfil') === 'PROTETOR' ? 'PROTETOR' : 'DOADOR';
  const [tipoPerfil, setTipoPerfil] = useState(perfilInicial);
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
        endereco: tipoPerfil === 'PROTETOR' ? endereco : null,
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

  const ehProtetor = tipoPerfil === 'PROTETOR';

  return (
    <section className="cadastro">
      <h1>Criar conta</h1>
      <p className="muted">
        {ehProtetor
          ? 'Cadastre os dados da sua ONG ou atuação como protetor para publicar animais que precisam de ajuda.'
          : 'Crie sua conta de doador em poucos segundos para doar, apadrinhar animais e acompanhar suas contribuições.'}
      </p>

      <form className="form-grid" onSubmit={enviar} noValidate>
        <label className="field full">
          <span>Como você deseja participar?</span>
          <select
            name="perfil"
            value={tipoPerfil}
            onChange={(evento) => setTipoPerfil(evento.target.value)}
          >
            <option value="DOADOR">Doador — quero apoiar animais com doações, apadrinhamento ou itens</option>
            <option value="PROTETOR">ONG / Protetor — quero anunciar animais que precisam de ajuda</option>
          </select>
        </label>
        <label className="field">
          <span>{ehProtetor ? 'Nome da ONG ou protetor' : 'Nome completo'}</span>
          <input
            name="nome"
            required
            maxLength={120}
            placeholder={ehProtetor ? 'Ex.: Patas Felizes' : 'Seu nome'}
            value={nome}
            onChange={(e) => setNome(e.target.value)}
          />
        </label>
        <label className="field">
          <span>
            {ehProtetor ? 'CNPJ ou CPF' : 'CPF'}{' '}
            <small className="field-opt">(opcional)</small>
          </span>
          <input
            name="documento"
            maxLength={30}
            placeholder={ehProtetor ? '00.000.000/0001-00' : '000.000.000-00'}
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
            placeholder="seu@email.com"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
          />
        </label>
        <label className="field">
          <span>
            {ehProtetor ? 'Telefone de contato' : 'Telefone'}{' '}
            <small className="field-opt">(opcional)</small>
          </span>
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
          <span>Senha</span>
          <input
            name="senha"
            type="password"
            required
            minLength={8}
            maxLength={72}
            autoComplete="new-password"
            placeholder="Mínimo de 8 caracteres"
            value={senha}
            onChange={(e) => setSenha(e.target.value)}
          />
        </label>

        {ehProtetor && (
          <>
            <div className="form-section-head full">
              <h2>Endereço da ONG / Protetor</h2>
              <p className="muted small">Ajuda os doadores a localizar sua instituição e entregar itens físicos.</p>
            </div>

            <CamposEndereco valor={endereco} onChange={setEndereco} />

            <div className="form-section-head full">
              <h2>Dados para receber doações</h2>
            </div>

            <label className="field">
              <span>Tipo da chave PIX</span>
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
              <span>Chave PIX</span>
              <input
                name="chavePix"
                required
                maxLength={160}
                placeholder="Informe sua chave PIX"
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
