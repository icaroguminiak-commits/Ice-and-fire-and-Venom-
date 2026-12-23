"""Texturas do dragão de sculk (Deep Dark), geradas a partir das formas de FOGO do Ice and Fire e de desenho próprio.

Chamado por gerar_texturas.py; sozinho, `python tools/sculk.py` regrava só as texturas daqui.

A paleta foi medida nas texturas do jogo (sculk, catalisador, sensor, Warden, fragmento de eco e ardósia profunda), mas
nenhum pixel delas é copiado: as escamas, a pilha de eco, as partículas e os brilhos são desenhados por ruído.
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import arte  # noqa: E402
from arte import Degrade, Ruido, clamp, lerp, lerp_cor, lum, mapear, nova, rgb, rgb_hsv, tex_iaf  # noqa: E402
from esmeralda import cristal  # noqa: E402

# cópia de SculkVariant.java: dorso, ventre, desenho, olhos, chifres
VARIANTES = [
    ('sculk', 0x10181E, 0x0A3A45, 0x05485A, 0x29DFEB, 0xD1D6B6),
    ('warden', 0x0F2B33, 0x8FA07C, 0x074857, 0x4FF0E4, 0xC6CCA6),
    ('echo', 0x0A4A58, 0x0F8F90, 0x17B8C4, 0x9FF6FF, 0xBFE3DC),
    ('deepslate', 0x3A3A41, 0x6E6E76, 0x064C5C, 0x29DFEB, 0xB9BBB4),
]
NOMES = [v[0] for v in VARIANTES]
PECAS = ['helmet', 'chestplate', 'leggings', 'boots']

BREU = (9, 13, 18)
SCULK = [(13, 18, 23), (17, 27, 33), (5, 42, 50), (3, 65, 80), (0, 146, 149), (41, 223, 235)]
CIANO = (41, 223, 235)
LUZ = (190, 252, 255)

PAL_CIANO = Degrade([(0.0, (3, 40, 50)), (0.25, (0, 92, 104)), (0.55, (0, 168, 176)), (0.80, (41, 223, 235)), (1.0, (214, 255, 255))])
PAL_SANGUE = Degrade([(0.0, (2, 34, 44)), (0.35, (4, 72, 86)), (0.70, (0, 140, 148)), (1.0, (96, 240, 246))])
PAL_CORACAO = Degrade([(0.0, (8, 14, 20)), (0.25, (9, 36, 46)), (0.55, (6, 76, 92)), (0.80, (10, 138, 148)), (1.0, (120, 244, 248))])
PAL_CARNE = Degrade([(0.0, (9, 18, 24)), (0.25, (16, 48, 58)), (0.55, (40, 92, 102)), (0.80, (96, 146, 148)), (1.0, (176, 204, 192))])
PAL_ENSOPADO = Degrade([(0.0, (4, 30, 38)), (0.5, (4, 72, 86)), (0.85, (8, 128, 138)), (1.0, (70, 228, 236))])
PAL_CRISTAL = Degrade([(0.0, (6, 22, 30)), (0.25, (4, 66, 80)), (0.52, (0, 138, 146)), (0.80, (52, 222, 232)), (1.0, (220, 255, 255))])
PAL_OSSO = Degrade([(0.0, (26, 30, 24)), (0.30, (84, 92, 72)), (0.60, (150, 160, 126)), (0.85, (200, 208, 172)), (1.0, (228, 234, 206))])


def quente(p, smin=0.22):
    """Vermelhos, laranjas e amarelos do dragão de fogo (madeira, osso e metal têm pouca saturação e ficam)."""
    h, s, _ = rgb_hsv(p[0], p[1], p[2])
    return s >= smin and (h < 62 or h >= 325)


def vermelho(p):
    """Só as escamas da armadura vermelha: os chifres dela são castanhos (matiz 30 a 45) e viram osso."""
    h, s, _ = rgb_hsv(p[0], p[1], p[2])
    return s >= 0.22 and (h < 20 or h >= 325)


def degrade(v):
    """Das sombras ao realce: breu → dorso → ventre → um fio de ciano nas bordas mais claras."""
    _, dorso, ventre, desenho, olho, _ = v
    dorso, ventre, desenho, olho = rgb(dorso), rgb(ventre), rgb(desenho), rgb(olho)
    return Degrade([(0.0, lerp_cor(BREU, dorso, 0.15)), (0.30, lerp_cor(dorso, BREU, 0.35)), (0.60, dorso),
                    (0.82, lerp_cor(dorso, ventre, 0.75)), (1.0, lerp_cor(ventre, olho, 0.35))])


def pontos(img, semente, densidade=0.04, cor=CIANO, aceita=None, halo=True):
    """Pontos de luz do sculk: pixels acesos, espalhados sem se encostar, com uma sombra ciano em volta."""
    rn = Ruido(semente)
    acesos = []
    for y in range(img.h):
        for x in range(img.w):
            p = img.get(x, y)
            if p[3] < 200 or (aceita and not aceita(p)):
                continue
            if rn.aleat(x * 3 + 1, y * 5 + 2) < densidade and all(abs(x - a) + abs(y - b) > 2 for a, b in acesos):
                acesos.append((x, y))
    for x, y in acesos:
        forte = rn.aleat(x + 31, y + 17)
        if halo:
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                if 0 <= x + dx < img.w and 0 <= y + dy < img.h:
                    q = img.get(x + dx, y + dy)
                    if q[3] > 200 and (not aceita or aceita(q)):
                        img.set(x + dx, y + dy, list(lerp_cor(q[:3], cor, 0.28)) + [q[3]])
        img.set(x, y, list(lerp_cor(cor, LUZ, 0.5 * forte)) + [img.get(x, y)[3]])
    return img


# ============================================================================ escamas, ovos e armadura

def escamas_e_ovos(gravar):
    for i, v in enumerate(VARIANTES):
        nome, deg, olho = v[0], degrade(v), rgb(v[4])
        gravar(pontos(mapear(tex_iaf('item/scales_copper'), deg), 900 + i, 0.05, olho), 'item/dragonscales_' + nome)
        gravar(pontos(mapear(tex_iaf('item/dragonegg_copper'), deg, gama=0.9), 910 + i, 0.06, olho), 'item/dragonegg_' + nome)
        gravar(pontos(mapear(tex_iaf('block/dragonscale_copper'), deg), 920 + i, 0.04, olho), 'block/dragonscale_' + nome)
        gravar(pontos(mapear(tex_iaf('models/firedragon/egg_red'), deg, gama=0.9), 930 + i, 0.045, olho),
               'models/sculkdragon/egg_' + nome)


def armadura(gravar):
    def faixa(caminhos):
        vals = sorted(lum(p[0], p[1], p[2]) for c in caminhos for p in tex_iaf(c).px if p[3] > 8 and vermelho(p))
        return vals[int(len(vals) * 0.02)], vals[int(len(vals) * 0.98)]

    lo_i, hi_i = faixa(['item/armor_red_' + p for p in PECAS])
    lo_m, hi_m = faixa(['models/armor/armor_red', 'models/armor/armor_red_legs'])
    for i, v in enumerate(VARIANTES):
        nome, deg, olho, chifre = v[0], degrade(v), rgb(v[4]), rgb(v[5])
        # chifres e espinhos, quase sem cor na fonte, recebem o osso da variante
        osso = Degrade([(0.0, tuple(c * 0.22 for c in chifre)), (0.55, tuple(c * 0.72 for c in chifre)), (1.0, chifre)])

        def claro(p):
            return not vermelho(p) and lum(p[0], p[1], p[2]) > 60

        for j, (fonte, destino, lo, hi) in enumerate(
                [('item/armor_red_' + p, 'item/armor_%s_%s' % (nome, p), lo_i, hi_i) for p in PECAS] +
                [('models/armor/armor_red' + s, 'models/armor/armor_%s%s' % (nome, s), lo_m, hi_m) for s in ('', '_legs')]):
            src = tex_iaf(fonte)
            escama = [p[3] > 200 and vermelho(p) for p in src.px]
            img = mapear(src, deg, lo=lo, hi=hi, gama=0.7, filtro=vermelho)
            for k, p in enumerate(src.px):
                if p[3] > 8 and claro(p):
                    c = osso(clamp((lum(p[0], p[1], p[2]) - 50) / 170.0))
                    img.px[k] = [c[0], c[1], c[2], p[3]]
            # luz só nas escamas
            marca = nova(img.w, img.h)
            for k, e in enumerate(escama):
                if e:
                    marca.px[k] = list(img.px[k])
            pontos(marca, 940 + i * 10 + j, 0.035, olho)
            for k, e in enumerate(escama):
                if e:
                    img.px[k] = marca.px[k]
            gravar(img, destino)


# ============================================================================ partes do dragão

def partes(gravar):
    gravar(mapear(tex_iaf('item/fire_dragon_blood'), PAL_SANGUE, filtro=lambda p: quente(p, 0.5)), 'item/sculk_dragon_blood')

    # coração: carne escura com veias acesas, como a alma no peito do Warden
    img = mapear(tex_iaf('item/fire_dragon_heart'), PAL_CORACAO, filtro=lambda p: quente(p, 0.1), gama=1.1)
    rn = Ruido(77)
    for y in range(img.h):
        for x in range(img.w):
            p = img.get(x, y)
            if p[3] < 200:
                continue
            veia = abs(rn.fbm(x / 3.2, y / 4.2, 2) - 0.5)
            if veia < 0.035 and lum(*p[:3]) > 26:
                img.set(x, y, list(lerp_cor(p[:3], CIANO, 0.85)) + [p[3]])
    gravar(img, 'item/sculk_dragon_heart')

    gravar(pontos(mapear(tex_iaf('item/fire_dragon_meat'), PAL_CARNE, filtro=lambda p: quente(p, 0.16)), 55, 0.03),
           'item/sculk_dragon_flesh')

    # crânio: osso do Warden com sculk subindo pela nuca
    img = mapear(tex_iaf('item/dragon_skull_fire'), PAL_OSSO, mistura=0.9)
    gravar(_mancha_sculk(img, 3, 4.0, 0.52), 'item/dragon_skull_sculk')

    img = mapear(tex_iaf('item/fire_stew'), PAL_ENSOPADO, filtro=lambda p: quente(p, 0.6) and p[0] > 150)
    gravar(img, 'item/sculk_stew')

    for suf in ['', '_active']:
        gravar(mapear(tex_iaf('item/summon_crystal_fire' + suf), PAL_CRISTAL, filtro=lambda p: quente(p, 0.15)),
               'item/summoning_crystal_sculk' + suf)

    # espada: a lâmina em chamas vira um facho de som
    src = tex_iaf('item/dragon_sword_fire')
    img = mapear(src, PAL_CIANO, filtro=lambda p: quente(p, 0.35))
    gravar(img, 'item/dragonbone_sword_sculk')


def _mancha_sculk(img, semente, escala, corte):
    """Sculk crescendo sobre osso: manchas escuras de borda ciano com pontos acesos."""
    rn = Ruido(semente)
    out = img.copy()
    for y in range(img.h):
        for x in range(img.w):
            p = img.get(x, y)
            if p[3] < 200:
                continue
            m = rn.fbm(x / escala, y / escala, 3)
            if m < corte:
                continue
            fundo = clamp((m - corte) * 9.0)
            grao = rn.valor(x / 1.7 + 40, y / 1.7)
            c = lerp_cor(SCULK[3], SCULK[0], clamp(fundo * 1.2 - 0.25 * grao))
            if fundo > 0.55 and rn.aleat(x + 3, y + 9) > 0.93:
                c = lerp_cor(CIANO, LUZ, 0.3)
            k = 0.72 + 0.28 * fundo
            out.set(x, y, [lerp(p[0], c[0], k), lerp(p[1], c[1], k), lerp(p[2], c[2], k), p[3]])
    return out


# ============================================================================ eco

PAL_ECO = {
    'contorno': (4, 22, 32),
    'deg': Degrade([(0.0, (5, 34, 46)), (0.3, (3, 72, 88)), (0.6, (0, 132, 142)), (0.85, (60, 214, 226)), (1.0, (222, 255, 255))]),
}


def lasca(gravar):
    """Lasca de eco: três farpas de ametista da Deep Dark, mais finas que o fragmento do jogo."""
    img = nova(16, 16)
    def farpa(pts, eixo, brilho=0.0):
        cristal(img, pts, eixo, brilho=brilho, pal=PAL_ECO['deg'], contorno=PAL_ECO['contorno'])

    farpa([(1.5, 14), (0.5, 9), (3, 4.5), (6, 9), (5.5, 14)], ((3.4, 14), (3, 4.5)))
    farpa([(10, 14.5), (10.5, 10), (14, 5.5), (15.5, 10.5), (14.5, 14.5)], ((12.2, 14.5), (14, 5.5)))
    farpa([(5, 15.5), (4, 8), (8, 0.5), (12, 8), (11, 15.5)], ((8, 15.5), (8, 0.5)), brilho=0.08)
    gravar(img, 'item/echo_splinter')
    deg = Degrade([(0.0, (6, 14, 20)), (0.30, (4, 46, 58)), (0.60, (2, 92, 106)), (0.86, (20, 168, 178)), (1.0, (176, 250, 255))])
    gravar(mapear(tex_iaf('block/goldpile'), deg, gama=1.15), 'block/echo_pile')


# ============================================================================ esqueleto

def esqueletos(gravar):
    for n in range(1, 6):
        src = tex_iaf('models/firedragon/fire_skeleton_%d' % n)
        gravar(_mancha_sculk(mapear(src, PAL_OSSO, mistura=0.6), 700 + n, 15.0, 0.585), 'models/sculkdragon/skeleton_%d' % n)


# ============================================================================ antenas do Warden e coração no peito

def antenas(gravar):
    """Folha 32x32 em cinza, tingida pelo código: tiras escura, média e acesa das antenas (0..12) e o coração (16..32)."""
    img = nova(32, 32)
    rn = Ruido(41)
    for faixa, (lo, hi) in enumerate([(0.20, 0.32), (0.44, 0.62), (0.90, 1.0)]):
        for y in range(12):
            for x in range(4):
                borda = 0.0 if x in (0, 3) else 1.0
                g = lerp(lo, hi, 0.55 * borda + 0.45 * rn.valor(x * 1.3 + faixa * 9, y * 0.8)) * 255
                img.set(faixa * 4 + x, y, [g, g, g, 255])
    # coração: núcleo quase branco, veias e borda escura, para pulsar com a cor dos olhos
    for y in range(16):
        for x in range(16):
            dx, dy = (x - 7.5) / 8.0, (y - 7.5) / 8.0
            r = math.sqrt(dx * dx + dy * dy)
            ang = math.atan2(dy, dx)
            raio = 0.86 + 0.12 * math.sin(ang * 5 + 0.7) * (0.4 + 0.6 * rn.valor(x * 0.5, y * 0.5 + 20))
            if r > raio:
                continue
            veia = abs(rn.fbm(x / 3.0 + 7, y / 3.0, 2) - 0.5)
            g = clamp(1.05 - r * 0.85 + (0.28 if veia < 0.06 else 0.0), 0.16, 1.0) * 255
            img.set(16 + x, y, [g, g, g, 255])
    gravar(img, 'models/sculkdragon/tendrils')


# ============================================================================ partículas

def particulas(gravar):
    # anel do sopro sônico: 32x32, aro irregular com um segundo aro fraco por dentro (o código tinge e gira no espaço)
    img = nova(32, 32)
    rn = Ruido(19)
    for y in range(32):
        for x in range(32):
            dx, dy = x - 15.5, y - 15.5
            r = math.sqrt(dx * dx + dy * dy)
            ang = math.atan2(dy, dx)
            onda = 13.2 + 0.9 * math.sin(ang * 6) * rn.valor(math.cos(ang) * 2 + 5, math.sin(ang) * 2 + 5)
            a = clamp(1.25 - abs(r - onda) * 0.62) + 0.42 * clamp(1.1 - abs(r - onda * 0.66) * 0.8)
            a = clamp(a)
            if a > 0.06:
                img.set(x, y, [255, 255, 255, 255 * a])
    gravar(img, 'particle/echo_wave')
    # fagulha: quatro quadros, de uma cruz acesa a um ponto
    for q in range(4):
        img = nova(8, 8)
        raio = [2.6, 2.2, 1.5, 0.8][q]
        for y in range(8):
            for x in range(8):
                d = abs(x - 3.5) + abs(y - 3.5)
                if d <= raio + 0.5:
                    t = clamp(1 - d / (raio + 0.6))
                    c = lerp_cor((0, 122, 132), LUZ if q < 2 else CIANO, t)
                    img.set(x, y, [c[0], c[1], c[2], 255])
        gravar(img, 'particle/sculk_mote_%d' % q)


def gerar_todos(gravar):
    escamas_e_ovos(gravar)
    armadura(gravar)
    partes(gravar)
    lasca(gravar)
    esqueletos(gravar)
    antenas(gravar)
    particulas(gravar)


if __name__ == '__main__':
    gerar_todos(lambda img, rel: arte.salvar(arte.quantizar(img), rel))
    print('%d texturas' % len(arte.GERADOS))
