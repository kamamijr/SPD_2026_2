"""Camada de persistência: repositórios com operações CRUD para cada entidade."""

from __future__ import annotations

from sqlalchemy import select
from sqlalchemy.orm import Session

from .models import Categoria, DetalheLivro, Emprestimo, ItemEmprestimo, Livro, Membro


class CategoriaRepository:
    def __init__(self, session: Session):
        self.session = session

    def adicionar(self, categoria: Categoria) -> Categoria:
        self.session.add(categoria)
        self.session.commit()
        return categoria

    def buscar_por_id(self, categoria_id: int) -> Categoria | None:
        return self.session.get(Categoria, categoria_id)

    def listar_todas(self) -> list[Categoria]:
        return list(self.session.scalars(select(Categoria)))

    def remover(self, categoria: Categoria) -> None:
        self.session.delete(categoria)
        self.session.commit()


class LivroRepository:
    def __init__(self, session: Session):
        self.session = session

    def adicionar(self, livro: Livro) -> Livro:
        self.session.add(livro)
        self.session.commit()
        return livro

    def buscar_por_id(self, livro_id: int) -> Livro | None:
        return self.session.get(Livro, livro_id)

    def buscar_por_isbn(self, isbn: str) -> Livro | None:
        return self.session.scalar(select(Livro).where(Livro.isbn == isbn))

    def listar_todos(self) -> list[Livro]:
        return list(self.session.scalars(select(Livro)))

    def listar_por_categoria(self, categoria_id: int) -> list[Livro]:
        return list(self.session.scalars(select(Livro).where(Livro.categoria_id == categoria_id)))

    def atualizar(self, livro: Livro) -> Livro:
        self.session.commit()
        return livro

    def remover(self, livro: Livro) -> None:
        self.session.delete(livro)
        self.session.commit()


class DetalheLivroRepository:
    def __init__(self, session: Session):
        self.session = session

    def adicionar(self, detalhe: DetalheLivro) -> DetalheLivro:
        self.session.add(detalhe)
        self.session.commit()
        return detalhe

    def buscar_por_livro(self, livro_id: int) -> DetalheLivro | None:
        return self.session.scalar(select(DetalheLivro).where(DetalheLivro.livro_id == livro_id))


class MembroRepository:
    def __init__(self, session: Session):
        self.session = session

    def adicionar(self, membro: Membro) -> Membro:
        self.session.add(membro)
        self.session.commit()
        return membro

    def buscar_por_id(self, membro_id: int) -> Membro | None:
        return self.session.get(Membro, membro_id)

    def listar_todos(self) -> list[Membro]:
        return list(self.session.scalars(select(Membro)))

    def remover(self, membro: Membro) -> None:
        self.session.delete(membro)
        self.session.commit()


class EmprestimoRepository:
    def __init__(self, session: Session):
        self.session = session

    def adicionar(self, emprestimo: Emprestimo) -> Emprestimo:
        self.session.add(emprestimo)
        self.session.commit()
        return emprestimo

    def buscar_por_id(self, emprestimo_id: int) -> Emprestimo | None:
        return self.session.get(Emprestimo, emprestimo_id)

    def listar_por_membro(self, membro_id: int) -> list[Emprestimo]:
        return list(
            self.session.scalars(select(Emprestimo).where(Emprestimo.membro_id == membro_id))
        )

    def listar_todos(self) -> list[Emprestimo]:
        return list(self.session.scalars(select(Emprestimo)))

    def adicionar_item(self, item: ItemEmprestimo) -> ItemEmprestimo:
        self.session.add(item)
        self.session.commit()
        return item

    def registrar_devolucao(self, emprestimo: Emprestimo, data_devolucao) -> Emprestimo:
        emprestimo.data_devolucao = data_devolucao
        self.session.commit()
        return emprestimo
