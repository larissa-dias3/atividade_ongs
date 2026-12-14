import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import * as api from '../lib/api.js';
import { useAuth } from '../contexts/AuthContext.jsx';
import { rotaDoPerfil } from '../lib/state.js';
import { canonizarEspecie, ESPECIES_PLURAL } from '../constantes.js';
import { especiesAnunciadas } from '../filtros.js';
import AnimalCard from '../components/AnimalCard.jsx';
import PerfilOngModal from '../components/PerfilOngModal.jsx';

const PASSOS_DOADOR = [
  {
    titulo: 'Escolha uma história',
    texto: 'Explore os animais aguardando ajuda, filtre por espécie e conheça a ONG responsável.'
  },
  {
    titulo: 'Contribua do seu jeito',
    texto: 'Faça uma doação avulsa via PIX ou cartão, apadrinhe mensalmente ou leve itens físicos.'
  },
  {
    titulo: 'Acompanhe o progresso',
    texto: 'Veja a barra de meta avançar em tempo real e receba atualizações do tratamento.'
  }
];

const PASSOS_ONG = [
  {
    titulo: 'Cadastre sua ONG ou atuação',
    texto: 'Crie sua conta como ONG/Protetor e compartilhe sua história de vida com os doadores.'
  },
  {
    titulo: 'Publique o pedido de ajuda',
    texto: 'Adicione foto, diagnóstico, meta financeira, necessidades e itens para entrega.'
  },
  {
    titulo: 'Preste contas com transparência',
    texto: 'Publique atualizações do tratamento; ao atingir 100% da meta, a campanha é concluída.'
  }
];

function rolarPara(id) {
  document.getElementById(id)?.scrollIntoView({ behavior: 'smooth' });
}

function IconeCoracao() {
  return (
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
      <path d="M12 20.5s-7.5-4.7-9.5-9.2C1.2 8.2 3.1 4.5 6.8 4.5c2.1 0 3.7 1.1 5.2 2.8 1.5-1.7 3.1-2.8 5.2-2.8 3.7 0 5.6 3.7 4.3 6.8-2 4.5-9.5 9.2-9.5 9.2z" />
    </svg>
  );
}

function IconeAbrigo() {
  return (
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
      <path d="M3 10.5 12 3l9 7.5" />
      <path d="M5.5 9.5V20h13V9.5" />
      <path d="M9.5 20v-5.5h5V20" />
    </svg>
  );
}

export default function Home() {
  const { estaAutenticado, perfil } = useAuth();
  const [animais, setAnimais] = useState([]);
  const [ongs, setOngs] = useState([]);
  const [filtro, setFiltro] = useState('Todos');
  const [ongAberta, setOngAberta] = useState(null);

  useEffect(() => {
    let ativo = true;
    Promise.all([
      api.listarAnimais({ status: 'ATIVO' }).catch(() => []),
      api.listarOngs().catch(() => [])
    ]).then(([listaAnimais, listaOngs]) => {
      if (!ativo) return;
      const urgentesPrimeiro = [...listaAnimais].sort(
        (a, b) => Number(Boolean(b.urgente)) - Number(Boolean(a.urgente))
      );
      setAnimais(urgentesPrimeiro);
      setOngs(listaOngs);
    });
    return () => { ativo = false; };
  }, []);

  const destinoDoador = estaAutenticado ? rotaDoPerfil(perfil) : '/login';
  const destinoPublicar = estaAutenticado ? rotaDoPerfil(perfil) : '/cadastro?perfil=PROTETOR';
  const especiesAtivas = especiesAnunciadas(animais);
  const visiveis = filtro === 'Todos'
    ? animais
    : animais.filter((a) => canonizarEspecie(a.especie) === filtro);

  return (
    <>
      <section className="hero">
        <div className="hero-content">
          <span className="hero-kicker">Apoio direto a ONGs e protetores</span>
          <h1>Ajude animais que precisam de tratamento</h1>
          <p>
            Aqui, ONGs e protetores publicam pedidos de ajuda dando voz a quem não pode pedir.
            Escolha uma história e transforme uma vida com a sua contribuição.
          </p>
          <div className="hero-acoes">
            <button className="btn btn-light" type="button" onClick={() => rolarPara('aguardando')}>
              Quero ajudar agora
            </button>
            <Link className="btn btn-outline-light" to={destinoPublicar}>
              Publicar pedido de ajuda
            </Link>
          </div>
        </div>
      </section>

      <section className="como" id="como-funciona">
        <div className="sec-head">
          <h2>Como funciona</h2>
          <p className="muted">
            Um caminho simples e transparente que conecta quem precisa de cuidado a quem deseja ajudar.
          </p>
        </div>

        <div className="como-grid">
          <article className="como-card">
            <div className="como-card-head">
              <span className="como-icone"><IconeCoracao /></span>
              <div>
                <span className="como-tag">Para quem quer ajudar</span>
                <h3>Doadores e padrinhos</h3>
              </div>
            </div>
            <ol className="como-passos">
              {PASSOS_DOADOR.map((passo, indice) => (
                <li key={passo.titulo}>
                  <span className="passo-num" aria-hidden="true">{indice + 1}</span>
                  <div>
                    <strong>{passo.titulo}</strong>
                    <p>{passo.texto}</p>
                  </div>
                </li>
              ))}
            </ol>
            <div className="como-card-foot">
              <button className="btn btn-soft btn-sm" type="button" onClick={() => rolarPara('aguardando')}>
                Explorar animais
              </button>
            </div>
          </article>

          <article className="como-card como-card-ong">
            <div className="como-card-head">
              <span className="como-icone"><IconeAbrigo /></span>
              <div>
                <span className="como-tag">Para quem resgata e cuida</span>
                <h3>ONGs e protetores</h3>
              </div>
            </div>
            <ol className="como-passos">
              {PASSOS_ONG.map((passo, indice) => (
                <li key={passo.titulo}>
                  <span className="passo-num" aria-hidden="true">{indice + 1}</span>
                  <div>
                    <strong>{passo.titulo}</strong>
                    <p>{passo.texto}</p>
                  </div>
                </li>
              ))}
            </ol>
            <div className="como-card-foot">
              <Link className="btn btn-primary btn-sm" to={destinoPublicar}>
                {estaAutenticado ? 'Acessar meu painel' : 'Cadastrar ONG ou protetor'}
              </Link>
            </div>
          </article>
        </div>
      </section>

      {animais.length > 0 && (
        <section className="aguardando" id="aguardando">
          <div className="sec-head">
            <h2>Aguardando sua ajuda</h2>
            <p className="muted">
              Casos urgentes aparecem primeiro. Filtre por espécie para encontrar quem apoiar.
            </p>
          </div>
          <div className="filtro-especies" role="group" aria-label="Filtrar animais por espécie">
            {['Todos', ...especiesAtivas].map((e) => (
              <button
                key={e}
                type="button"
                className={`chip ${filtro === e ? 'ativo' : ''}`}
                aria-pressed={filtro === e}
                onClick={() => setFiltro(e)}
              >
                {e === 'Todos' ? 'Todos' : (ESPECIES_PLURAL[e] || e)}
              </button>
            ))}
          </div>
          <div className="grid">
            {visiveis.map((animal) => (
              <AnimalCard key={animal.id} animal={animal}>
                <Link className="btn btn-primary btn-sm" to={destinoDoador}>Quero ajudar</Link>
              </AnimalCard>
            ))}
          </div>
        </section>
      )}

      {ongs.length > 0 && (
        <section className="ongs-home" id="ongs-parceiras">
          <div className="sec-head">
            <h2>ONGs e protetores parceiros</h2>
            <p className="muted">
              Conheça as instituições cadastradas, quantos animais elas cuidam e suas histórias de vida.
            </p>
          </div>
          <div className="grid">
            {ongs.map((ong) => {
              const localizacao = ong.enderecoDetalhes?.cidade
                ? [ong.enderecoDetalhes.cidade, ong.enderecoDetalhes.uf].filter(Boolean).join('/')
                : '';
              const ativosOng = Number(ong.animaisAtivos ?? 0);
              const totalOng = Number(ong.totalAnimais ?? 0);
              const resumo = ong.descricao || ong.historia || 'Conheça a história desta ONG e os animais acolhidos.';

              return (
                <article className="card ong-card" key={ong.id}>
                  <div className="ong-card-head">
                    <div>
                      <h3>{ong.nome}</h3>
                      {localizacao && <p className="muted small">{localizacao}</p>}
                    </div>
                    <span className="badge badge-ok">
                      {ativosOng} {ativosOng === 1 ? 'ativo' : 'ativos'}
                    </span>
                  </div>
                  <p className="ong-card-desc">{resumo}</p>
                  <div className="ong-stats">
                    <span>{totalOng} {totalOng === 1 ? 'animal cadastrado' : 'animais cadastrados'}</span>
                  </div>
                  <div className="card-actions">
                    <button
                      className="btn btn-soft btn-sm"
                      type="button"
                      onClick={() => setOngAberta(ong)}
                    >
                      Ver perfil e história
                    </button>
                  </div>
                </article>
              );
            })}
          </div>
        </section>
      )}

      {ongAberta && (
        <PerfilOngModal ong={ongAberta} onFechar={() => setOngAberta(null)} />
      )}
    </>
  );
}
