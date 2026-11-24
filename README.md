# DDA Stock — API (estoqueapi)

API REST do sistema de controle de estoque de pastilhas industriais da DDA Metalúrgica.
Spring Boot 3.3 · Java 17 · PostgreSQL · Spring Security com JWT.

O frontend (React) fica no repositório **DDA-Stock**.

## Como rodar

1. Copie `.env.example` para `.env` e preencha as variáveis (veja a tabela abaixo).
2. Suba o banco:
   ```bash
   docker compose up -d
   ```
3. Rode a API a partir da raiz do projeto (o `application.properties` importa o `.env` dessa pasta; variáveis
   definidas no ambiente têm prioridade sobre o `.env`):
   ```bash
   ./mvnw spring-boot:run
   ```
   Ou use o perfil `local` (`SPRING_PROFILES_ACTIVE=local`) com um `src/main/resources/application-local.properties`
   (fora do Git) contendo os valores de desenvolvimento.
4. Documentação interativa: <http://localhost:8080/swagger-ui/index.html>

### Primeiro acesso

Na primeira inicialização é criado um administrador com `ADMIN_EMAIL` / `ADMIN_PASSWORD` (só se ele ainda não existir;
a senha de um admin existente nunca é sobrescrita). Os demais usuários entram por **convite** gerado pelo admin.

### Dados de demonstração

Com o banco **vazio**, `SEED_DEMO_DATA=true` cria fabricantes, fornecedores, 10 pastilhas e cerca de 60 dias de
movimentações (com alertas e compras), útil para apresentar os relatórios. Definindo também `SEED_DEMO_PASSWORD`, são
criados `gestor@dda.local` (gestor) e `operador@dda.local` (operador) com essa senha.

### Testes

```bash
./mvnw test
```

Os testes usam o perfil `test` com banco H2 em memória, então não precisam do PostgreSQL. Incluem as regras de estoque
(status, alertas, reposição, motivo × tipo), a cadeia de segurança (401/403, cookie, CSRF, CORS) e testes de API ponta a
ponta em `src/test/.../api/` (aplicação inteira + requisições HTTP reais): CRUDs de pastilhas, fornecedores e fabricantes,
fluxo completo da compra (criar → aprovar → receber → entrada no estoque), respostas 400/404/409/422, idempotência,
versionamento e a documentação OpenAPI gerada.

## Variáveis de ambiente

| Variável | Obrigatória | Descrição |
|---|---|---|
| `DB_PASSWORD` | sim | Senha do PostgreSQL (também usada pelo `docker-compose.yml`) |
| `DB_URL` / `DB_USERNAME` | não | Padrão `jdbc:postgresql://localhost:5432/metalurgica_db` / `root` |
| `JWT_SECRET` | sim | Segredo do JWT, **mínimo de 32 caracteres** (ex.: `openssl rand -base64 48`) |
| `JWT_EXPIRATION_HOURS` | não | Validade da sessão (padrão 24) |
| `ADMIN_EMAIL` / `ADMIN_PASSWORD` | não | Primeiro administrador |
| `FRONTEND_URL` | não | Endereço do frontend (padrão `http://localhost:5173`); usado nos links de convite e de redefinição de senha |
| `CORS_ALLOWED_ORIGINS` | não | Origens liberadas, separadas por vírgula (padrão: `FRONTEND_URL`) |
| `COOKIE_SECURE` | não | `true` (padrão) exige HTTPS; use `false` em desenvolvimento local |
| `COOKIE_SAME_SITE` | não | `Strict` (padrão). Use `None` só se front e API estiverem em domínios diferentes |
| `APP_TIMEZONE` | não | Fuso das datas (padrão `America/Sao_Paulo`) |
| `SEED_DEMO_DATA` / `SEED_DEMO_PASSWORD` | não | Dados de demonstração (ver acima) |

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
