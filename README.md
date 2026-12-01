# Factory — Exportação de Relatórios de Vendas

Estudo do padrão de projeto **Factory** aplicado a um cenário realista: exportar relatórios de vendas em múltiplos formatos (CSV, XLSX, PDF) sem que o código cliente precise conhecer as implementações concretas de cada exportador.

## Padrão aplicado

- `Exporter` define o contrato comum a qualquer formato de exportação.
- `CsvExportador`, `XlsxExportador` e `PdfExportador` implementam esse contrato, cada um como um bean Spring.
- `ExportadorFactory` recebe `List<Exporter>` no construtor, monta um mapa `FormatoRelatorio -> Exporter` e expõe `criar(FormatoRelatorio)`.

Adicionar um novo formato não exige alterar a factory: basta criar uma nova implementação de `Exporter` anotada com `@Component`. A seleção do exportador é feita por lookup em mapa, nunca por `switch`/`if-else` (Open/Closed Principle).

Os formatos XLSX e PDF são gerados manualmente (ZIP/XML cru e objetos PDF crus, respectivamente), sem bibliotecas externas como Apache POI ou PDFBox — ver limitações conhecidas abaixo.

## Stack

- Java 21
- Spring Boot 3.3.4 (Web, Data JPA)
- H2 (banco em memória)
- JUnit 5 / Mockito

## Como executar

```bash
mvn spring-boot:run
```

A aplicação sobe em `http://localhost:8080`.

## Endpoints

### Cadastrar venda

```
POST /api/vendas
Content-Type: application/json

{
  "produto": "Caneta",
  "quantidade": 10,
  "valorUnitario": 1.50,
  "dataVenda": "2026-01-05",
  "vendedor": "Ana"
}
```

Retorna `201 Created` com a venda cadastrada.

### Exportar vendas

```
GET /api/vendas/exportar/{formato}
```

`{formato}` aceita `CSV`, `XLSX` ou `PDF`. Retorna o arquivo binário com `Content-Type` e `Content-Disposition` apropriados, gerado a partir de todas as vendas persistidas.

Formato inexistente no enum ou não suportado pela factory retorna `400`.

## Testes

```bash
mvn test
```

Cobertura atual:
- `ExportadorFactoryTest` — construção do mapa, formato duplicado, formato não registrado, imutabilidade de `formatosDisponiveis()`.
- `CsvExportadorTest`, `XlsxExportadorTest`, `PdfExportadorTest` — conteúdo gerado por cada exportador, incluindo paginação do PDF.
- `VendaExportControllerTest` — cadastro, exportação e tratamento de erros via `MockMvc`.

## Limitações conhecidas

- **XLSX**: sem formatação de célula (moeda, data real) — valores e datas são gravados como texto/número cru.
- **PDF**: layout em texto monoespaçado, sem tabela real; páginas adicionais são geradas automaticamente a cada 49 linhas de dados, mas sem controle fino de layout.
- Persistência via H2 em memória — os dados não sobrevivem a um restart da aplicação.

## Estrutura de pacotes

```
com.loyius.factory
├── controller   # endpoints REST e tratamento global de exceções
├── dto          # VendaDTO
├── entity       # VendaEntity (JPA)
├── exception    # exceções de negócio
├── exporter     # Exporter e implementações concretas (CSV/XLSX/PDF)
├── factory      # ExportadorFactory
├── model        # FormatoRelatorio
├── repository   # VendaRepository
└── service      # VendaService
```
