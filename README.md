# API do DDA Stock (estoqueapi)

API REST do sistema de controle de estoque de pastilhas industriais da DDA Metalúrgica, feita com Spring Boot 3.3,
Java 17, PostgreSQL e Spring Security com JWT.

O frontend (React) fica no repositório **DDA-Stock**.

## Como rodar

O caminho mais simples é o Docker, que sobe o banco e a API juntos. Assim não é preciso ter Java nem PostgreSQL
instalados.

### Com Docker

Precisa só do [Docker Desktop](https://www.docker.com/products/docker-desktop/) aberto.

```bash
git clone https://github.com/LuccaPasqua/dda-metalurgica-estoqueapi.git
cd dda-metalurgica-estoqueapi
docker compose up --build
```

Na primeira vez leva alguns minutos, porque o Docker baixa as imagens e as dependências do Maven. A API está pronta
quando o log mostra `Started EstoqueapiApplication`.

| O quê | Endereço |
|---|---|
| API | <http://localhost:8080/api/v1> |
| Swagger (documentação interativa) | <http://localhost:8080/swagger-ui/index.html> |
| PostgreSQL | `localhost:5432`, base `metalurgica_db`, usuário `root`, senha `root` |

Para parar, use `Ctrl+C`. Para deixar rodando em segundo plano, acrescente `-d` (`docker compose up -d --build`),
acompanhe o log com `docker compose logs -f api` e pare com `docker compose stop`.

### Pelo Maven ou pela IDE

Para desenvolver, rode só o banco no Docker e a API na sua máquina. Precisa do JDK 17 (ou 21).

```bash
docker compose up -d db-estoque
./mvnw spring-boot:run
```

No Windows, use `mvnw.cmd spring-boot:run`. No IntelliJ ou no VS Code, rode a classe `EstoqueapiApplication`. Não é
preciso configurar perfil nem variável de ambiente.

A API do Docker e a do Maven usam a mesma porta (8080), então rode uma de cada vez. Se a do Docker estiver no ar, pare
com `docker compose stop api`.

### Logins

Na primeira execução, a API cria estes usuários:

| Perfil | E-mail | Senha |
|---|---|---|
| Admin | `admin@email.com` | `123456` |
| Gestor | `gestor@dda.local` | `123456` |
| Operador | `operador@dda.local` | `123456` |

O gestor e o operador fazem parte dos dados de demonstração. Se o admin já existir, a senha dele não é trocada. Os
outros usuários entram por **convite**, gerado pelo admin na tela de usuários.

### Dados de demonstração

Na primeira vez que a API sobe com o banco vazio, ela cria fabricantes, fornecedores, 10 pastilhas e cerca de 60 dias
de movimentações, com alertas e compras, além do gestor e do operador da tabela acima. Se o banco já tiver pastilhas,
nada é criado. Para começar com o banco vazio, defina `SEED_DEMO_DATA=false` antes da primeira execução.

Para apagar tudo e começar de novo, rode `docker compose down -v` (apaga o volume do banco) e suba outra vez.

### Com o frontend

Com a API no ar, rode o frontend (repositório **DDA-Stock**) com `npm install` e `npm run dev` e acesse
<http://localhost:5173>. O Vite repassa as chamadas `/api` para a API na porta 8080, e o navegador enxerga o front e a
API na mesma origem.

## Por que o application-local.properties está no Git

O arquivo `src/main/resources/application-local.properties` está no repositório de propósito. Ele guarda as senhas e o
segredo do JWT usados para rodar o projeto na máquina de cada um. Num sistema real, esse arquivo ficaria fora do Git,
porque qualquer pessoa com acesso ao código passaria a conhecer os segredos. Como este é um projeto da faculdade,
decidimos versionar o arquivo para que a equipe e os professores consigam rodar a API sem configurar nada.

Quando nenhum perfil é informado, a API usa esse perfil (`local`). Para trocar um valor sem editar o arquivo, defina a
variável de ambiente de mesmo nome (tabela abaixo) ou copie o `.env.example` para `.env` e tire o `#` da linha.

Em produção, rode com `SPRING_PROFILES_ACTIVE=prod`. Com isso o perfil local fica desligado, `DB_PASSWORD` e
`JWT_SECRET` passam a ser obrigatórias, o cookie volta a exigir HTTPS e os dados de demonstração não são criados.

## Problemas comuns

- **Porta 8080 ocupada** (`Port 8080 was already in use` ou `port is already allocated`): outro programa está usando a
  porta. No Mac ou no Linux, `lsof -nP -iTCP:8080 -sTCP:LISTEN` mostra qual é; no Windows, use
  `netstat -ano | findstr :8080`. Se não der para parar esse programa, suba a API em outra porta: com Docker, coloque
  `API_PORT=8081` num arquivo `.env` na raiz; pelo Maven, use `SERVER_PORT=8081`. No frontend, aponte o Vite para a
  nova porta com `VITE_API_PROXY_TARGET=http://localhost:8081` no `.env` do DDA-Stock.
- **Porta 5432 ocupada:** já existe um PostgreSQL instalado na máquina. Pare esse serviço ou troque o número da
  esquerda em `"5432:5432"` no `docker-compose.yml` (pelo Maven, ajuste também o `DB_URL`).
- **`password authentication failed for user "root"`:** o volume do banco foi criado antes com outra senha, e o
  PostgreSQL só lê a senha quando cria o volume. Rode `docker compose down -v` para apagar o volume (os dados vão
  junto) e suba de novo.
- **Banco criado por uma versão antiga da API:** o Hibernate acrescenta as tabelas e colunas novas, mas os registros
  antigos ficam sem os valores que elas esperam, e editar esses registros pode dar erro. Se o banco é de antes da
  integração com o frontend, recrie com `docker compose down -v`.

## Variáveis de ambiente

Nenhuma é obrigatória para rodar na sua máquina. A última coluna mostra o valor usado quando a variável não existe.

| Variável | Para que serve | Valor sem configurar (perfil local) |
|---|---|---|
| `DB_URL` | Endereço do PostgreSQL | `jdbc:postgresql://localhost:5432/metalurgica_db` |
| `DB_USERNAME` / `DB_PASSWORD` | Usuário e senha do banco. O `docker-compose.yml` usa a mesma senha | `root` / `root` |
| `JWT_SECRET` | Segredo que assina a sessão, com no mínimo 32 caracteres (ex.: `openssl rand -base64 48`) | o do perfil local |
| `JWT_EXPIRATION_HOURS` | Validade da sessão, em horas | `24` |
| `ADMIN_EMAIL` / `ADMIN_PASSWORD` | Primeiro administrador, criado só se ainda não existir | `admin@email.com` / `123456` |
| `FRONTEND_URL` | Endereço do frontend, usado nos links de convite e de nova senha | `http://localhost:5173` |
| `CORS_ALLOWED_ORIGINS` | Origens liberadas no CORS, separadas por vírgula | o `FRONTEND_URL` |
| `COOKIE_SECURE` | `true` faz o cookie da sessão exigir HTTPS | `false` (em produção, `true`) |
| `COOKIE_SAME_SITE` | Use `None` só se o front e a API ficarem em domínios diferentes | `Strict` |
| `SEED_DEMO_DATA` / `SEED_DEMO_PASSWORD` | Dados de demonstração e a senha do gestor e do operador de exemplo | `true` / `123456` |
| `APP_TIMEZONE` | Fuso das datas. Só vale como variável de ambiente, o `.env` não muda o fuso | `America/Sao_Paulo` |
| `SHOW_SQL` | Mostra o SQL no log | `true` (no Docker, `false`) |
| `SERVER_PORT` | Porta da API quando ela roda pelo Maven | `8080` |
| `API_PORT` | Porta da API no seu computador quando ela roda pelo Docker | `8080` |

## Testes

```bash
./mvnw test
```

Os testes usam o perfil `test`, com banco H2 em memória, então não precisam do PostgreSQL nem do Docker. Eles cobrem as
regras de estoque (situação, alertas, reposição e motivo × tipo) e a cadeia de segurança (401/403, cookie, CSRF e
CORS). Em `src/test/.../api/` ficam os testes de ponta a ponta, que sobem a aplicação inteira e fazem requisições HTTP
reais: cadastros, o fluxo completo da compra (criar, aprovar, receber e lançar a entrada no estoque), as respostas
400/404/409/422, a idempotência, o versionamento e a documentação OpenAPI.

## Autenticação e segurança

- **Navegador:** `POST /api/v1/auth/login` grava o JWT num cookie `dda_session` **HttpOnly** (o JavaScript não consegue
  ler o token, o que protege contra roubo por XSS), `SameSite=Strict` e `Secure` em produção. `GET /api/v1/auth/me`
  devolve o usuário da sessão e `POST /api/v1/auth/logout` encerra.
- **Integrações (Swagger, ERP):** `POST /api/v1/auth/token` devolve o token no corpo; envie no header
  `Authorization: Bearer <token>`. No Swagger, use esse endpoint e clique em *Authorize*.
- **CSRF:** requisições que alteram dados e usam o cookie precisam do cabeçalho `X-Requested-With: XMLHttpRequest`
  (o frontend envia sempre). Somado ao `SameSite=Strict` e ao CORS restrito, impede que outro site dispare ações
  em nome do usuário.
- **CORS:** liberado só para as origens configuradas, com credenciais.
- **Força bruta:** 5 senhas erradas para o mesmo e-mail/IP bloqueiam o login por 15 minutos (HTTP 429).
- **Sessões:** trocar ou redefinir a senha invalida as sessões abertas em outros dispositivos; usuário desativado
  perde o acesso na hora.
- **Erros:** sempre em JSON no formato `{ timestamp, status, error, message, path }` (401 = entrar de novo,
  403 = sem permissão, 404/405/415 nunca viram 500).

## Permissões

| Ação | Operador | Gestor | Admin |
|---|:-:|:-:|:-:|
| Dashboard, consultar pastilhas, fabricantes, fornecedores e compras | ✓ | ✓ | ✓ |
| Registrar entradas e saídas, solicitar compras | ✓ | ✓ | ✓ |
| Cadastrar, editar e excluir pastilhas, fabricantes e fornecedores | | ✓ | ✓ |
| Aprovar, receber e cancelar compras | | ✓ | ✓ |
| Alertas, notificações, relatórios, auditoria e exportação CSV | | ✓ | ✓ |
| Usuários: listar, desativar/reativar e gerar link de nova senha de operadores | | ✓ | ✓ |
| Convites e gestão de gestores | | | ✓ |

## Regras de estoque

- O saldo (`currentQuantity`) só muda por movimentações; a soma das movimentações serve de auditoria
  (`GET /api/v1/movements/audit`). Saídas simultâneas são protegidas por lock otimista.
- Motivo × tipo: **Compra** só em entradas; **Consumo na produção** e **Perda** só em saídas; **Ajuste de inventário**
  nos dois. A entrada de uma compra é gerada pelo recebimento da requisição (não manualmente).
- **Situação do estoque:** crítico quando o saldo está no mínimo ou abaixo (gera alerta e notifica gestores/admins);
  atenção quando está até 20% acima do mínimo; mínimo zero = item não monitorado.
- **Sugestão de reposição:** `máx(0, 2 × mínimo − saldo − quantidade já pedida)`, com o fornecedor preferencial da
  pastilha (ou o da última entrada).
- **Compras:** pendente → aprovada → recebida (gera a entrada no estoque); pendentes e aprovadas podem ser canceladas.

## Endpoints principais

Todas as rotas ficam sob **`/api/v1`** (versionamento na URL, aplicado num lugar só em `ApiVersionConfig`).

| Recurso | Endpoints |
|---|---|
| Autenticação | `POST /api/v1/auth/login`, `POST /api/v1/auth/token`, `POST /api/v1/auth/logout`, `GET /api/v1/auth/me`, `PATCH /api/v1/auth/change-password`, `GET /api/v1/auth/invite/validate`, `POST /api/v1/auth/invite/accept`, `GET /api/v1/auth/password-reset/validate`, `POST /api/v1/auth/password-reset` |
| Painel | `GET /api/v1/dashboard` |
| Pastilhas | `GET/POST /api/v1/products?page=&size=`, `GET /api/v1/products/search?q=&code=&name=&page=&size=`, `GET/PUT/DELETE /api/v1/products/{id}` |
| Fabricantes | `GET/POST /api/v1/manufacturers`, `GET/PUT/DELETE /api/v1/manufacturers/{id}` |
| Fornecedores | `GET/POST /api/v1/suppliers`, `GET/PUT/DELETE /api/v1/suppliers/{id}` |
| Movimentações | `POST /api/v1/movements`, `GET /api/v1/movements?productId=&q=&type=&motive=&from=&to=&page=&size=`, `GET /api/v1/movements/{id}`, `GET /api/v1/movements/export`, `GET /api/v1/movements/audit` |
| Compras | `GET /api/v1/purchase-requests?status=`, `GET /api/v1/purchase-requests/{id}`, `POST /api/v1/purchase-requests`, `POST /api/v1/purchase-requests/batch`, `PATCH /api/v1/purchase-requests/{id}/approve`, `/receive`, `/cancel` |
| Alertas | `GET /api/v1/alerts`, `GET /api/v1/alerts/active`, `GET /api/v1/alerts/count-active` |
| Notificações | `GET /api/v1/notifications`, `GET /api/v1/notifications/unread-count`, `PATCH /api/v1/notifications/{id}/read`, `PATCH /api/v1/notifications/read-all` |
| Relatórios | `GET /api/v1/reports/consumption?from=&to=`, `GET /api/v1/reports/replenishment` e as versões `/export` em CSV |
| Usuários | `GET /api/v1/users?q=&page=&size=`, `PATCH /api/v1/users/{id}/deactivate`, `/reactivate`, `POST /api/v1/users/{id}/password-reset` |
| Convites | `GET/POST /api/v1/invites`, `GET /api/v1/invites/{id}`, `PATCH /api/v1/invites/{id}/revoke` |

### Códigos de status

| Código | Quando |
|---|---|
| 200 / 204 | Consulta ou ação concluída (204 quando não há corpo) |
| 201 | Recurso criado; o cabeçalho `Location` aponta para ele |
| 400 | Dados inválidos (Bean Validation, JSON malformado, parâmetro com tipo errado, `Idempotency-Key` mal formada) |
| 401 / 403 | Sem sessão válida / perfil sem permissão |
| 404 | Recurso ou rota inexistente |
| 409 | Conflito com o estado dos dados: regra de negócio (ex.: aprovar compra que não está pendente, saída maior que o saldo), registro duplicado ou em uso, alteração simultânea |
| 422 | `Idempotency-Key` reaproveitada com outro corpo ou em outro endpoint |
| 429 | Login bloqueado por excesso de tentativas (`Retry-After`) |

Todo erro sai no formato `StandardError`: `{ "timestamp", "status", "error", "message", "path" }`.

### Idempotência

`POST /movements`, `POST /purchase-requests` e `POST /purchase-requests/batch` aceitam o cabeçalho
`Idempotency-Key` (ex.: um UUID por operação). Reenviar a mesma chave (clique duplo, nova tentativa após falha de rede)
devolve a resposta original com `Idempotent-Replayed: true`, sem repetir a operação. A chave vale por usuário e expira
em 24 h; se a operação falhar, nada é gravado e a mesma chave pode ser usada de novo. O frontend envia a chave sempre.

Listas paginadas seguem o formato `{ "content": [...], "page": { "size", "number", "totalElements", "totalPages" } }`.
Os CSV usam `;`, vírgula decimal e BOM UTF-8 (abrem direto no Excel).

## Produção

Rode com `SPRING_PROFILES_ACTIVE=prod` e defina pelo menos `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET` (um
segredo novo, diferente do que está no Git) e `FRONTEND_URL`.

O cookie `SameSite=Strict` exige que front e API estejam no **mesmo site**. O jeito mais simples é servir o build do
frontend e a API atrás do mesmo domínio, por exemplo com nginx:

```nginx
server {
    listen 443 ssl;
    server_name estoque.ddametalurgica.com.br;

    root /var/www/dda-stock;            # conteúdo do dist/ do frontend
    location / { try_files $uri /index.html; }

    location /api/ {
        proxy_pass http://localhost:8080;
        proxy_set_header Host $host;
        proxy_set_header X-Forwarded-For $remote_addr;
    }
}
```

Com HTTPS mantenha `COOKIE_SECURE=true`. Se front e API ficarem em domínios diferentes, use `COOKIE_SAME_SITE=None`,
`COOKIE_SECURE=true` e inclua a origem do front em `CORS_ALLOWED_ORIGINS`.
