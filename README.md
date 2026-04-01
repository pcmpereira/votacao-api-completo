# 🗳️ API de Votação - Cooperativa

API REST para gerenciamento de pautas e sessões de votação em assembleias, permitindo cadastro de pautas, abertura de sessões, registro de votos e apuração de resultados.

O projeto foi implementado em **Java 17 + Spring Boot 3 + MariaDB**, com persistência relacional, documentação via Swagger e cobertura do escopo principal e das **tarefas bônus** propostas no teste técnico.

---

## ✅ Escopo implementado

### Funcionalidades principais

- Cadastro de pautas
- Abertura de sessão de votação com duração configurável
- Duração padrão de 1 minuto quando não informada
- Registro de votos `SIM` / `NAO`
- Restrição de **um voto por associado por pauta**
- Apuração do resultado da votação
- Persistência dos dados em MariaDB

### Tarefas bônus implementadas

#### Bônus 1 — Integração com sistema externo

Antes de registrar o voto, a API consulta o serviço externo informado no enunciado:

```text
GET https://user-info.herokuapp.com/users/{cpf}
```

Tratamentos implementados:

- `404` do serviço externo → CPF inválido
- `ABLE_TO_VOTE` → associado apto a votar
- `UNABLE_TO_VOTE` → associado não habilitado
- timeout/falha externa → retorno `503 Service Unavailable`

#### Bônus 2 — Performance

Medidas adotadas para cenários de alto volume:

- Apuração feita com **contagem direta no banco**, sem carregar todos os votos em memória
- Índices criados na tabela de votos para consultas por pauta e tipo de voto
- Constraint única no banco para reforçar a regra de um voto por associado por pauta
- Tratamento de violação de integridade para cenários concorrentes

#### Bônus 3 — Versionamento da API

A API foi versionada via URI:

```text
/api/v1
```

Exemplo:

```text
/api/v1/pautas
```

Essa estratégia é simples, explícita e adequada para consumo por clientes mobile.

---

## 🚀 Tecnologias utilizadas

- Java 17
- Spring Boot 3.3.5
- Spring Web
- Spring Data JPA
- Bean Validation
- MariaDB
- Docker / Docker Compose
- Maven
- Swagger / OpenAPI
- JUnit 5 + Mockito

---

## 🧱 Arquitetura

A aplicação segue uma arquitetura em camadas, com separação clara de responsabilidades:

- **Controller** → exposição dos endpoints REST
- **Service** → regras de negócio e orquestração
- **Repository** → acesso a dados via JPA
- **Entity** → modelagem do domínio
- **Client** → integração com serviço externo de habilitação por CPF
- **Config / Exception Handler** → configuração e padronização de erros

### Estrutura de pacotes

```text
com.example.votacao
├── client
├── config
├── controller
├── dto
├── entity
├── exception
├── repository
└── service
```

### Princípios aplicados

- simplicidade no design
- separação de responsabilidades
- código legível e manutenível
- validação de regras de negócio na camada de serviço
- persistência relacional com integridade garantida por constraints
- tratamento padronizado de erros

---

## ⚙️ Como executar o projeto

### Pré-requisitos

- Java 17
- Maven 3.9+
- Docker Desktop

### 1. Subir o banco de dados

```bash
docker compose up -d
```

### 2. Rodar a aplicação

```bash
mvn spring-boot:run
```

### 3. Acessar a documentação da API

- Swagger UI: `http://localhost:8080/swagger-ui/index.html`
- OpenAPI JSON: `http://localhost:8080/api-docs`

---

## 🗄️ Configuração do banco

Parâmetros padrão configurados no projeto:

- Host: `localhost`
- Porta: `3306`
- Database: `votacao_db`
- Usuário: `root`
- Senha: `root`

A aplicação usa:

```properties
spring.jpa.hibernate.ddl-auto=update
```

Assim, as tabelas são criadas/atualizadas automaticamente na inicialização.

---

## 🔧 Configuração da integração externa

A URL do serviço externo foi deixada parametrizada:

```properties
external.user-info.base-url=https://user-info.herokuapp.com
external.user-info.connect-timeout=2s
external.user-info.read-timeout=3s
```

Isso facilita ajuste por ambiente e testes locais.

---

## 🔗 Endpoints

Base versionada:

```text
/api/v1
```

### 1. Criar pauta

```http
POST /api/v1/pautas
```

Body:

```json
{
  "titulo": "Aprovar orçamento 2026",
  "descricao": "Discussão financeira anual"
}
```

Resposta esperada:

```json
{
  "id": 1,
  "titulo": "Aprovar orçamento 2026",
  "descricao": "Discussão financeira anual"
}
```

---

### 2. Buscar pauta

```http
GET /api/v1/pautas/{pautaId}
```

Exemplo:

```http
GET /api/v1/pautas/1
```

---

### 3. Abrir sessão de votação

```http
POST /api/v1/pautas/{pautaId}/sessao
```

Body opcional:

```json
{
  "duracaoMinutos": 5
}
```

Se o body não for enviado, a sessão é aberta com **1 minuto**.

Resposta esperada:

```json
{
  "id": 1,
  "pautaId": 1,
  "inicio": "2026-04-01T08:00:00",
  "fim": "2026-04-01T08:05:00",
  "aberta": true
}
```

---

### 4. Consultar sessão de votação

```http
GET /api/v1/pautas/{pautaId}/sessao
```

---

### 5. Registrar voto

```http
POST /api/v1/pautas/{pautaId}/votos
```

Body:

```json
{
  "associadoId": 1001,
  "cpf": "12345678901",
  "voto": "SIM"
}
```

Regras aplicadas no momento do voto:

1. pauta deve existir
2. sessão deve estar aberta
3. associado não pode ter votado antes na mesma pauta
4. CPF deve ser validado no serviço externo
5. associado precisa estar habilitado para votar

Resposta esperada:

```json
{
  "id": 10,
  "pautaId": 1,
  "associadoId": 1001,
  "cpf": "12345678901",
  "voto": "SIM",
  "dataHora": "2026-04-01T08:01:15"
}
```

---

### 6. Consultar resultado da votação

```http
GET /api/v1/pautas/{pautaId}/resultado
```

Resposta esperada:

```json
{
  "pautaId": 1,
  "tituloPauta": "Aprovar orçamento 2026",
  "votosSim": 2,
  "votosNao": 1,
  "totalVotos": 3,
  "resultado": "SIM venceu"
}
```

---

## 🧪 Exemplos de teste com curl

### Criar pauta

```bash
curl -X POST http://localhost:8080/api/v1/pautas \
  -H "Content-Type: application/json" \
  -d '{
    "titulo": "Aprovar orçamento 2026",
    "descricao": "Discussão financeira anual"
  }'
```

### Abrir sessão

```bash
curl -X POST http://localhost:8080/api/v1/pautas/1/sessao \
  -H "Content-Type: application/json" \
  -d '{
    "duracaoMinutos": 5
  }'
```

### Registrar voto

```bash
curl -X POST http://localhost:8080/api/v1/pautas/1/votos \
  -H "Content-Type: application/json" \
  -d '{
    "associadoId": 1001,
    "cpf": "12345678901",
    "voto": "SIM"
  }'
```

### Consultar resultado

```bash
curl http://localhost:8080/api/v1/pautas/1/resultado
```

---

## 📌 Regras de negócio

- uma pauta pode ter apenas uma sessão de votação
- a sessão expira automaticamente pelo horário de término
- um associado pode votar apenas uma vez por pauta
- votos aceitos: `SIM` e `NAO`
- o voto só é aceito com sessão aberta
- o CPF do associado é validado em serviço externo antes da persistência
- o associado precisa estar habilitado para votar
- o resultado é apurado por maioria simples

---

## ⚠️ Tratamento de erros

A API possui retorno padronizado para erros.

### Exemplo de erro de validação

```json
{
  "timestamp": "2026-04-01T08:10:00",
  "status": 400,
  "error": "Bad Request",
  "message": "Erro de validação",
  "path": "/api/v1/pautas/1/votos",
  "fields": {
    "cpf": "O cpf deve conter 11 dígitos numéricos"
  }
}
```

### Principais cenários tratados

- `404 Not Found` → pauta ou sessão inexistente
- `400 Bad Request` → regra de negócio violada / CPF inválido / payload inválido
- `403 Forbidden` → associado não habilitado para votar
- `503 Service Unavailable` → falha no serviço externo de validação
- `500 Internal Server Error` → erro interno inesperado

O handler global registra stack trace para facilitar diagnóstico em ambiente local.

---

## 📊 Modelagem e persistência

### Tabelas principais

- `pautas`
- `sessoes_votacao`
- `votos`

### Garantias aplicadas

- constraint única em `votos(pauta_id, associado_id)`
- índices para consulta por pauta e por tipo de voto
- persistência em MariaDB, mantendo os dados após restart da aplicação

---

## ⚡ Estratégia de performance

Para atender ao bônus de performance sem overengineering, foram adotadas medidas objetivas:

- resultado da votação calculado via `COUNT` no banco
- índices para reduzir custo de consulta
- uso de constraint única para lidar com concorrência sem sincronização em memória
- tratamento de `DataIntegrityViolationException` para reforçar a consistência

Essa abordagem mantém a solução simples e adequada ao escopo do teste, mas já preparada para crescimento.

---

## 🧪 Testes automatizados

O projeto inclui teste unitário da camada de serviço cobrindo:

- bloqueio de voto duplicado
- registro de voto com sucesso
- cálculo do resultado da votação
- validação da chamada ao serviço de habilitação por CPF

Executar:

```bash
mvn test
```

---

## 📁 Arquivos relevantes

- `docker-compose.yml` → infraestrutura do MariaDB
- `src/main/resources/application.properties` → configuração da aplicação
- `src/main/java/.../client/UserInfoClient.java` → integração externa
- `src/main/java/.../service/AssociadoHabilitacaoService.java` → regra de habilitação de voto
- `src/main/java/.../service/VotoService.java` → orquestração do voto e apuração
- `src/main/java/.../config/GlobalExceptionHandler.java` → padronização de erros

---

## 🔮 Melhorias futuras

Embora o teste peça simplicidade, a solução pode evoluir facilmente com:

- circuit breaker / retry com Resilience4j para a integração externa
- cache para leituras de pautas e resultados
- métricas com Micrometer + Prometheus
- autenticação/autorização
- paginação de consultas administrativas
- testes de integração com Testcontainers

---

## 👨‍💻 Autor

Projeto desenvolvido como parte de avaliação técnica para vaga de desenvolvedor backend.


## Ajustes incluídos nesta versão

- Correção no `UserInfoClient` para não tentar ler o body antes de tratar `404`, evitando `FileNotFoundException` ao usar o fallback do mock.
- Mock de validação em `/mock/users/{cpf}` mantido dentro da própria aplicação.
- Resposta do mock agora é determinística para facilitar testes:
  - CPF válido terminado em dígito par => `ABLE_TO_VOTE`
  - CPF válido terminado em dígito ímpar => `UNABLE_TO_VOTE`

### Exemplos rápidos

- `52998224725` => CPF válido, termina em 5 => `UNABLE_TO_VOTE`
- `11144477735` => CPF válido, termina em 5 => `UNABLE_TO_VOTE`
- `11144477736` => inválido

Use um CPF válido com último dígito par para testar fluxo de voto autorizado.
