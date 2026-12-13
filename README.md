# CentralPets — Sistema de Apoio às ONGs e Protetores de Animais

Projeto desenvolvido em grupo na **Residência Full Stack 5.0**. A plataforma conecta ONGs, abrigos e protetores independentes a doadores e padrinhos, permitindo divulgar animais, receber doações financeiras (Pix, cartão de crédito e apadrinhamento mensal), gerenciar itens físicos necessários e publicar atualizações do tratamento.

O repositório é um monorepo com dois projetos independentes conectados via API REST JSON com autenticação JWT:

- **`backend/`** — API REST com Java 21, Spring Boot 4.1.2, Spring Security + JWT, Spring Data JPA, PostgreSQL e integração com **Asaas Sandbox** (ou modo simulado local).
- **`frontend-react/`** — SPA em React 19, Vite 8 e React Router 7 (sem dados mockados).

---

## Perfis e Fluxos

| Perfil | O que pode fazer |
| --- | --- |
| **Administrador (`ADM`)** | Acesso administrativo global: modera animais, visualiza todas as doações, consulta usuários (`/api/usuarios/todos`) e gerencia a ONG padrão. |
| **ONG / Protetor (`PROTETOR`)** | Criado pelo cadastro público selecionando *"ONG/Protetor/Tutor"*. Cria automaticamente sua própria ONG (Multi-ONG), cadastra e edita apenas seus animais (com foto binária `BYTEA`, gênero, urgência, itens físicos e atualizações do tratamento), inativa/reativa anúncios e consulta apenas as doações recebidas pela sua ONG. |
| **Doador (`USUARIO` / `PADRINHO`)** | Explora animais (filtros por nome, espécie, urgência, data e ONG/Tutor), doa itens físicos, realiza doações avulsas via **Pix** ou **Cartão de crédito** (até 12x), apadrinha animais com **assinatura mensal** no cartão (com cancelamento a qualquer momento) e gerencia os próprios dados/senha em `/conta`. |

---

## Tecnologias

| Camada | Stack |
| --- | --- |
| **Back-end** | Java 21, Spring Boot 4.1.2, Spring Security + JJWT 0.12.6, BCrypt (força 12), Spring Data JPA / Hibernate 7, Bean Validation, Spring `RestClient` |
| **Banco de dados** | PostgreSQL 18 (`BYTEA` em tabela dedicada `animal_fotos` para imagens) |
| **Pagamentos** | **Asaas API v3** (Checkout Hospedado `invoiceUrl` + Webhook `/api/webhooks/asaas` + sincronização sob demanda) e modo `simulado` local |
| **Front-end** | React 19.3, React Router 7, Vite 8, Oxlint, integração ViaCEP |

---

## Estrutura do Projeto

```text
atividade_ongs/
├── backend/
│   ├── pom.xml, mvnw, mvnw.cmd
│   └── src/
│       ├── main/java/br/com/ongs/atividadeongs/
│       │   ├── config/       # CORS, seed inicial e sincronização de constraints PostgreSQL
│       │   ├── controller/   # Auth, Usuario, Ong, Animal, Doacao, Assinatura, PagamentoWebhook, Status
│       │   ├── dto/          # Contratos de entrada/saída (Java records + Bean Validation)
│       │   ├── exception/    # Tratamento global padronizado (400/401/403/404/409/429)
│       │   ├── models/       # Usuario, Ong, Animal, AnimalFoto, ItemAnimal, AtualizacaoAnimal, Doacao, Assinatura
│       │   ├── payment/      # PaymentGateway, AsaasPaymentGateway (RestClient) e SimuladoPaymentGateway
│       │   ├── repository/   # Spring Data JPA
│       │   ├── security/     # JWT, revogação por tokenVersion, rate limit de login e SecurityConfig
│       │   └── service/      # Regras de negócio e isolamento Multi-ONG
│       ├── main/resources/   # application.properties e application-prod.properties
│       └── test/             # Testes de integração (MockMvc + PostgreSQL)
└── frontend-react/
    ├── index.html, package.json, vite.config.js
    ├── public/               # favicon e foto da tela de login
    └── src/
        ├── components/       # Header, AnimalCard, FormAnimal, DoacaoModal, ItensModal, AbaApadrinhamentos, CamposEndereco...
        ├── contexts/         # AuthContext (sessão JWT, validação /auth/me e auto-logout em 401)
        ├── lib/              # api.js, config.js, state.js, cep.js, ids.js
        └── pages/            # Home, Login, Cadastro, Conta, Usuario, Adm, CheckoutSimulado
```

---

## Principais Endpoints da API

### Autenticação e Conta
| Método | Endpoint | Acesso | Descrição |
| --- | --- | --- | --- |
| `POST` | `/api/auth/registrar` | Público | Cadastro de `DOADOR` (`USUARIO`) ou `PROTETOR` (cria `Ong` vinculada) |
| `POST` | `/api/auth/login` | Público | Login com rate limit (`429` + `Retry-After`) e retorno de JWT |
| `GET` | `/api/auth/me` | Autenticado | Dados do usuário autenticado |
| `POST` | `/api/auth/logout` | Autenticado | Revoga tokens incrementando `tokenVersion` |
| `PATCH` | `/api/usuarios/me` | Autenticado | Atualiza nome, telefone, CPF/CNPJ e endereço |
| `PUT` | `/api/usuarios/me/senha` | Autenticado | Altera senha, revoga sessões antigas e retorna novo JWT |
| `GET` | `/api/usuarios/todos` | `ADM` | Lista todos os usuários da plataforma |

### ONGs, Animais, Fotos, Itens e Atualizações
| Método | Endpoint | Acesso | Descrição |
| --- | --- | --- | --- |
| `GET` | `/api/ong` | Público | Dados da ONG padrão |
| `GET` / `PUT` | `/api/ong/minha` / `/api/ong` | `ADM`, `PROTETOR` | Consulta e atualiza a ONG do responsável logado |
| `GET` | `/api/animais` e `/{id}` | Público | Lista animais com progresso da meta, `fotoUrl`, itens, atualizações e dados da ONG |
| `GET` | `/api/animais/meus` | `ADM`, `PROTETOR` | Lista animais da própria ONG (`ADM` vê todos) |
| `POST` / `PUT` | `/api/animais` e `/{id}` | `ADM`, `PROTETOR` | Cria ou edita animal (com validação de ownership) |
| `PATCH` | `/api/animais/{id}/status` | `ADM`, `PROTETOR` | Inativa ou reativa o anúncio (permitido antes ou depois da meta) |
| `GET` | `/api/animais/{id}/foto` | Público | Serve foto binária (`BYTEA`) com `Content-Type` e `Cache-Control` |
| `POST` / `DELETE` | `/api/animais/{id}/foto` | `ADM`, `PROTETOR` | Upload `multipart/form-data` (JPEG/PNG/WebP até 2 MB) ou remoção |
| `POST` | `/api/animais/{id}/itens/doar` | Autenticado | Marca itens físicos escolhidos como `DOADO` |
| `POST` / `DELETE` | `/api/animais/{id}/atualizacoes` | `ADM`, `PROTETOR` | Publica ou remove atualizações do tratamento |

### Doações, Assinaturas e Pagamentos
| Método | Endpoint | Acesso | Descrição |
| --- | --- | --- | --- |
| `GET` | `/api/doacoes` | `ADM`, `PROTETOR` | Lista doações (escopado por ONG para `PROTETOR`) |
| `GET` | `/api/doacoes/minhas` | Autenticado | Histórico de doações do usuário logado |
| `POST` | `/api/doacoes` | Autenticado | Cria cobrança `PENDENTE` (avulsa Pix/Cartão ou assinatura mensal) e retorna `invoiceUrl` |
| `POST` | `/api/doacoes/{id}/sincronizar` | Autenticado | Consulta o status atual da cobrança no gateway (Asaas) e atualiza |
| `GET` / `POST` / `DELETE` | `/api/assinaturas/minhas`, `/api/assinaturas`, `/{id}` | Autenticado | Lista, cria e cancela assinaturas mensais (interrompendo cobranças no Asaas) |
| `POST` | `/api/webhooks/asaas` | Público (Token) | Recebe confirmação/cancelamento/renovação do Asaas validando `asaas-access-token` |

---

## Como Rodar Localmente

### Pré-requisitos
- **JDK 21+**
- **Node.js 20+**
- **PostgreSQL** em execução com o banco criado:

```powershell
psql -U postgres -c "CREATE DATABASE atividade_ongs;"
```

### 1. Back-end (Terminal 1)
```powershell
cd backend
.\mvnw.cmd spring-boot:run
```
A API sobe em **http://localhost:8080** (`Invoke-RestMethod http://localhost:8080/api/status`).

### 2. Front-end React (Terminal 2)
```powershell
cd frontend-react
npm.cmd install
npm.cmd run dev
```
A aplicação sobe em **http://localhost:5173/**.

### Contas de demonstração (seed local)
Quando `app.seed.enabled=true` (padrão de desenvolvimento), o `DataInitializer` cria automaticamente:
- **Administrador (`ADM`):** `admin@ongs.com` / `admin123`
- **Padrinho (`PADRINHO`):** `carlos.andrade@email.com` / `padrinho123`
- Novas contas de **Doador** ou **ONG/Protetor** podem ser criadas direto em `/cadastro`.

---

## Configurando Pagamentos com Asaas Sandbox

Por padrão, `app.payment.provider` usa `simulado` (tela interna de aprovação com 1 clique para uso offline e testes).

Para ativar pagamentos reais em homologação (**Asaas Sandbox** — gratuito e sem CNPJ):

1. Crie uma conta em **https://sandbox.asaas.com/** e gere uma **Chave de API** (`$aact_hmlg_...`).
2. Crie o arquivo **`backend/src/main/resources/application-local.properties`** (já listado no `.gitignore` — **nunca** commite sua chave):
   ```properties
   app.payment.provider=asaas
   app.payment.asaas.base-url=https://api-sandbox.asaas.com/v3
   app.payment.asaas.api-key=SUA_CHAVE_SANDBOX_AQUI
   app.payment.asaas.webhook-token=seu-token-secreto-do-webhook
   ```
   *(Alternativamente, defina as variáveis de ambiente `PAYMENT_PROVIDER=asaas`, `ASAAS_API_KEY` e `ASAAS_WEBHOOK_TOKEN`.)*
3. Ao doar ou apadrinhar, o CentralPets gera a fatura oficial no Asaas (`invoiceUrl`) sem nunca coletar dados de cartão no React (PCI-safe).
4. Para confirmar uma cobrança no Sandbox:
   - Aprove a cobrança no painel **https://sandbox.asaas.com/** (*Cobranças → Confirmar recebimento*) ou pague na fatura com um cartão de teste do Asaas;
   - A confirmação atualiza automaticamente via Webhook (`POST /api/webhooks/asaas` usando `ngrok`/túnel) **ou** sob demanda clicando em **"Já paguei • Atualizar status"** no CentralPets.

---

## Testes Automatizados e Build

### Back-end (integração real no PostgreSQL)
Os testes usam o perfil `test` (`src/test/resources/application-test.properties`) conectado ao PostgreSQL local (`ddl-auto=update`, registros isolados e limpos automaticamente ao final de cada teste):

```powershell
cd backend
.\mvnw.cmd test
```

### Front-end (lint e build de produção)
```powershell
cd frontend-react
npm.cmd run lint
npm.cmd run build
```

---

## Produção

Em produção, ative o perfil `prod` (`SPRING_PROFILES_ACTIVE=prod`), que exige `JWT_SECRET` forte (>= 48 bytes), `CORS_ALLOWED_ORIGINS` explícito, `ASAAS_API_KEY` e `ASAAS_WEBHOOK_TOKEN`, desativa o seed de demonstração e usa `spring.jpa.hibernate.ddl-auto=validate`.
