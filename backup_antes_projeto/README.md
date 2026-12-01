# SPD — Atividade 1: Sistema de Biblioteca

Projeto acadêmico da disciplina **Software de Persistência de Dados**, entregando os
quatro artefatos pedidos em [ativade1.txt](ativade1.txt):

1. Diagrama de classes (PlantUML)
2. Diagrama entidade-relacionamento (mapeamento ORM)
3. Camada de persistência (código-fonte)
4. Notebook Jupyter com testes interativos

## Domínio escolhido

Um sistema simplificado de **empréstimo de livros de uma biblioteca**, com as
entidades `Categoria`, `Livro`, `DetalheLivro`, `Membro`, `Emprestimo` e
`ItemEmprestimo`, cobrindo os três tipos de relacionamento exigidos:


| Relacionamento                                                                          | Entidades                                      | Tipo    |
| --------------------------------------------------------------------------------------- | ---------------------------------------------- | ------- |
| Uma categoria organiza vários livros                                                   | `Categoria` → `Livro`                         | **1:N** |
| Um livro tem exatamente uma ficha de detalhes                                           | `Livro` → `DetalheLivro`                      | **1:1** |
| Um membro realiza vários empréstimos                                                  | `Membro` → `Emprestimo`                       | 1:N     |
| Um empréstimo pode conter vários livros e um livro pode estar em vários empréstimos | `Livro` ↔ `Emprestimo` (via `ItemEmprestimo`) | **N:M** |

## 1. Diagrama de classes

Código-fonte: [diagramas/diagrama_classes.puml](diagramas/diagrama_classes.puml)

![Diagrama de Classes](diagramas/diagrama_classes.png)

## 2. Diagrama Entidade-Relacionamento (mapeamento ORM)

Código-fonte: [diagramas/diagrama_er.puml](diagramas/diagrama_er.puml)

![Diagrama ER](diagramas/diagrama_er.png)

## 3. Camada de persistência

Implementada em Python com **SQLAlchemy ORM** (SQLite como banco de exemplo):

- [src/biblioteca_orm/database.py](src/biblioteca_orm/database.py) — engine, sessão e criação do schema
- [src/biblioteca_orm/models.py](src/biblioteca_orm/models.py) — classes mapeadas em tabelas (`Categoria`, `Livro`, `DetalheLivro`, `Membro`, `Emprestimo`, `ItemEmprestimo`)
- [src/biblioteca_orm/repositories.py](src/biblioteca_orm/repositories.py) — repositórios com operações CRUD para cada entidade

## 4. Notebook Jupyter

[notebooks/testes.ipynb](notebooks/testes.ipynb) cria o banco em memória, popula as
entidades e valida cada relacionamento (1:N, 1:1 e N:M), além de testar atualização,
devolução de empréstimo e remoção em cascata. O notebook já está com as saídas
salvas; para regerá-lo:

```bash
pip install -r requirements.txt
cd notebooks
python build_notebook.py
python -m nbconvert --to notebook --execute --inplace testes.ipynb
```

## Como executar o projeto

```bash
python -m venv .venv
source .venv/bin/activate   # ou .venv\Scripts\activate no Windows
pip install -r requirements.txt
jupyter notebook notebooks/testes.ipynb
```

## Regerando os diagramas

Os arquivos `.puml` podem ser renderizados em qualquer ferramenta compatível com
PlantUML (plugin do VS Code, [plantuml.com](https://www.plantuml.com/plantuml/uml/),
ou `plantuml.jar` local com Java + Graphviz instalados).

## Autor

Atividade individual/Mikael — SPD, 2026.
