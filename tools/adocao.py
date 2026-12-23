# -*- coding: utf-8 -*-
"""Termo de Adoção (dar um dragão a outro jogador): ícone, modelo e receita. Chamado pelos geradores do projeto, como fim.py."""
from arte import nova

ITEM = 'adoption_papers'


def contrato():
    return ['item/' + ITEM]


def dados(write):
    import receitas as r
    r.shapeless(write, ITEM, ['minecraft:paper', 'minecraft:ink_sac', {'tag': 'forge:nuggets/gold'}, 'minecraft:string'], ITEM)


def modelos(g):
    g.item_simples(ITEM)


def gerar_todos(gravar):
    # pergaminho enrolado nas pontas, com a pata do dragão e o lacre dourado
    linhas = ['................', '..dbbbbbbbbbbd..', '..daaaaaaaaaad..', '...cbbbbbbbbc...', '...cbeebbeebc...', '...cbebbbbebc...', '...cbbebbebbc...', '...cbbbeebbbc...',
              '...cbbeeeebbc...', '...cbbbeebbbc...', '...cbbbbbbbbc...', '...cbffbbbggc...', '...cbbbbbghhg...', '..dbbbbbbghhgd..', '..daaaaaaaggad..', '................']
    cores = {'a': '#B08D57', 'b': '#EAD9AE', 'c': '#CDB47E', 'd': '#8A6A3C', 'e': '#6E3B2A', 'f': '#5A4A36', 'g': '#C98A1C', 'h': '#FFD75E'}
    img = nova(16, 16)
    for y, l in enumerate(linhas):
        for x, ch in enumerate(l):
            if ch in cores:
                img.set(x, y, [int(cores[ch][i:i + 2], 16) for i in (1, 3, 5)] + [255])
    gravar(img, 'item/' + ITEM)
