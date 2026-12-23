"""Arte do kit de esmeralda (pixel art desenhada por código).

Estilo da referência (armadura e ferramentas de cristal): cristais verdes facetados com contorno escuro, aresta
clara do lado da luz (em cima, à esquerda) e um brilho; cabos escuros com faixas vermelhas e pomo de gema.

- item/emerald_nugget                    três cristaizinhos (16x16)
- block/emerald_pile                     pilha de pepitas (recolor da pilha de ouro do Ice and Fire)
- item/emerald_sword|pickaxe|axe|shovel|hoe  ferramentas de cristal (32x32)
- item/emerald_bow, emerald_bow_pulling_0..2 arco de cristal (32x32)
- item/emerald_helmet|chestplate|leggings|boots  ícones da armadura: os de diamante do jogo, em verde
- models/armor/emerald_layer_1|2         armadura no corpo: a de diamante do jogo, em verde

Chamado por gerar_texturas.py (função gerar_todos).
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import arte  # noqa: E402
import pngio  # noqa: E402
from arte import nova, clamp, lerp, lerp_cor, tex_iaf, mapear, Ruido, Degrade  # noqa: E402

EM = Degrade([(0.0, (6, 62, 32)), (0.2, (12, 108, 50)), (0.4, (22, 156, 70)), (0.6, (36, 204, 92)),
              (0.8, (92, 244, 140)), (1.0, (206, 255, 222))])
CONTORNO = (5, 30, 18)
OURO = Degrade([(0.0, (70, 44, 12)), (0.35, (150, 104, 30)), (0.7, (222, 178, 72)), (1.0, (255, 240, 168))])
COURO = [(34, 26, 26), (52, 40, 38), (70, 56, 50)]
VERMELHO = [(110, 18, 24), (168, 36, 38), (214, 72, 60)]


def _px(img, x, y, cor, a=255):
    if 0 <= x < img.w and 0 <= y < img.h:
        img.px[y * img.w + x] = [cor[0], cor[1], cor[2], a]


def _dentro(pts, x, y):
    ok = False
    n = len(pts)
    for i in range(n):
        x1, y1 = pts[i]
        x2, y2 = pts[(i + 1) % n]
        if (y1 > y) != (y2 > y):
            xc = x1 + (y - y1) * (x2 - x1) / (y2 - y1)
            if xc > x:
                ok = not ok
    return ok


def _mascara(pts, w, h):
    m = set()
    xs = [p[0] for p in pts]
    ys = [p[1] for p in pts]
    for y in range(max(0, int(min(ys)) - 1), min(h, int(max(ys)) + 2)):
        for x in range(max(0, int(min(xs)) - 1), min(w, int(max(xs)) + 2)):
            if _dentro(pts, x + 0.5, y + 0.5):
                m.add((x, y))
    return m


def cristal(img, pts, eixo=None, brilho=0.0, faiscas=True, pal=EM, contorno=CONTORNO):
    """Cristal facetado: o eixo (base → ponta) divide duas faces; a face virada para a luz (cima-esquerda) é mais
    clara, a ponta clareia, a aresta do eixo recebe um filete claro e as bordas, contorno escuro."""
    m = _mascara(pts, img.w, img.h)
    if not m:
        return m
    if eixo is None:
        cx = sum(p[0] for p in pts) / len(pts)
        cy = sum(p[1] for p in pts) / len(pts)
        tip = max(pts, key=lambda p: (p[0] - cx) ** 2 + (p[1] - cy) ** 2)
        base = (2 * cx - tip[0], 2 * cy - tip[1])
        eixo = (base, tip)
    (ax, ay), (bx, by) = eixo
    dx, dy = bx - ax, by - ay
    L = math.hypot(dx, dy) or 1.0
    ux, uy = dx / L, dy / L
    nx, ny = -uy, ux  # normal à esquerda do eixo
    luz = (-0.7071, -0.7071)
    lado_claro = 1 if nx * luz[0] + ny * luz[1] > 0 else -1
    for (x, y) in m:
        px_, py_ = x + 0.5 - ax, y + 0.5 - ay
        t = clamp((px_ * ux + py_ * uy) / L)
        s = px_ * nx + py_ * ny
        lado = 1 if s >= 0 else -1
        v = 0.42 + 0.2 * t + brilho
        v += 0.16 if lado == lado_claro else -0.12
        if abs(s) < 0.7 and lado == lado_claro:
            v += 0.2
        img.px[y * img.w + x] = list(pal(v)) + [255]
    for (x, y) in m:
        viz = [(x - 1, y), (x + 1, y), (x, y - 1), (x, y + 1)]
        if any(v not in m for v in viz):
            # borda virada para a luz fica um pouco mais clara que o contorno
            if (x - 1, y) not in m or (x, y - 1) not in m:
                c = lerp_cor(contorno, pal(0.3), 0.35)
            else:
                c = contorno
            img.px[y * img.w + x] = list(c) + [255]
    if faiscas:
        # brilho perto da ponta, na face clara
        fx = ax + dx * 0.72 + nx * lado_claro * 0.9
        fy = ay + dy * 0.72 + ny * lado_claro * 0.9
        if (int(fx), int(fy)) in m:
            _px(img, int(fx), int(fy), pal(1.0))
    return m


def linha_grossa(img, a, b, larg, cor_fn):
    """Linha de a até b com largura larg; cor_fn(t, s) dá a cor (t ao longo, s através)."""
    (ax, ay), (bx, by) = a, b
    dx, dy = bx - ax, by - ay
    L = math.hypot(dx, dy) or 1.0
    ux, uy = dx / L, dy / L
    for y in range(img.h):
        for x in range(img.w):
            px_, py_ = x + 0.5 - ax, y + 0.5 - ay
            t = px_ * ux + py_ * uy
            s = -px_ * uy + py_ * ux
            if -0.5 <= t <= L + 0.5 and abs(s) <= larg / 2:
                c = cor_fn(t / L, s / (larg / 2))
                if c is not None:
                    _px(img, x, y, c)


def cabo(img, a, b, larg=2.6, faixas=3.2):
    """Cabo escuro de couro com faixas vermelhas enroladas."""
    L = math.hypot(b[0] - a[0], b[1] - a[1])

    def cor(t, s):
        d = t * L
        borda = abs(s) > 0.75
        if (d % faixas) < 1.2:
            c = VERMELHO[2] if s < -0.2 else VERMELHO[1] if s < 0.4 else VERMELHO[0]
        else:
            c = COURO[2] if s < -0.3 else COURO[1] if s < 0.4 else COURO[0]
        return lerp_cor(c, (12, 8, 8), 0.5) if borda else c
    linha_grossa(img, a, b, larg, cor)


def gema(img, cx, cy, r=1.6):
    pts = [(cx, cy - r), (cx + r, cy), (cx, cy + r), (cx - r, cy)]
    cristal(img, pts, ((cx + r * 0.6, cy + r * 0.6), (cx - r * 0.6, cy - r * 0.6)), brilho=0.1, faiscas=False)


# ============================================================================ itens pequenos

def pepita():
    img = nova(16, 16)
    cristal(img, [(5, 13), (3.5, 8), (5.5, 4), (7.5, 8), (7, 13)], ((5.5, 13), (5.5, 4)))
    cristal(img, [(8, 14), (7, 9), (10, 3), (12.5, 9), (11.5, 14)], ((10, 14), (10, 3)), brilho=0.06)
    cristal(img, [(11, 14), (11.5, 11), (14, 8), (15, 11), (14, 14)], ((12.5, 14), (14.2, 8)))
    return img


def pilha():
    src = tex_iaf('block/goldpile')
    deg = Degrade([(0.0, (6, 40, 24)), (0.3, (16, 96, 52)), (0.6, (40, 168, 90)), (0.85, (120, 230, 160)),
                   (1.0, (220, 255, 232))])
    return mapear(src, deg, gama=0.9)


# ============================================================================ ferramentas (32x32)

def espada():
    img = nova(32, 32)
    cabo(img, (3.5, 28.5), (10, 22), 2.8)
    gema(img, 3, 29, 1.8)
    # guarda: dois cristais em cruz com o cabo
    cristal(img, [(10, 19), (6.5, 17.5), (5, 14.5), (9.5, 17), (13, 20)], ((11, 20), (5, 14.5)))
    cristal(img, [(12, 21), (14.5, 25.5), (17.5, 27), (15, 22.5), (13, 19)], ((12, 20), (17.5, 27)))
    # lâmina: cristal comprido com lascas nas bordas
    cristal(img, [(11, 22), (9.5, 19.5), (24, 5), (29.5, 2.5), (27, 8), (12.5, 22.5)], ((10.5, 21.5), (29.5, 2.5)), brilho=0.04)
    cristal(img, [(17, 13), (16, 9.5), (19.5, 11)], None, brilho=0.08)
    cristal(img, [(22, 15), (25.5, 15.5), (22.5, 12)], None, brilho=-0.04)
    gema(img, 11.2, 20.8, 1.7)
    return img


def picareta():
    img = nova(32, 32)
    cabo(img, (4, 28), (21, 11), 2.8)
    gema(img, 3.5, 28.5, 1.8)
    # cabeça: dois braços de cristal em arco
    cristal(img, [(18, 9), (13, 5), (6, 4.5), (11, 3), (17, 4.5), (22, 8)], ((20, 9), (6, 4.5)), brilho=0.02)
    cristal(img, [(23, 14), (27, 19), (27.5, 26), (29, 21), (27.5, 15), (24, 10)], ((23, 12), (27.5, 26)), brilho=-0.02)
    cristal(img, [(18, 10), (21, 6), (26, 6), (26, 11), (22, 14)], ((19, 13), (25, 6)), brilho=0.1)
    gema(img, 22, 10, 1.8)
    return img


def machado():
    img = nova(32, 32)
    cabo(img, (4, 28), (20, 12), 2.8)
    gema(img, 3.5, 28.5, 1.8)
    # lâmina: aglomerado de cristais formando um gume largo
    cristal(img, [(16, 9), (18, 4), (24, 2.5), (29, 5), (28, 12), (23, 16), (19, 14)], ((18, 13), (26, 4)), brilho=0.02)
    cristal(img, [(22, 15), (27, 13), (29.5, 18), (26, 21), (21, 18)], ((22, 16), (29, 18)), brilho=-0.03)
    cristal(img, [(15, 6), (13, 2), (17, 1.5), (18.5, 6)], ((16.5, 6.5), (14.5, 1.5)), brilho=0.08)
    gema(img, 19.5, 12.5, 1.7)
    return img


def pa():
    img = nova(32, 32)
    cabo(img, (4, 28), (17, 15), 2.8)
    gema(img, 3.5, 28.5, 1.8)
    cristal(img, [(15, 15), (17, 10), (22, 5), (28, 3), (27, 9), (22, 15), (17, 17)], ((16, 16), (28, 3)), brilho=0.03)
    cristal(img, [(21, 8), (24, 6), (23.5, 10)], None, brilho=0.12)
    gema(img, 16.3, 15.8, 1.6)
    return img


def enxada():
    img = nova(32, 32)
    cabo(img, (5, 27), (21, 11), 2.8)
    gema(img, 4.5, 27.5, 1.8)
    cristal(img, [(22, 12), (17, 8), (9, 6), (14, 4), (20, 5), (25, 9)], ((23, 10), (9, 6)), brilho=0.03)
    cristal(img, [(22, 9), (25, 4), (28.5, 3), (27, 8), (24, 11)], ((23, 10), (28.5, 3)), brilho=0.06)
    gema(img, 22, 10.5, 1.7)
    return img


def arco(puxar):
    """puxar: None (parado) ou 0, 1, 2 (quadros de puxar)."""
    img = nova(32, 32)
    A, B = (4.5, 3.5), (28.5, 27.5)
    n = (0.7071, -0.7071)
    recuo = [0.0, 2.2, 3.6, 5.0][0 if puxar is None else puxar + 1]

    def ponto(t, bojo=7.5):
        return (lerp(A[0], B[0], t) + n[0] * math.sin(math.pi * t) * bojo,
                lerp(A[1], B[1], t) + n[1] * math.sin(math.pi * t) * bojo)
    # corda
    meio = (16.5 - n[0] * recuo, 15.5 - n[1] * recuo)
    for (p, q) in [(A, meio), (meio, B)]:
        L = math.hypot(q[0] - p[0], q[1] - p[1])
        for k in range(int(L * 3) + 1):
            t = k / (L * 3)
            _px(img, int(lerp(p[0], q[0], t)), int(lerp(p[1], q[1], t)), (214, 226, 214))
    # flecha
    if puxar is not None:
        tip = (meio[0] + n[0] * 14, meio[1] + n[1] * 14)
        linha_grossa(img, meio, tip, 1.2, lambda t, s: (120, 84, 46) if t < 0.85 else (190, 200, 196))
        cristal(img, [(tip[0] + 1.5, tip[1] - 1.5), (tip[0] - 1.2, tip[1] - 0.6), (tip[0] + 0.6, tip[1] + 1.2)], None, brilho=0.1, faiscas=False)
    # braços do arco: madeira escura
    prev = ponto(0)
    for k in range(1, 41):
        cur = ponto(k / 40)
        linha_grossa(img, prev, cur, 2.8, lambda t, s: CONTORNO if abs(s) > 0.8 else EM(0.78) if s < -0.25 else EM(0.5) if s < 0.35 else EM(0.3))
        prev = cur
    # cristais nas pontas e no punho
    for t, sinal in [(0.0, -1), (1.0, 1)]:
        p = ponto(t)
        tipx = p[0] + sinal * 3.5 + n[0] * 1.5
        tipy = p[1] + sinal * 3.5 + n[1] * 1.5
        cristal(img, [(p[0] - 1.6, p[1] + 0.6), (tipx, tipy), (p[0] + 1.6, p[1] - 0.6), (p[0], p[1] + sinal * 1.6)],
                ((p[0], p[1]), (tipx, tipy)), brilho=0.05)
    g = ponto(0.5)
    cristal(img, [(g[0] - 2.4, g[1] - 0.4), (g[0] + 2.6, g[1] - 4.2), (g[0] + 2.6, g[1] + 1.2), (g[0] - 0.4, g[1] + 2.6)],
            ((g[0] - 1.2, g[1] + 1.2), (g[0] + 2.6, g[1] - 4.2)), brilho=0.08)
    cabo(img, ponto(0.42), ponto(0.58), 2.6, faixas=2.5)
    return img


# ============================================================================ ícones da armadura (32x32)

# ============================================================================ armadura

JOGO = os.path.expanduser('~/.gradle/caches/forge_gradle/minecraft_repo/versions/1.20.1/client-extra.jar')
# os verdes da esmeralda do jogo, do contorno ao brilho
VERDE = Degrade([(0.0, (3, 34, 14)), (0.16, (0, 74, 26)), (0.32, (0, 115, 34)), (0.5, (4, 158, 52)), (0.68, (23, 205, 92)),
                 (0.84, (72, 240, 140)), (0.94, (152, 250, 192)), (1.0, (224, 255, 238))])


def de_diamante(caminho):
    """A textura de diamante do jogo com os azuis trocados pelos verdes da esmeralda, tom por tom: a forma é a mesma."""
    img = pngio.read_from_jar(JOGO, 'assets/minecraft/textures/%s.png' % caminho)
    saida = nova(img.w, img.h)
    for y in range(img.h):
        for x in range(img.w):
            r, g, b, alfa = img.get(x, y)
            if alfa:
                luz = (0.25 * r + 0.55 * g + 0.2 * b) / 255.0
                saida.set(x, y, [int(c) for c in VERDE(clamp((luz - 0.08) / 0.86))] + [alfa])
    return saida


# ============================================================================ principal

def gerar_todos(gravar):
    gravar(pepita(), 'item/emerald_nugget')
    gravar(pilha(), 'block/emerald_pile')
    gravar(espada(), 'item/emerald_sword')
    gravar(picareta(), 'item/emerald_pickaxe')
    gravar(machado(), 'item/emerald_axe')
    gravar(pa(), 'item/emerald_shovel')
    gravar(enxada(), 'item/emerald_hoe')
    gravar(arco(None), 'item/emerald_bow')
    for i in range(3):
        gravar(arco(i), 'item/emerald_bow_pulling_%d' % i)
    for peca in ('helmet', 'chestplate', 'leggings', 'boots'):
        gravar(de_diamante('item/diamond_' + peca), 'item/emerald_' + peca)
    gravar(de_diamante('models/armor/diamond_layer_1'), 'models/armor/emerald_layer_1')
    gravar(de_diamante('models/armor/diamond_layer_2'), 'models/armor/emerald_layer_2')


if __name__ == '__main__':
    def _gravar(img, rel):
        arte.quantizar(img)
        arte.salvar(img, rel)
        print('gravado', rel)
    gerar_todos(_gravar)
