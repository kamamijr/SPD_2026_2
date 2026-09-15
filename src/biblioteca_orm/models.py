"""Classes de domínio mapeadas em tabelas via SQLAlchemy ORM.

Relacionamentos modelados (conforme diagramas/diagrama_classes.puml):
- Categoria (1) -> Livro (N): um-para-muitos
- Livro (1) -- DetalheLivro (1): um-para-um
- Membro (1) -> Emprestimo (N): um-para-muitos
- Livro (N) <-> Emprestimo (N): muitos-para-muitos, via a classe
  associativa ItemEmprestimo (que carrega o atributo extra
  data_devolucao_prevista).
"""

from __future__ import annotations

import datetime

from sqlalchemy import Date, ForeignKey, String, Text, UniqueConstraint
from sqlalchemy.orm import Mapped, mapped_column, relationship

from .database import Base


class Categoria(Base):
    __tablename__ = "categoria"

    id: Mapped[int] = mapped_column(primary_key=True)
    nome: Mapped[str] = mapped_column(String(120), nullable=False)
    descricao: Mapped[str | None] = mapped_column(String(255))

    livros: Mapped[list["Livro"]] = relationship(
        back_populates="categoria", cascade="all, delete-orphan"
    )

    def __repr__(self) -> str:
        return f"Categoria(id={self.id!r}, nome={self.nome!r})"


class Livro(Base):
    __tablename__ = "livro"

    id: Mapped[int] = mapped_column(primary_key=True)
    titulo: Mapped[str] = mapped_column(String(200), nullable=False)
    isbn: Mapped[str] = mapped_column(String(20), unique=True, nullable=False)
    ano_publicacao: Mapped[int | None]
    categoria_id: Mapped[int] = mapped_column(ForeignKey("categoria.id"), nullable=False)

    categoria: Mapped["Categoria"] = relationship(back_populates="livros")
    detalhe: Mapped["DetalheLivro | None"] = relationship(
        back_populates="livro", cascade="all, delete-orphan", uselist=False
    )
    itens_emprestimo: Mapped[list["ItemEmprestimo"]] = relationship(
        back_populates="livro", cascade="all, delete-orphan"
    )
    emprestimos: Mapped[list["Emprestimo"]] = relationship(
        secondary="item_emprestimo", back_populates="livros", viewonly=True
    )

    def __repr__(self) -> str:
        return f"Livro(id={self.id!r}, titulo={self.titulo!r})"


class DetalheLivro(Base):
    __tablename__ = "detalhe_livro"

    id: Mapped[int] = mapped_column(primary_key=True)
    livro_id: Mapped[int] = mapped_column(ForeignKey("livro.id"), unique=True, nullable=False)
    sinopse: Mapped[str | None] = mapped_column(Text)
    num_paginas: Mapped[int | None]
    editora: Mapped[str | None] = mapped_column(String(120))

    livro: Mapped["Livro"] = relationship(back_populates="detalhe")

    def __repr__(self) -> str:
        return f"DetalheLivro(id={self.id!r}, livro_id={self.livro_id!r})"


class Membro(Base):
    __tablename__ = "membro"

    id: Mapped[int] = mapped_column(primary_key=True)
    nome: Mapped[str] = mapped_column(String(120), nullable=False)
    email: Mapped[str] = mapped_column(String(120), unique=True, nullable=False)

    emprestimos: Mapped[list["Emprestimo"]] = relationship(
        back_populates="membro", cascade="all, delete-orphan"
    )

    def __repr__(self) -> str:
        return f"Membro(id={self.id!r}, nome={self.nome!r})"


class Emprestimo(Base):
    __tablename__ = "emprestimo"

    id: Mapped[int] = mapped_column(primary_key=True)
    membro_id: Mapped[int] = mapped_column(ForeignKey("membro.id"), nullable=False)
    data_emprestimo: Mapped[datetime.date] = mapped_column(Date, nullable=False)
    data_devolucao: Mapped[datetime.date | None] = mapped_column(Date)

    membro: Mapped["Membro"] = relationship(back_populates="emprestimos")
    itens: Mapped[list["ItemEmprestimo"]] = relationship(
        back_populates="emprestimo", cascade="all, delete-orphan"
    )
    livros: Mapped[list["Livro"]] = relationship(
        secondary="item_emprestimo", back_populates="emprestimos", viewonly=True
    )

    def __repr__(self) -> str:
        return f"Emprestimo(id={self.id!r}, membro_id={self.membro_id!r})"


class ItemEmprestimo(Base):
    """Classe associativa que resolve o N:M entre Livro e Emprestimo."""

    __tablename__ = "item_emprestimo"
    __table_args__ = (UniqueConstraint("emprestimo_id", "livro_id"),)

    emprestimo_id: Mapped[int] = mapped_column(ForeignKey("emprestimo.id"), primary_key=True)
    livro_id: Mapped[int] = mapped_column(ForeignKey("livro.id"), primary_key=True)
    data_devolucao_prevista: Mapped[datetime.date | None] = mapped_column(Date)

    emprestimo: Mapped["Emprestimo"] = relationship(back_populates="itens")
    livro: Mapped["Livro"] = relationship(back_populates="itens_emprestimo")

    def __repr__(self) -> str:
        return (
            f"ItemEmprestimo(emprestimo_id={self.emprestimo_id!r}, "
            f"livro_id={self.livro_id!r})"
        )
