import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import * as api from '../lib/api.js';
import { useAuth } from '../contexts/AuthContext.jsx';
import { rotaDoPerfil } from '../lib/state.js';
import { canonizarEspecie, ESPECIES_PLURAL } from '../constantes.js';
import { especiesAnunciadas } from '../filtros.js';
import AnimalCard from '../components/AnimalCard.jsx';

function rolarPara(id) {
  document.getElementById(id)?.scrollIntoView({ behavior: 'smooth' });
}

export default function Home() {
  const { estaAutenticado, perfil } = useAuth();
  const [animais, setAnimais] = useState([]);
  const [filtro, setFiltro] = useState('Todos');

  useEffect(() => {
    let ativo = true;
    api.listarAnimais({ status: 'ATIVO' })
      .then((lista) => {
        if (!ativo) return;
        const urgentesPrimeiro = [...lista].sort(
          (a, b) => Number(Boolean(b.urgente)) - Number(Boolean(a.urgente))
        );
        setAnimais(urgentesPrimeiro);
      })
      .catch(() => {});
    return () => { ativo = false; };
  }, []);

  const destinoAcao = estaAutenticado ? rotaDoPerfil(perfil) : '/login';
  const especiesAtivas = especiesAnunciadas(animais);
  const visiveis = filtro === 'Todos'
    ? animais
    : animais.filter((a) => canonizarEspecie(a.especie) === filtro);

  return (
    <>
      <section className="hero">
        <div>
          <h1>Ajude animais que precisam de tratamento</h1>
          <p>Aqui, ONGs e tutores publicam pedidos de ajuda, dando voz a quem não pode pedir. Escolha uma história e transforme uma vida com a sua doação.</p>
          <div className="hero-acoes">
            <button className="btn btn-light" type="button" onClick={() => rolarPara('aguardando')}>Quero doar</button>
            <Link className="btn btn-outline-light" to={destinoAcao}>Publicar pedido de ajuda</Link>
          </div>
        </div>
      </section>

      <section className="como" id="como-funciona">
        <h2>Como funciona</h2>
        <div className="como-grid">
          <article className="como-card">
            <h3>Para doadores</h3>
            <ul>
              <li>Explore os casos e veja o que cada animal precisa.</li>
              <li>Doe um valor financeiro ou itens (ração, remédios, etc).</li>
              <li>Acompanhe o status do tratamento e a meta.</li>
            </ul>
          </article>
          <article className="como-card">
            <h3>Para ONGs e tutores</h3>
            <ul>
              <li>Crie sua conta e cadastre o perfil do animal.</li>
              <li>Informe a situação, a meta e os itens necessários.</li>
              <li>Publique o pedido e receba apoio direto.</li>
            </ul>
          </article>
        </div>
      </section>

      {animais.length > 0 && (
        <section className="aguardando" id="aguardando">
          <h2>Aguardando sua ajuda</h2>
          <div className="filtro-especies">
            {['Todos', ...especiesAtivas].map((e) => (
              <button
                key={e}
                type="button"
                className={`chip ${filtro === e ? 'ativo' : ''}`}
                onClick={() => setFiltro(e)}
              >
                {e === 'Todos' ? 'Todos' : (ESPECIES_PLURAL[e] || e)}
              </button>
            ))}
          </div>
          <div className="grid">
            {visiveis.map((animal) => (
              <AnimalCard key={animal.id} animal={animal}>
                <Link className="btn btn-primary btn-sm" to={destinoAcao}>Quero ajudar</Link>
              </AnimalCard>
            ))}
          </div>
        </section>
      )}
    </>
  );
}
