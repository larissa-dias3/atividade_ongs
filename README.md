# CentralPets

Plataforma full stack de apoio a **ONGs e protetores de animais**, desenvolvida na **Residência Full Stack 5.0**. Conecta instituições e protetores independentes a doadores e padrinhos com transparência de metas, histórico de tratamento, doação de itens físicos e pagamentos integrados.

---

## Visão Geral da Arquitetura

Monorepo com duas aplicações desacopladas comunicando via **API REST JSON** protegida por **JWT**:

- **`backend/`** — Java 21, Spring Boot 4.1.2, Spring Security + JJWT, BCrypt, Spring Data JPA / Hibernate 7, **PostgreSQL 18** e integração de pagamentos com **Asaas API v3** (ou modo `simulado` local).
- **`frontend-react/`** — React 19, React Router 7, Vite 8, Oxlint e preenchimento automático de endereço via **ViaCEP** (100% integrado à API, sem dados mockados).

---

## Funcionalidades Principais

### Perfis e Acesso (RBAC + Multi-ONG)
| Perfil | Capacidades |
| --- | --- |
| **Administrador (`ADM`)** | Gestão global da plataforma, moderação de animais, visualização de todas as doações e listagem de usuários (`/api/usuarios/todos`). |
| **ONG / Protetor (`PROTETOR`)** | Cadastro público cria automaticamente uma ONG vinculada com endereço (via CEP), chave PIX, resumo e **História de vida**. Gerencia apenas seus próprios animais, fotos, itens, atualizações e doações recebidas. |
| **Doador (`USUARIO` / `PADRINHO`)** | Cadastro simplificado (sem endereço). Explora animais e **ONGs parceiras**, lê a história de vida e quantidade de animais de cada ONG, doa via **Pix** ou **Cartão** (até 12x), **apadrinha mensalmente**, doa itens físicos e gerencia sua conta em `/conta`. |

### Regras de Negócio e Experiência
- **Inativação automática por meta:** ao confirmar uma doação (via Webhook, sincronização ou checkout simulado) que faça o animal atingir 100% da meta, o anúncio passa automaticamente para `INATIVO` e exibe o selo **Meta atingida**.
- **Normalização de espécies:** espécies são normalizadas de forma canônica no backend e no frontend (ex.: `cachorros` / `cachorro` → `Cachorro`), evitando filtros duplicados.
- **Imagens em `BYTEA`:** fotos dos animais (JPEG/PNG/WebP até 2 MB) são armazenadas em tabela dedicada (`animal_fotos`) e servidas por `GET /api/animais/{id}/foto` com `Cache-Control`.
- **Pagamentos PCI-safe:** nenhum dado de cartão trafega ou é salvo no CentralPets; cobranças avulsas e assinaturas mensais são processadas no checkout hospedado do **Asaas**, com confirmação por Webhook ou botão **Atualizar**.

---

## Estrutura do Repositório

```text
atividade_ongs/
├── docker-compose.yml        # Orquestra PostgreSQL, Back-end e Front-end (Nginx)
├── .env.example              # Modelo de variáveis para o Docker Compose
├── backend/
│   ├── Dockerfile, .dockerignore, pom.xml, mvnw, mvnw.cmd
│   └── src/
│       ├── main/java/br/com/ongs/atividadeongs/
│       │   ├── config/       # CORS, seed inicial, saneamento de espécies e constraints PostgreSQL
│       │   ├── controller/   # Auth, Usuario, Ong, Animal, Doacao, Assinatura, PagamentoWebhook, Status
│       │   ├── dto/          # Contratos JSON (Java records + Bean Validation)
│       │   ├── exception/    # Respostas de erro padronizadas (400/401/403/404/409/429)
│       │   ├── models/       # Usuario, Ong, Animal, AnimalFoto, ItemAnimal, AtualizacaoAnimal, Doacao, Assinatura
│       │   ├── payment/      # PaymentGateway, AsaasPaymentGateway (RestClient) e SimuladoPaymentGateway
│       │   ├── repository/   # Spring Data JPA
│       │   ├── security/     # JWT, revogação via tokenVersion, rate limit de login e SecurityConfig
│       │   └── service/      # Regras de negócio e isolamento Multi-ONG
│       ├── main/resources/   # application.properties e application-prod.properties
│       └── test/             # Testes de integração (MockMvc + PostgreSQL)
└── frontend-react/
    ├── Dockerfile, nginx.conf.template, .dockerignore, index.html, package.json, vite.config.js
    ├── public/               # favicon e assets estáticos
    └── src/
        ├── components/       # Header, AnimalCard, PerfilOngModal, FormAnimal, DoacaoModal, ItensModal, AbaApadrinhamentos...
        ├── contexts/         # AuthContext (sessão JWT, /auth/me e logout automático em 401)
        ├── lib/              # api.js, config.js, state.js, cep.js, ids.js
        └── pages/            # Home, Login, Cadastro, Conta, Usuario, Adm, CheckoutSimulado
```

---

## Resumo da API REST

### Autenticação e Conta
| Método | Endpoint | Acesso | Descrição |
| --- | --- | --- | --- |
| `POST` | `/api/auth/registrar` | Público | Cadastro de `DOADOR` ou `PROTETOR` (cria ONG vinculada) |
| `POST` | `/api/auth/login` | Público | Autenticação com rate limit (`429` + `Retry-After`) e retorno de JWT |
| `GET` | `/api/auth/me` | Autenticado | Dados do usuário autenticado |
| `POST` | `/api/auth/logout` | Autenticado | Revoga tokens incrementando `tokenVersion` |
| `PATCH` | `/api/usuarios/me` | Autenticado | Atualiza dados da conta (endereço apenas para `PROTETOR`/`ADM`) |
| `PUT` | `/api/usuarios/me/senha` | Autenticado | Troca senha, revoga sessões antigas e retorna novo JWT |
| `GET` | `/api/usuarios/todos` | `ADM` | Lista todos os usuários |

### ONGs, Animais, Fotos, Itens e Atualizações
| Método | Endpoint | Acesso | Descrição |
| --- | --- | --- | --- |
| `GET` | `/api/ongs` e `/api/ongs/{id}` | Público | Lista ONGs ou obtém perfil com **história de vida**, `animaisAtivos` e `totalAnimais` |
| `GET` | `/api/ong` | Público | Dados da ONG padrão |
| `GET` / `PUT` | `/api/ong/minha` / `/api/ong` | `ADM`, `PROTETOR` | Consulta e edita perfil, história de vida, PIX e endereço da própria ONG |
| `GET` | `/api/animais` e `/{id}` | Público | Lista ou detalha animais com meta, progresso, `fotoUrl`, itens, atualizações e ONG |
| `GET` | `/api/animais/meus` | `ADM`, `PROTETOR` | Lista animais da própria ONG (`ADM` vê todos) |
| `POST` / `PUT` | `/api/animais` e `/{id}` | `ADM`, `PROTETOR` | Cria ou edita animal (com validação de ownership) |
| `PATCH` | `/api/animais/{id}/status` | `ADM`, `PROTETOR` | Inativa ou reativa o anúncio |
| `GET` / `POST` / `DELETE` | `/api/animais/{id}/foto` | Público (`GET`) / Gestão | Serve, envia (`multipart/form-data`) ou remove foto binária (`BYTEA`) |
| `POST` | `/api/animais/{id}/itens/doar` | Autenticado | Marca itens físicos escolhidos como `DOADO` |
| `POST` / `DELETE` | `/api/animais/{id}/atualizacoes` | `ADM`, `PROTETOR` | Publica ou remove atualizações do tratamento |

### Doações, Assinaturas e Pagamentos
| Método | Endpoint | Acesso | Descrição |
| --- | --- | --- | --- |
| `GET` | `/api/doacoes` | `ADM`, `PROTETOR` | Lista doações (escopado por ONG para `PROTETOR`) |
| `GET` | `/api/doacoes/minhas` | Autenticado | Histórico de doações do usuário logado |
| `POST` | `/api/doacoes` | Autenticado | Gera cobrança `PENDENTE` (avulsa Pix/Cartão ou assinatura mensal) e retorna `invoiceUrl` |
| `POST` | `/api/doacoes/{id}/sincronizar` | Autenticado | Consulta status da cobrança no gateway e atualiza meta/status |
| `GET` / `POST` / `DELETE` | `/api/assinaturas/minhas`, `/api/assinaturas`, `/{id}` | Autenticado | Lista, cria e cancela apadrinhamentos mensais |
| `POST` | `/api/assinaturas/{id}/sincronizar` | Autenticado | Sincroniza assinatura pendente no gateway |
| `POST` | `/api/webhooks/asaas` | Público (Token) | Processa confirmações, cancelamentos e renovações mensais validando `asaas-access-token` |
| `GET` | `/api/status` | Público | Health check da API |

---

## Como Rodar com Docker (Recomendado para o Grupo)

Não é necessário instalar Java, Node.js nem PostgreSQL — apenas o **Docker Desktop**:

```powershell
# 1. Crie seu arquivo local de variáveis (ignorado pelo Git)
copy .env.example .env

# 2. Suba PostgreSQL + Back-end + Front-end (Nginx com proxy /api)
docker compose up --build
```

- **Aplicação completa:** http://localhost:3000
- **API direta (opcional):** http://localhost:8080/api/status
- **PostgreSQL do container:** porta `55432` no host (evita conflito com PostgreSQL local)
- **Parar os containers:** `docker compose down` *(use `docker compose down -v` para zerar o banco)*
- Para ativar **Asaas Sandbox** no Docker, basta alterar `PAYMENT_PROVIDER=asaas` e preencher `ASAAS_API_KEY` no seu arquivo `.env` local.

---

## Como Rodar Localmente (Sem Docker)

### Pré-requisitos
- **JDK 21+**
- **Node.js 20+**
- **PostgreSQL** em execução com o banco criado:

```powershell
psql -U postgres -c "CREATE DATABASE atividade_ongs;"
```

### 1. Subir o Back-end (Terminal 1)
```powershell
cd backend
.\mvnw.cmd spring-boot:run
```
API disponível em **http://localhost:8080** (`http://localhost:8080/api/status`).

### 2. Subir o Front-end (Terminal 2)
```powershell
cd frontend-react
npm.cmd install
npm.cmd run dev
```
Aplicação disponível em **http://localhost:5173/**.

### Contas iniciais de desenvolvimento (`app.seed.enabled=true`)
- **Administrador (`ADM`):** `admin@ongs.com` / `admin123`
- **Padrinho (`PADRINHO`):** `carlos.andrade@email.com` / `padrinho123`
- Novos perfis de **Doador** ou **ONG/Protetor** podem ser criados diretamente em `/cadastro`.

---

## Pagamentos com Asaas Sandbox (Opcional)

Por padrão, `app.payment.provider=simulado` permite aprovar cobranças localmente sem internet. Para usar o **Asaas Sandbox** (gratuito, sem CNPJ):

1. Crie uma conta em **https://sandbox.asaas.com/** e gere uma chave de API (`$aact_hmlg_...`).
2. Crie `backend/src/main/resources/application-local.properties` (ignorado no `.gitignore` — **nunca** commite chaves):
   ```properties
   app.payment.provider=asaas
   app.payment.asaas.base-url=https://api-sandbox.asaas.com/v3
   app.payment.asaas.api-key=SUA_CHAVE_SANDBOX
   app.payment.asaas.webhook-token=SEU_TOKEN_WEBHOOK
   ```
3. Ao doar ou apadrinhar, o usuário é redirecionado à fatura oficial no Asaas (`invoiceUrl`). Para confirmar no ambiente local sem túnel (`ngrok`), aprove a cobrança no painel do Sandbox e clique em **Atualizar** no CentralPets.

---

## Testes e Build

### Back-end (integração no PostgreSQL — sem H2)
```powershell
cd backend
.\mvnw.cmd test
```
Executa os 6 testes integrados (`AuthMultiOngIntegrationTest`, `AnimalFotoItemAtualizacaoTest`, `DoacaoAssinaturaWebhookTest` e `RegrasOngMetaEspecieTest`) limpando automaticamente os registros criados.

### Front-end (lint e build)
```powershell
cd frontend-react
npm.cmd run lint
npm.cmd run build
```

---

## Produção

Ative o perfil `prod` (`SPRING_PROFILES_ACTIVE=prod`), que exige `JWT_SECRET` (≥ 48 bytes), `CORS_ALLOWED_ORIGINS`, `ASAAS_API_KEY` e `ASAAS_WEBHOOK_TOKEN`, desabilita o seed automático e aplica `spring.jpa.hibernate.ddl-auto=validate`.

No deploy em nuvem via Docker (ex.: **Railway**), configure no serviço `frontend`:
- `VITE_API_URL=/api`
- `BACKEND_URL=http://${{backend.RAILWAY_PRIVATE_DOMAIN}}:8080` *(ou URL interna/pública do backend)*

E no serviço `backend`, inclua o domínio público do frontend em `CORS_ALLOWED_ORIGINS` (ex.: `https://centralpets.up.railway.app`).
