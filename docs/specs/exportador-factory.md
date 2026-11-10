# Spec: Factory de Exportadores de Relatório

## 1. Objetivo

A API precisa gerar relatórios de vendas em múltiplos formatos (CSV, XLSX, PDF), e esse conjunto de formatos deve crescer no futuro sem exigir que o código que decide "qual exportador usar" seja alterado a cada novo formato.

O padrão **Factory** foi escolhido porque:

- Desacopla o cliente (futuramente o `service`/`controller`) da criação concreta de cada `Exportador`. O cliente só conhece `FormatoRelatorio` e `Exportador`, nunca as classes concretas (`CsvExportador`, `XlsxExportador`, `PdfExportador`).
- Resolve a seleção por **lookup em mapa**, não por `switch`/`if-else`. Isso respeita o **Open/Closed Principle**: adicionar um novo formato significa criar uma nova implementação de `Exportador` e registrá-la como bean — a `ExportadorFactory` não precisa ser modificada.
- Aproveita a injeção de dependências do Spring: cada `Exportador` concreto é um bean, e a factory recebe `List<Exportador>` no construtor, deixando o Spring responsável por descobrir as implementações.

## 2. Componentes

### 2.1 `FormatoRelatorio` (enum)
- **Pacote**: `com.loyius.factory.model`
- **Responsabilidade**: representar os formatos de exportação suportados pela aplicação.
- **Assinatura pública**:
  ```java
  public enum FormatoRelatorio {
      CSV,
      XLSX,
      PDF
  }
  ```

### 2.2 `Exportador` (interface)
- **Pacote**: `com.loyius.factory.exportador`
- **Responsabilidade**: contrato que toda implementação concreta de exportação de relatório deve cumprir. Cada implementação concreta (futura) é um bean Spring que se autorregistra na factory.
- **Assinatura pública**:
  ```java
  public interface Exportador {
      FormatoRelatorio formato();
      byte[] exportar(List<VendaDTO> vendas);
      String contentType();
      String extensao();
  }
  ```
  - `formato()`: identifica qual `FormatoRelatorio` esta implementação atende — é a chave usada pela factory para montar o mapa.
  - `exportar(List<VendaDTO>)`: gera o conteúdo binário do relatório a partir da lista de vendas.
  - `contentType()`: MIME type a ser usado na resposta HTTP (ex.: `text/csv`, `application/pdf`).
  - `extensao()`: extensão do arquivo gerado (ex.: `csv`, `xlsx`, `pdf`), usada para nomear o arquivo de download.

### 2.3 `VendaDTO` (record)
- **Pacote**: `com.loyius.factory.dto`
- **Responsabilidade**: representar uma venda para fins de exportação, desacoplado da entidade de persistência.
- **Criado apenas se ainda não existir** um DTO equivalente no pacote `dto`.
- **Assinatura pública**:
  ```java
  public record VendaDTO(
          String produto,
          int quantidade,
          BigDecimal valorUnitario,
          LocalDate dataVenda,
          String vendedor
  ) {}
  ```

### 2.4 `FormatoNaoSuportadoException`
- **Pacote**: `com.loyius.factory.exception`
- **Responsabilidade**: sinalizar que foi solicitado um `FormatoRelatorio` para o qual não existe `Exportador` registrado.
- **Assinatura pública**:
  ```java
  public class FormatoNaoSuportadoException extends RuntimeException {
      public FormatoNaoSuportadoException(FormatoRelatorio formato) { ... }
  }
  ```
  - `RuntimeException` (não checked), pois representa um erro de requisição/configuração que será tratado por um handler HTTP em etapa futura (fora de escopo aqui).

### 2.5 `ExportadorFactory`
- **Pacote**: `com.loyius.factory.factory`
- **Responsabilidade**: dado um `FormatoRelatorio`, devolver a implementação de `Exportador` correspondente, sem conhecer as classes concretas.
- **Assinatura pública**:
  ```java
  @Component
  public class ExportadorFactory {
      public ExportadorFactory(List<Exportador> exportadores) { ... }

      public Exportador criar(FormatoRelatorio formato) { ... }

      public Set<FormatoRelatorio> formatosDisponiveis() { ... }
  }
  ```
  - Javadoc curto explicando que novos formatos não exigem alteração da factory (ver seção 6).

## 3. Comportamento da factory

1. **Construção do mapa**: o construtor recebe `List<Exportador> exportadores` (injeção automática de todos os beans que implementam `Exportador`) e monta um `EnumMap<FormatoRelatorio, Exportador>`, usando `exportador.formato()` como chave.
2. **Formato duplicado**: se dois exportadores injetados retornarem o mesmo `formato()`, o construtor lança `IllegalStateException` — é um erro de configuração da aplicação (bean duplicado), não um erro de requisição do usuário, então falha rápido na inicialização.
3. **`criar(FormatoRelatorio formato)`**:
   - Se `formato` está no mapa → retorna o `Exportador` correspondente.
   - Se não está → lança `FormatoNaoSuportadoException(formato)`.
4. **`formatosDisponiveis()`**: retorna as chaves do mapa como um `Set<FormatoRelatorio>` **imutável** (ex.: `Collections.unmodifiableSet` ou `Set.copyOf`), para que quem chamar não possa alterar o estado interno da factory.
5. **Nenhum `switch`/`if-else`** é usado para decidir qual implementação retornar — a seleção é puramente um `Map.get`.

## 4. Diagrama (Mermaid)

```mermaid
classDiagram
    class FormatoRelatorio {
        <<enumeration>>
        CSV
        XLSX
        PDF
    }

    class Exportador {
        <<interface>>
        +formato() FormatoRelatorio
        +exportar(List~VendaDTO~) byte[]
        +contentType() String
        +extensao() String
    }

    class ExportadorFactory {
        -Map~FormatoRelatorio, Exportador~ exportadoresPorFormato
        +ExportadorFactory(List~Exportador~)
        +criar(FormatoRelatorio) Exportador
        +formatosDisponiveis() Set~FormatoRelatorio~
    }

    class FormatoNaoSuportadoException {
        +FormatoNaoSuportadoException(FormatoRelatorio)
    }

    class CsvExportador {
        <<future>>
    }
    class XlsxExportador {
        <<future>>
    }
    class PdfExportador {
        <<future>>
    }

    Exportador <|.. CsvExportador
    Exportador <|.. XlsxExportador
    Exportador <|.. PdfExportador
    ExportadorFactory o-- "many" Exportador : injeta via construtor
    ExportadorFactory ..> FormatoNaoSuportadoException : lança
    ExportadorFactory ..> FormatoRelatorio : usa como chave
```

## 5. Casos de teste planejados (`ExportadorFactoryTest`)

Testes com exportadores falsos (fakes/stubs implementando `Exportador`), sem subir contexto Spring.

| # | Caso | Entrada | Resultado esperado |
|---|------|---------|---------------------|
| 1 | Criar exportador registrado | Factory construída com fakes `[FakeCsv(formato=CSV), FakePdf(formato=PDF)]`; chamar `criar(CSV)` | Retorna a instância `FakeCsv` |
| 2 | Formato não registrado | Factory construída com `[FakeCsv(formato=CSV)]`; chamar `criar(XLSX)` | Lança `FormatoNaoSuportadoException` |
| 3 | Formatos duplicados na construção | Construir factory com `[FakeCsv(formato=CSV), FakeCsvDuplicado(formato=CSV)]` | Lança `IllegalStateException` no construtor |
| 4 | `formatosDisponiveis()` retorna os formatos corretos | Factory construída com `[FakeCsv(formato=CSV), FakePdf(formato=PDF)]`; chamar `formatosDisponiveis()` | Retorna `Set.of(CSV, PDF)` |
| 5 | `formatosDisponiveis()` é imutável | Chamar `formatosDisponiveis()` e tentar `add`/`remove` no set retornado | Lança `UnsupportedOperationException` |
| 6 | Lista vazia de exportadores | Factory construída com `List.of()` | `formatosDisponiveis()` retorna conjunto vazio; `criar(qualquer)` lança `FormatoNaoSuportadoException` |

## 6. Como adicionar um novo formato (Open/Closed)

1. Criar uma nova classe em `com.loyius.factory.exportador` (ex.: `JsonExportador`) implementando `Exportador`, retornando `FormatoRelatorio.JSON` (requer adicionar o valor ao enum) em `formato()`.
2. Anotar a classe com `@Component` (ou equivalente) para que o Spring a registre como bean.
3. Não é necessário alterar `ExportadorFactory` — ela descobre o novo bean automaticamente via `List<Exportador>` injetado e passa a responder por `FormatoRelatorio.JSON`.

## 7. Fora de escopo

- Implementações concretas de `Exportador` (`CsvExportador`, `XlsxExportador`, `PdfExportador`).
- `Controller` e `Service` que usam a `ExportadorFactory`.
- `Repository`/`Entity` de vendas.
- Qualquer tratamento HTTP de `FormatoNaoSuportadoException` (ex.: `@ExceptionHandler`/`@ControllerAdvice`).
- Alterações em `pom.xml` (dependências).

## 8. Dúvidas / decisões em aberto

- Nenhuma decisão em aberto até o momento. Caso a entidade/DTO `VendaDTO` já exista com um formato diferente do proposto aqui, isso deve ser alinhado antes da Fase 2 (o spec assume que ainda não existe).
