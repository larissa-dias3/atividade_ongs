import { useEffect, useRef, useState } from 'react';
import {
  buscarCepsDaRua,
  buscarPorCep,
  filtrarPorNumero,
  limparLogradouro,
  mascaraCep,
  soDigitos
} from '../lib/cep.js';
import './CamposEndereco.css';

export default function CamposEndereco({ valor, onChange }) {
  const [sugestoes, setSugestoes] = useState([]);
  const [statusCep, setStatusCep] = useState('');
  const [statusEnd, setStatusEnd] = useState('');
  const atual = useRef(valor);
  const origemCep = useRef('manual');
  const cache = useRef({});
  atual.current = valor;

  const alterar = (parcial) => onChange({ ...atual.current, ...parcial });
  const campo = (nome) => (evento) => alterar({ [nome]: evento.target.value });

  // Se o CEP foi preenchido sozinho e deixou de valer (ex.: o número mudou), limpa o campo.
  function soltarCepAutomatico() {
    if (origemCep.current === 'auto' && soDigitos(atual.current.cep, 8).length === 8) {
      origemCep.current = 'manual';
      onChange({ ...atual.current, cep: '' });
    }
  }

  // CEP completo (8 números) -> preenche rua, cidade e UF.
  useEffect(() => {
    const cep = soDigitos(valor.cep, 8);
    if (cep.length !== 8) {
      setStatusCep('');
      return undefined;
    }

    const controle = new AbortController();
    setStatusCep('Buscando endereço pelo CEP...');
    buscarPorCep(cep, controle.signal)
      .then((dados) => {
        if (!dados) {
          setStatusCep('CEP não encontrado. Confira o número ou preencha o endereço.');
          return;
        }
        setSugestoes([]);
        setStatusCep('');
        const agora = atual.current;
        onChange({
          ...agora,
          rua: dados.rua || agora.rua,
          cidade: dados.cidade || agora.cidade,
          uf: dados.uf || agora.uf
        });
      })
      .catch((erro) => {
        if (erro.name !== 'AbortError') {
          setStatusCep('Não foi possível consultar o CEP agora. Preencha o endereço manualmente.');
        }
      });

    return () => controle.abort();
  }, [valor.cep]);

  // UF + cidade + rua (+ número) -> descobre o CEP.
  useEffect(() => {
    const uf = valor.uf.trim();
    const cidade = valor.cidade.trim();
    const rua = valor.rua.trim();
    const numero = soDigitos(valor.numero, 6);
    const cepCompleto = soDigitos(valor.cep, 8).length === 8;

    // Um CEP digitado à mão nunca é trocado pela busca.
        if ((cepCompleto && origemCep.current !== 'auto') || uf.length !== 2 || cidade.length < 3 || limparLogradouro(rua).length < 3) {
      setSugestoes([]);
      setStatusEnd('');
      return undefined;
    }

    const controle = new AbortController();
    const chave = `${uf}|${cidade}|${rua}`.toLowerCase();

    const espera = setTimeout(async () => {
      try {
        let lista = cache.current[chave];
        if (!lista) {
          setStatusEnd('Buscando CEP pelo endereço...');
          lista = await buscarCepsDaRua(uf, cidade, rua, controle.signal);
          cache.current[chave] = lista;
        }

        const candidatos = numero ? filtrarPorNumero(lista, numero) : lista;
        const ceps = [...new Set(candidatos.map((item) => item.cep))];

        if (ceps.length === 0) {
          soltarCepAutomatico();
          setSugestoes([]);
          setStatusEnd('Nenhum CEP encontrado para esse endereço. Digite o CEP manualmente.');
          return;
        }

        if (ceps.length === 1) {
          setSugestoes([]);
          setStatusEnd('');
          const novo = mascaraCep(ceps[0]);
          if (atual.current.cep !== novo) {
            origemCep.current = 'auto';
            onChange({ ...atual.current, cep: novo });
          }
          return;
        }

        soltarCepAutomatico();
        setSugestoes(candidatos);
        setStatusEnd(
          numero
            ? 'Mais de um CEP possível para esse número. Escolha o seu abaixo.'
            : 'Mais de um CEP para essa rua. Informe o número para preencher sozinho, ou escolha abaixo.'
        );
      } catch (erro) {
        if (erro.name !== 'AbortError') {
          setStatusEnd('Não foi possível buscar o CEP agora. Digite-o manualmente.');
        }
      }
    }, 700);

    return () => {
      clearTimeout(espera);
      controle.abort();
    };
  }, [valor.uf, valor.cidade, valor.rua, valor.numero, valor.cep]);

  return (
    <>
      <label className="field">
        <span>CEP</span>
        <input
          name="cep"
          inputMode="numeric"
          placeholder="00000-000"
          value={valor.cep}
          onChange={(evento) => {
            origemCep.current = 'manual';
            alterar({ cep: mascaraCep(evento.target.value) });
          }}
          autoComplete="postal-code"
        />
        <span className="field-help">Preenche rua, cidade e UF automaticamente.</span>
      </label>
      <label className="field">
        <span>Rua</span>
        <input
          name="rua"
          placeholder="Ex.: Rua das Flores"
          value={valor.rua}
          onChange={campo('rua')}
          autoComplete="address-line1"
        />
      </label>
      <label className="field">
        <span>Número</span>
        <input
          name="numero"
          placeholder="Ex.: 120"
          value={valor.numero}
          onChange={campo('numero')}
        />
      </label>
      <label className="field">
        <span>
          Complemento <small className="field-opt">(opcional)</small>
        </span>
        <input
          name="complemento"
          placeholder="Bloco, sala, referência"
          value={valor.complemento}
          onChange={campo('complemento')}
        />
      </label>
      <label className="field">
        <span>Cidade</span>
        <input
          name="cidade"
          placeholder="Ex.: São Paulo"
          value={valor.cidade}
          onChange={campo('cidade')}
          autoComplete="address-level2"
        />
      </label>
      <label className="field">
        <span>UF</span>
        <input
          name="uf"
          maxLength={2}
          placeholder="SP"
          value={valor.uf}
          onChange={(evento) =>
            alterar({ uf: evento.target.value.toUpperCase().replace(/[^A-Z]/g, '').slice(0, 2) })
          }
          autoComplete="address-level1"
        />
      </label>

      {sugestoes.length > 1 && soDigitos(valor.cep, 8).length < 8 && (
        <label className="field full">
          <span>Escolha o CEP</span>
          <select
            defaultValue=""
            onChange={(evento) => {
              origemCep.current = 'manual';
              alterar({ cep: mascaraCep(evento.target.value) });
            }}
          >
            <option value="">Selecione</option>
            {sugestoes.map((item, indice) => (
              <option key={`${item.cep}-${indice}`} value={item.cep}>
                {item.cep} — {item.rua}
                {item.complemento ? ` (${item.complemento})` : ''}
                {item.bairro ? ` · ${item.bairro}` : ''}
              </option>
            ))}
          </select>
        </label>
      )}

      <p className="cep-dica full" role="status">{statusCep || statusEnd}</p>
    </>
  );
}