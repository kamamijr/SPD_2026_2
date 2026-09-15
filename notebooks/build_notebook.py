"""Gera notebooks/testes.ipynb programaticamente (nbformat)."""

import nbformat as nbf

nb = nbf.v4.new_notebook()
cells = []


def md(text):
    cells.append(nbf.v4.new_markdown_cell(text))


def code(text):
    cells.append(nbf.v4.new_code_cell(text))


md(
    "# Testes interativos da camada de persistência\n"
    "\n"
    "Sistema de **Biblioteca** — este notebook cria o banco SQLite em memória, "
    "popula as entidades e exercita os relacionamentos mapeados via SQLAlchemy ORM:\n"
    "\n"
    "- `Categoria` **1:N** `Livro`\n"
    "- `Livro` **1:1** `DetalheLivro`\n"
    "- `Membro` **1:N** `Emprestimo`\n"
    "- `Livro` **N:M** `Emprestimo` (via a classe associativa `ItemEmprestimo`)\n"
)

code(
    "import sys\n"
    "sys.path.insert(0, '../src')\n"
    "\n"
    "import datetime\n"
    "from biblioteca_orm.database import criar_engine, criar_session_factory, inicializar_banco\n"
    "from biblioteca_orm.models import Categoria, Livro, DetalheLivro, Membro, Emprestimo, ItemEmprestimo\n"
    "from biblioteca_orm.repositories import (\n"
    "    CategoriaRepository, LivroRepository, DetalheLivroRepository,\n"
    "    MembroRepository, EmprestimoRepository,\n"
    ")\n"
)

md("## 1. Inicialização do banco de dados")

code(
    "engine = criar_engine('sqlite:///:memory:', echo=False)\n"
    "inicializar_banco(engine)\n"
    "Session = criar_session_factory(engine)\n"
    "session = Session()\n"
    "\n"
    "categoria_repo = CategoriaRepository(session)\n"
    "livro_repo = LivroRepository(session)\n"
    "detalhe_repo = DetalheLivroRepository(session)\n"
    "membro_repo = MembroRepository(session)\n"
    "emprestimo_repo = EmprestimoRepository(session)\n"
    "print('Banco inicializado com sucesso.')\n"
)

md("## 2. Testando o relacionamento 1:N — `Categoria` → `Livro`")

code(
    "ficcao = categoria_repo.adicionar(Categoria(nome='Ficção Científica', descricao='Robôs, espaço e futuro'))\n"
    "romance = categoria_repo.adicionar(Categoria(nome='Romance', descricao='Histórias e drama'))\n"
    "\n"
    "duna = livro_repo.adicionar(Livro(titulo='Duna', isbn='978-85-7657-954-9', ano_publicacao=1965, categoria_id=ficcao.id))\n"
    "fundacao = livro_repo.adicionar(Livro(titulo='Fundação', isbn='978-85-7657-955-6', ano_publicacao=1951, categoria_id=ficcao.id))\n"
    "dom_casmurro = livro_repo.adicionar(Livro(titulo='Dom Casmurro', isbn='978-85-359-0277-9', ano_publicacao=1899, categoria_id=romance.id))\n"
    "\n"
    "print(f'Categoria {ficcao.nome!r} possui {len(ficcao.livros)} livro(s): {[l.titulo for l in ficcao.livros]}')\n"
    "print(f'Categoria {romance.nome!r} possui {len(romance.livros)} livro(s): {[l.titulo for l in romance.livros]}')\n"
)

md("## 3. Testando o relacionamento 1:1 — `Livro` ↔ `DetalheLivro`")

code(
    "duna.detalhe = DetalheLivro(sinopse='A saga do planeta Arrakis.', num_paginas=412, editora='Aleph')\n"
    "fundacao.detalhe = DetalheLivro(sinopse='O Império Galáctico em declínio.', num_paginas=255, editora='Aleph')\n"
    "session.commit()\n"
    "\n"
    "detalhe = detalhe_repo.buscar_por_livro(duna.id)\n"
    "print(f'Detalhe de {duna.titulo!r}: {detalhe.num_paginas} páginas, editora {detalhe.editora!r}')\n"
    "print(f'Acesso inverso (detalhe.livro): {detalhe.livro.titulo!r}')\n"
)

md("## 4. Testando o relacionamento 1:N — `Membro` → `Emprestimo`")

code(
    "ana = membro_repo.adicionar(Membro(nome='Ana Silva', email='ana.silva@exemplo.com'))\n"
    "bruno = membro_repo.adicionar(Membro(nome='Bruno Costa', email='bruno.costa@exemplo.com'))\n"
    "\n"
    "emprestimo_ana = emprestimo_repo.adicionar(\n"
    "    Emprestimo(membro_id=ana.id, data_emprestimo=datetime.date(2026, 9, 1))\n"
    ")\n"
    "emprestimo_bruno = emprestimo_repo.adicionar(\n"
    "    Emprestimo(membro_id=bruno.id, data_emprestimo=datetime.date(2026, 9, 5))\n"
    ")\n"
    "\n"
    "print(f'{ana.nome} possui {len(ana.emprestimos)} empréstimo(s).')\n"
    "print(f'{bruno.nome} possui {len(bruno.emprestimos)} empréstimo(s).')\n"
)

md(
    "## 5. Testando o relacionamento N:M — `Livro` ↔ `Emprestimo` "
    "(via `ItemEmprestimo`)"
)

code(
    "# Ana pega emprestado 'Duna' e 'Fundação' no mesmo empréstimo\n"
    "emprestimo_repo.adicionar_item(\n"
    "    ItemEmprestimo(emprestimo_id=emprestimo_ana.id, livro_id=duna.id,\n"
    "                    data_devolucao_prevista=datetime.date(2026, 9, 15))\n"
    ")\n"
    "emprestimo_repo.adicionar_item(\n"
    "    ItemEmprestimo(emprestimo_id=emprestimo_ana.id, livro_id=fundacao.id,\n"
    "                    data_devolucao_prevista=datetime.date(2026, 9, 15))\n"
    ")\n"
    "\n"
    "# Bruno também pega 'Duna' emprestado (mesmo livro, empréstimo diferente)\n"
    "emprestimo_repo.adicionar_item(\n"
    "    ItemEmprestimo(emprestimo_id=emprestimo_bruno.id, livro_id=duna.id,\n"
    "                    data_devolucao_prevista=datetime.date(2026, 9, 20))\n"
    ")\n"
    "\n"
    "session.refresh(duna)\n"
    "session.refresh(emprestimo_ana)\n"
    "\n"
    "print(f'Livros do empréstimo de Ana: {[l.titulo for l in emprestimo_ana.livros]}')\n"
    "print(f'Empréstimos que envolvem o livro {duna.titulo!r}: {[e.id for e in duna.emprestimos]}')\n"
)

md("## 6. Atualização e devolução")

code(
    "emprestimo_repo.registrar_devolucao(emprestimo_bruno, datetime.date(2026, 9, 18))\n"
    "print(f'Empréstimo {emprestimo_bruno.id} devolvido em {emprestimo_bruno.data_devolucao}')\n"
    "\n"
    "duna.ano_publicacao = 1965\n"
    "livro_repo.atualizar(duna)\n"
    "print('Livro atualizado:', livro_repo.buscar_por_isbn(duna.isbn))\n"
)

md("## 7. Remoção e verificação de integridade")

code(
    "livros_romance_antes = livro_repo.listar_por_categoria(romance.id)\n"
    "print('Livros de Romance antes de remover a categoria:', [l.titulo for l in livros_romance_antes])\n"
    "\n"
    "categoria_repo.remover(romance)\n"
    "\n"
    "livros_restantes = livro_repo.listar_todos()\n"
    "print('Livros restantes no banco (cascade removeu Dom Casmurro):', [l.titulo for l in livros_restantes])\n"
)

md("## 8. Resumo geral do banco de dados")

code(
    "print('--- Categorias ---')\n"
    "for c in categoria_repo.listar_todas():\n"
    "    print(f'  {c.nome}: {[l.titulo for l in c.livros]}')\n"
    "\n"
    "print('--- Membros e seus empréstimos ---')\n"
    "for m in membro_repo.listar_todos():\n"
    "    for e in m.emprestimos:\n"
    "        print(f'  {m.nome} -> empréstimo #{e.id} -> livros: {[l.titulo for l in e.livros]} '\n"
    "              f'(devolvido em: {e.data_devolucao})')\n"
    "\n"
    "session.close()\n"
    "print('\\nTodos os testes executados com sucesso.')\n"
)

nb["cells"] = cells

with open("testes.ipynb", "w", encoding="utf-8") as f:
    nbf.write(nb, f)

print("Notebook gerado: testes.ipynb")
