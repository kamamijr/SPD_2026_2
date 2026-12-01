"""Configuração da engine e da sessão do SQLAlchemy."""

from sqlalchemy import create_engine
from sqlalchemy.orm import DeclarativeBase, sessionmaker


class Base(DeclarativeBase):
    pass


def criar_engine(url_banco: str = "sqlite:///biblioteca.db", echo: bool = False):
    return create_engine(url_banco, echo=echo)


def criar_session_factory(engine):
    return sessionmaker(bind=engine, expire_on_commit=False)


def inicializar_banco(engine):
    """Cria todas as tabelas mapeadas a partir dos models."""
    Base.metadata.create_all(engine)


def derrubar_banco(engine):
    """Remove todas as tabelas mapeadas (utilizado em testes)."""
    Base.metadata.drop_all(engine)
