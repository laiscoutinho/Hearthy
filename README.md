# Hearthy

Plataforma web de relacionamento para casais e grupos pequenos: conexão com pessoas que você já conhece, não desconhecidos.

Em desenvolvimento. Hoje existem o esqueleto do backend e a landing page.

## Documentação

- [Índice](docs/README.md)
- [Produto](docs/produto.md) · [Regras de negócio](docs/regras-de-negocio.md) · [Arquitetura](docs/arquitetura.md) · [Pendências](docs/pendencias.md)

## Rodando localmente

Requer Docker.

```bash
docker compose up --build
```

| Serviço | Endereço |
|---|---|
| Landing page | http://localhost:8081 |
| API | http://localhost:8080/v1/health |
| E-mails de teste (Mailpit) | http://localhost:8025 |

## Desenvolvimento

```bash
cd backend && ./gradlew test        # Java 21
cd frontend && npm ci && npm start  # Node 22
```
