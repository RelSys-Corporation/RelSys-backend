# relotronica

Configure envirnoment:
* **PEPPER_CODE**
* **JWT_ISSUER**
* **DATASOURCE_JDBC_URL**
* **DATASOURCE_USERNAME**
* **DATASOURCE_PASSWORD**

Create keys

## RBAC (authorities)

As permissões seguem o formato `METODO-ENTIDADE`, sempre em maiúsculas (ex.: `POST-PRODUCT`, `GET_ID-ROLE`):

| Método | Uso |
|---|---|
| `GET` | listagem/consulta de coleção |
| `GET_ID` | consulta por identificador |
| `POST` | criação |
| `PUT` | atualização/alteração de estado |

- `ENTIDADE` corresponde a um valor de `AUTH.PERMISSIONS_ENTITIES.NAME`, criado na migração `V1__schema_creation.sql`.
- As constantes ficam em `com.domain.auth.permissions.Authorities`; toda anotação `@RolesAllowed` deve referenciar uma constante de lá.
- Ao adicionar ou renomear uma authority, atualize `Authorities` **e** a migração.
- O `IdentityAugmentor` materializa as authorities da requisição a partir de `AUTH.PERMISSIONS`.

> **Atenção:** a `V1__schema_creation.sql` foi reescrita (catálogo de permissões e unificação de origens de documentos). Bancos criados com versões anteriores precisam ser recriados (`DROP DATABASE` ou `DROP SCHEMA ... CASCADE`), pois o checksum do Flyway muda e os novos seeds não são reaplicados automaticamente (`flyway repair` não reaplica seeds).

## Origem de Documentos (`SYSTEM.DOCUMENT_ORIGIN` + `SYSTEM.ORIGIN_POLICY`)

As origens de movimentações de estoque e títulos financeiros foram unificadas no schema `SYSTEM`, substituindo as antigas tabelas `STOCK.STOCK_MOVEMENT_ORIGIN` e `FINANCIAL.FINANCIAL_TITLE_ORIGIN`:

- **`SYSTEM.ORIGIN_POLICY`**: define políticas explícitas por código (`CODE`), indicando se a origem gera financeiro (`GENERATES_FINANCIAL`) e/ou estoque (`GENERATES_STOCK`).
  - Seed inicial:
    - `SALE`: `GENERATES_FINANCIAL = TRUE`, `GENERATES_STOCK = TRUE`
    - `PURCHASE_RECEIPT`: `GENERATES_FINANCIAL = FALSE`, `GENERATES_STOCK = TRUE`
- **`SYSTEM.DOCUMENT_ORIGIN`**: instância de origem escopada por empresa (`COMPANY_ID`) e associada a uma política (`ORIGIN_POLICY_ID`), sem `DOCUMENT_ID` polimórfico.
- **Vínculo nos documentos e efeitos**: `COMMERCIAL.SALE`, `COMMERCIAL.PRODUCT_BATCH`, `STOCK.STOCK_MOVEMENT` e `FINANCIAL.FINANCIAL_TITLE` possuem `DOCUMENT_ORIGIN_ID NOT NULL` com FK composta `(DOCUMENT_ORIGIN_ID, COMPANY_ID) -> SYSTEM.DOCUMENT_ORIGIN (ID, COMPANY_ID)`. Todas as parcelas de um `FINANCIAL.FINANCIAL_TITLE_BATCH` compartilham a mesma `DOCUMENT_ORIGIN`.

This project uses Quarkus, the Supersonic Subatomic Java Framework.

If you want to learn more about Quarkus, please visit its website: <https://quarkus.io/>.

## Running the application in dev mode

You can run your application in dev mode that enables live coding using:

```shell script
./mvnw quarkus:dev
```

> **_NOTE:_**  Quarkus now ships with a Dev UI, which is available in dev mode only at <http://localhost:8080/q/dev/>.

## Packaging and running the application

The application can be packaged using:

```shell script
./mvnw package
```

It produces the `quarkus-run.jar` file in the `target/quarkus-app/` directory.
Be aware that it’s not an _über-jar_ as the dependencies are copied into the `target/quarkus-app/lib/` directory.

The application is now runnable using `java -jar target/quarkus-app/quarkus-run.jar`.

If you want to build an _über-jar_, execute the following command:

```shell script
./mvnw package -Dquarkus.package.jar.type=uber-jar
```

The application, packaged as an _über-jar_, is now runnable using `java -jar target/*-runner.jar`.

## Creating a native executable

You can create a native executable using:

```shell script
./mvnw package -Dnative
```

Or, if you don't have GraalVM installed, you can run the native executable build in a container using:

```shell script
./mvnw package -Dnative -Dquarkus.native.container-build=true
```

You can then execute your native executable with: `./target/relotronica-1.0.0-SNAPSHOT-runner`

If you want to learn more about building native executables, please consult <https://quarkus.io/guides/maven-tooling>.

## Related Guides

- REST resources for Hibernate ORM with Panache ([guide](https://quarkus.io/guides/rest-data-panache)): Generate Jakarta REST resources for your Hibernate Panache entities and repositories
- Flyway ([guide](https://quarkus.io/guides/flyway)): Handle your database schema migrations
- Hibernate Validator ([guide](https://quarkus.io/guides/validation)): Bean validation using Hibernate Validator and Jakarta Validation annotations
- REST Jackson ([guide](https://quarkus.io/guides/rest#json-serialisation)): Jackson serialization support for Quarkus REST. This extension is not compatible with the quarkus-resteasy extension, or any of the extensions that depend on it
- JDBC Driver - PostgreSQL ([guide](https://quarkus.io/guides/datasource)): Connect to the PostgreSQL database via JDBC

## Provided Code

### REST Data with Panache

Generating Jakarta REST resources with Panache

[Related guide section...](https://quarkus.io/guides/rest-data-panache)


### REST

Easily start your REST Web Services

[Related guide section...](https://quarkus.io/guides/getting-started-reactive#reactive-jax-rs-resources)
