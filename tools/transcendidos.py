"""Arte das dez formas transcendidas: a folha de peças de cada uma, o tiro carregado, os resíduos no chão e os ícones.

A folha (64x64, textures/models/ascended/<forma>.png) tem sempre as mesmas casas (ver AscendedParts.java):

    0..32 x 0..32    o atlas da espécie, recolorido (corais, cogumelos, algemas, ossos...)
    32..48 x 0..16   material principal          48..64 x 0..16   material secundário
    32..48 x 16..32  luz                         48..64 x 16..32  extra
    0..16 x 32..64   tira, em quatro colunas     16..32 x 32..64  espinho, em quatro colunas (ponta em cima)
    32..64 x 32..64  desenho grande

Os geradores do projeto chamam este módulo (nomes, modelos, texturas e contrato), como extras.py e bancada.py.
Sozinho, `python tools/transcendidos.py` regrava só as texturas daqui e uma folha de conferência em build/assets-preview.
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import arte  # noqa: E402
from arte import Degrade, Ruido, clamp, lerp_cor, nova  # noqa: E402

MOD = 'poisondragons'
FORMAS = ['magma', 'permafrost', 'storm', 'decay', 'ether', 'abyssal', 'phyrexian', 'hollow', 'tornado', 'void']
EFEITOS = ['molten', 'decay', 'ether_corruption', 'abyssal_pressure', 'phyresis', 'hollowed']


def blocos():
    return ['ether_crystal', 'oil_slick']


def sem_item():
    return blocos()


def contrato():
    return ['models/ascended/' + f for f in FORMAS] + ['entity/ascended_shot/' + f for f in FORMAS] + ['mob_effect/' + e for e in EFEITOS]


# ============================================================================ pincéis

def _h(h):
    return arte.rgb(int(h.lstrip('#'), 16))


def _hs(texto):
    return [_h(c) for c in texto.split()]


def bloco(img, x0, y0, w, h, cores, semente, salpico=None, chance=0.0, furos=0.0, estica=(1.0, 1.0)):
    """Pontilhado de bloco do jogo: um tom por pixel, puxado pelo ruído (que {@code estica} alonga num eixo)."""
    r = Ruido(semente)
    for y in range(h):
        for x in range(w):
            if furos and r.aleat(x * 3 + 1, y * 5 + 2) < furos:
                img.set(x0 + x, y0 + y, [0, 0, 0, 0])
                continue
            k = clamp(0.62 * r.valor(x * 0.6 * estica[0], y * 0.6 * estica[1]) + 0.38 * r.aleat(x, y))
            cor = cores[min(len(cores) - 1, int(k * len(cores)))]
            if salpico and r.aleat(x + 91, y + 37) < chance:
                cor = salpico
            img.set(x0 + x, y0 + y, list(cor) + [255])


def tira(img, x0, y0, w, h, paradas, semente, colunas=4, relevo=0.14, ruido=0.12):
    """Degradê vertical (0 = ponta, em cima) repetido em {@code colunas}: cada coluna é um lado da peça, com luz própria."""
    r = Ruido(semente)
    deg = Degrade([(p, _h(c)) for p, c in paradas])
    cw = w // colunas
    for y in range(h):
        for x in range(w):
            col = x // cw
            borda = 1.0 if x % cw in (0, cw - 1) else 0.0
            cor = deg(clamp((y + 0.5) / h + (r.aleat(x0 + x, y0 + y) - 0.5) * ruido))
            luz = (0.10, -0.02, 0.05, -0.08)[col % 4] - borda * relevo
            cor = arte.clarear(cor, luz) if luz > 0 else arte.escurecer(cor, 1 + luz)
            img.set(x0 + x, y0 + y, list(cor) + [255])


def rachas(img, x0, y0, w, h, cor, semente, limite=0.05, escala=0.42, fundo=None):
    """Linhas finas onde o ruído cruza o meio (rachaduras, veios)."""
    r = Ruido(semente)
    for y in range(h):
        for x in range(w):
            d = abs(r.fbm(x * escala, y * escala, 3) - 0.5)
            if d < limite:
                p = img.get(x0 + x, y0 + y)
                if p[3]:
                    img.set(x0 + x, y0 + y, list(lerp_cor(p[:3], cor, clamp(1.15 - d / limite * 0.6))) + [255])
            elif fundo and d < limite * 2:
                p = img.get(x0 + x, y0 + y)
                if p[3]:
                    img.set(x0 + x, y0 + y, list(lerp_cor(p[:3], fundo, 0.5)) + [255])


def recolorido(img, origem, degrade, mistura=1.0):
    """O atlas da espécie no canto de cima, com a luz dele mapeada num degradê (do escuro ao claro)."""
    deg = Degrade([(p, _h(c)) for p, c in degrade])
    for y in range(32):
        for x in range(32):
            p = origem.get(x, y)
            if p[3] == 0:
                continue
            k = clamp((0.3 * p[0] + 0.59 * p[1] + 0.11 * p[2]) / 255.0)
            img.set(x, y, list(lerp_cor(p[:3], deg(k), mistura)) + [p[3]])


# ============================================================================ as folhas

def magma():
    img = nova(64, 64)
    lava = _hs('#C22A08 #F0500E #FF7A1A #FFA52E #FFD45A')
    bloco(img, 32, 0, 16, 16, _hs('#241B1C #2E2424 #392D2C #443735 #524340'), 101, _h('#6A5650'), 0.05)
    rachas(img, 32, 0, 16, 16, _h('#FF6A16'), 102, 0.028, 0.34, _h('#6A2010'))
    bloco(img, 48, 0, 16, 16, _hs('#120E16 #1A1420 #241C2C #30263A'), 103, _h('#6A5C86'), 0.05)
    bloco(img, 32, 16, 16, 16, lava, 104, _h('#FFF0A8'), 0.06)
    bloco(img, 48, 16, 16, 16, _hs('#3A2620 #4C2E22 #683422 #8A3C1E'), 105, _h('#FF8A2A'), 0.10)
    tira(img, 0, 32, 16, 32, [(0, '#B02408'), (0.3, '#F0540E'), (0.7, '#FF9A2A'), (1, '#FFE07A')], 106, relevo=0.05)
    tira(img, 16, 32, 16, 32, [(0, '#4A3C5C'), (0.12, '#2A2032'), (0.55, '#1E1722'), (0.8, '#3A2422'), (0.92, '#A83A12'), (1, '#FF8A24')], 107)
    bloco(img, 32, 32, 32, 32, lava, 108)
    return img


def permafrost():
    img = nova(64, 64)
    bloco(img, 32, 0, 16, 16, _hs('#6FB2DA #86C4E6 #A0D6F0 #BCE6F8 #D8F4FE'), 111, _h('#F8FFFF'), 0.08)
    rachas(img, 32, 0, 16, 16, _h('#F4FEFF'), 112, 0.022, 0.3)
    bloco(img, 48, 0, 16, 16, _hs('#DDEBF4 #EAF4FA #F4FAFD #FFFFFF'), 113, _h('#C2DAE8'), 0.06)
    bloco(img, 32, 16, 16, 16, _hs('#7FE4FF #A6F0FF #CCF8FF #F0FEFF'), 114)
    bloco(img, 48, 16, 16, 16, _hs('#332923 #41352D #504237 #5F4E40 #70604F'), 115, _h('#CFE8F4'), 0.10)
    tira(img, 0, 32, 16, 32, [(0, '#FFFFFF'), (0.35, '#D4F2FD'), (0.75, '#98D0EC'), (1, '#DCEFF8')], 116, relevo=0.08)
    tira(img, 16, 32, 16, 32, [(0, '#FFFFFF'), (0.2, '#D8F6FF'), (0.55, '#8ECBEB'), (0.85, '#5C9FCB'), (1, '#4A7FA6')], 117, relevo=0.10)
    bloco(img, 32, 32, 32, 32, _hs('#86C4E6 #A0D6F0 #BCE6F8 #D8F4FE'), 118)
    return img


def storm():
    img = nova(64, 64)
    bloco(img, 32, 0, 16, 16, _hs('#2C3150 #383E62 #464D74 #565E88'), 121, estica=(0.6, 1.0))
    bloco(img, 48, 0, 16, 16, _hs('#6A749E #7C87B2 #909BC4 #A8B2D6 #C2CAE6'), 122, estica=(0.6, 1.0))
    bloco(img, 32, 16, 16, 16, _hs('#9CB8FF #C4D6FF #E8F0FF #FFFFFF'), 123)
    bloco(img, 48, 16, 16, 16, _hs('#1C2038 #252A46 #303656 #3C4368'), 124, estica=(0.6, 1.0))
    tira(img, 0, 32, 16, 32, [(0, '#C2CAE6'), (0.5, '#7C87B2'), (1, '#383E62')], 125, relevo=0.05)
    tira(img, 16, 32, 16, 32, [(0, '#F4F8FF'), (0.14, '#A8C0FF'), (0.4, '#6C7CB8'), (1, '#343A60')], 126)
    bloco(img, 32, 32, 32, 32, _hs('#383E62 #464D74 #565E88 #6A749E'), 127)
    return img


def decay():
    img = nova(64, 64)
    import bacteria
    recolorido(img, bacteria.fungos(), [(0, '#241F1A'), (0.3, '#4A4030'), (0.6, '#7A6E50'), (0.85, '#A8A078'), (1, '#CFCBA6')], 0.82)
    bloco(img, 32, 0, 16, 16, _hs('#9A8C68 #ACA07C #BEB28E #CFC5A3 #DDD6BA'), 131, _h('#6A5C40'), 0.07)
    rachas(img, 32, 0, 16, 16, _h('#5C4E36'), 132, 0.018, 0.34)
    bloco(img, 48, 0, 16, 16, _hs('#3A1A16 #4E221C #642C24 #7A3A2E'), 133, _h('#8A8A4C'), 0.10)
    bloco(img, 32, 16, 16, 16, _hs('#8C9A3A #A6B44C #C2CE68 #DCE694'), 134)
    bloco(img, 48, 16, 16, 16, _hs('#2E2820 #3A3228 #483E30 #564A3A'), 135, _h('#8FA05A'), 0.10)
    tira(img, 0, 32, 16, 32, [(0, '#2A221C'), (0.4, '#4C3E30'), (1, '#6E5C46')], 136, relevo=0.05)
    r = Ruido(137)
    for y in range(32, 64):
        for x in range(16):
            # a tira de couro é furada, mais para a ponta
            if r.aleat(x * 7, y * 3) < 0.34 * (1 - (y - 32) / 32.0):
                img.set(x, y, [0, 0, 0, 0])
    tira(img, 16, 32, 16, 32, [(0, '#EDE6CC'), (0.4, '#CFC5A3'), (0.75, '#A3946E'), (0.92, '#6A4A34'), (1, '#4A2018')], 138)
    bloco(img, 32, 32, 32, 32, _hs('#9A8C68 #ACA07C #BEB28E #CFC5A3'), 139)
    return img


def ether():
    img = nova(64, 64)
    # os tentáculos e o coração do Warden, em negro com o miolo aceso
    r = Ruido(140)
    for faixa, cores in enumerate(('#0E0C16 #1A1626', '#1A1626 #2A2440', '#46F0C8 #A8FFE0')):
        bloco(img, faixa * 4, 0, 4, 12, _hs(cores), 141 + faixa)
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5) / 8.0
            raio = 0.86 + 0.12 * math.sin(math.atan2(y - 7.5, x - 7.5) * 5 + 0.7)
            if d <= raio:
                cor = lerp_cor(_h('#E8FFF6'), _h('#1CCFA0'), clamp(d * 1.3)) if d < 0.55 else lerp_cor(_h('#1CCFA0'), _h('#0C1218'), clamp((d - 0.55) * 3))
                if abs(r.fbm(x / 3.0, y / 3.0, 2) - 0.5) < 0.05:
                    cor = _h('#B06CFF')
                img.set(16 + x, y, list(cor) + [255])
    bloco(img, 32, 0, 16, 16, _hs('#0C0A12 #14111C #1D1928 #282236'), 144, _h('#3A3250'), 0.06)
    # listras brancas e neon, cortadas em blocos
    bloco(img, 48, 0, 16, 16, _hs('#0C0A12 #14111C #1D1928'), 145)
    for y in range(16):
        for x in range(16):
            if (y // 2) % 4 == 1 and r.aleat(x // 3, y // 2) > 0.28:
                img.set(48 + x, y, list(_h('#EAF4F2')) + [255])
            elif (y // 2) % 4 == 3 and r.aleat(x // 4 + 9, y // 2) > 0.55:
                img.set(48 + x, y, list(_h('#38F0D0')) + [255])
    bloco(img, 32, 16, 16, 16, _hs('#2FE8D8 #58F8C4 #8CFFC8 #D8FFF0'), 146, _h('#B48CFF'), 0.10)
    bloco(img, 48, 16, 16, 16, _hs('#07060B #0C0A12 #13101A'), 147, _h('#2FE8D8'), 0.025)
    tira(img, 0, 32, 16, 32, [(0, '#8CFFC8'), (0.4, '#1C8F88'), (1, '#0C0A12')], 148, relevo=0.05)
    tira(img, 16, 32, 16, 32, [(0, '#D8FFF0'), (0.12, '#6CFFC0'), (0.32, '#24BFB4'), (0.52, '#1C2438'), (1, '#0A080F')], 149, relevo=0.10)
    # o núcleo: um anel de luz em volta do vazio, com um ponto no centro
    for y in range(32):
        for x in range(32):
            d = math.hypot(x - 15.5, y - 15.5)
            if 8.5 <= d <= 11.2:
                cor = lerp_cor(_h('#6CFFC0'), _h('#A86BFF'), clamp(0.5 + 0.5 * math.sin(math.atan2(y - 15.5, x - 15.5) * 1.5)))
            elif d < 3.4:
                cor = _h('#EAFFF8')
            elif 11.2 < d < 14 and r.aleat(x // 2, y // 2) > 0.8:
                cor = _h('#1C8F88')
            else:
                continue
            img.set(32 + x, 32 + y, list(cor) + [255])
    return img


def abyssal():
    img = nova(64, 64)
    import agua
    recolorido(img, agua.recife(), [(0, '#050818'), (0.3, '#14234E'), (0.55, '#2C4C94'), (0.75, '#3FA8D8'), (0.9, '#8CF4FF'), (1, '#E8FFFF')], 0.86)
    bloco(img, 32, 0, 16, 16, _hs('#060916 #0B1024 #111A36 #18244A'), 151, _h('#3FC4FF'), 0.02)
    bloco(img, 48, 0, 16, 16, _hs('#101A3A #18264E #223464 #2E447C'), 152, estica=(0.4, 1.2))
    bloco(img, 32, 16, 16, 16, _hs('#5CE0FF #8CF0FF #BCFAFF #F0FFFF'), 153)
    bloco(img, 48, 16, 16, 16, _hs('#22355E #2E4674 #3C588A #4E6CA0'), 154, _h('#A57BFF'), 0.05)
    tira(img, 0, 32, 16, 32, [(0, '#C8FBFF'), (0.12, '#4FD8FF'), (0.28, '#2A4E9A'), (0.6, '#142248'), (1, '#0A1128')], 155, relevo=0.08)
    tira(img, 16, 32, 16, 32, [(0, '#FFFFFF'), (0.45, '#D2E6EE'), (0.8, '#93AEC2'), (1, '#4C6484')], 156, relevo=0.08)
    # nadadeira: raios escuros, membrana azulada, borda recortada com pontos de luz
    r = Ruido(157)
    for y in range(32):
        for x in range(32):
            # u corre da base para a ponta (em y, porque a peça corre em v), v ao longo da borda
            borda = 27 + 4 * math.sin(x * 0.78) + (r.aleat(x, 3) - 0.5) * 2
            if y > borda or x + y * 0.25 > 36:
                continue
            raio = x % 6 in (0, 1)
            cor = _h('#0D1530') if raio else lerp_cor(_h('#1C2F66'), _h('#3A6FBE'), clamp(y / 30.0 + (r.aleat(x, y) - 0.5) * 0.3))
            if y > borda - 3:
                cor = _h('#7FEBFF') if raio else lerp_cor(cor, _h('#58C8F0'), 0.5)
            img.set(32 + x, 32 + y, list(cor) + [255])
    return img


def phyrexian():
    img = nova(64, 64)
    import bacteria
    orig = bacteria.algemas()
    recolorido(img, orig, [(0, '#120A10'), (0.35, '#4A2028'), (0.6, '#8A5040'), (0.78, '#C8AE9C'), (0.92, '#EFE6DC'), (1, '#FFFFFF')], 0.9)
    # os cílios continuam escuros e as pétalas viram porcelana com a base vermelha
    bloco(img, 16, 8, 16, 8, _hs('#0E080C #1A0E14 #26141C'), 160)
    porcelana = _hs('#D6C9BC #E2D7CB #ECE3D9 #F5EFE7 #FFFCF7')
    bloco(img, 32, 0, 16, 16, porcelana, 161)
    rachas(img, 32, 0, 16, 16, _h('#9C8478'), 162, 0.014, 0.28)
    r = Ruido(163)
    for (x, comp) in ((4, 9), (11, 6)):
        for y in range(comp):
            img.set(32 + x, y, list(_h('#1A1014')) + [255])
    bloco(img, 48, 0, 16, 16, _hs('#4A101E #641626 #801E30 #9C2A3C'), 164, _h('#1A0A10'), 0.16, estica=(1.6, 0.35))
    bloco(img, 32, 16, 16, 16, _hs('#A8142C #D0203A #F23C54 #FF7C8A'), 165)
    bloco(img, 48, 16, 16, 16, _hs('#5A3420 #74452A #925A36 #B07448 #CC9464'), 166, _h('#2A140C'), 0.08)
    tira(img, 0, 32, 16, 32, [(0, '#3E3440'), (0.15, '#1E161E'), (0.6, '#0C070B'), (0.9, '#2A0E16'), (1, '#5A1824')], 167, relevo=0.04)
    for y in range(32, 64, 1):
        img.set(1, y, list(_h('#6C6070' if y % 5 else '#A89CAC')) + [255])  # brilho de óleo
        img.set(9, y, list(_h('#4A404E')) + [255])
    tira(img, 16, 32, 16, 32, [(0, '#FFFFFF'), (0.35, '#F5EFE7'), (0.72, '#E2D5C8'), (0.88, '#B08070'), (0.95, '#8A2434'), (1, '#4A101E')], 168, relevo=0.12)
    # máscara do focinho: porcelana com o círculo e o traço, e lágrimas de óleo
    bloco(img, 32, 32, 32, 32, porcelana[1:], 169)
    rachas(img, 32, 32, 32, 32, _h('#A08C80'), 170, 0.008, 0.2)
    for y in range(32):
        for x in range(32):
            d = math.hypot(x - 15.5, (y - 20.5))
            traco = abs(x - 15.5) < 1.2 and 9 <= y <= 31
            if 5.2 <= d <= 7.4 or traco:
                img.set(32 + x, 32 + y, list(_h('#7E1428')) + [255])
            elif x in (3, 4, 27, 28) and y < 8 + (x % 2) * 5:
                img.set(32 + x, 32 + y, list(_h('#1A1014')) + [255])
    return img


def hollow():
    img = nova(64, 64)
    import bacteria
    recolorido(img, bacteria.ossos_fantasma(), [(0, '#1A0610'), (0.35, '#7A0E22'), (0.6, '#E0243E'), (0.8, '#FF8A92'), (1, '#FFF2EE')], 1.0)
    osso = _hs('#D2C9BC #E0D8CC #ECE6DC #F6F2EA #FFFFFF')
    bloco(img, 0, 0, 8, 8, osso[1:], 171)
    bloco(img, 8, 0, 8, 8, _hs('#8A7E74 #A0948A #B6AAA0'), 172)
    bloco(img, 32, 0, 16, 16, osso, 173, _h('#A89C8E'), 0.04)
    bloco(img, 48, 0, 16, 16, _hs('#0C060C #160C16 #221222 #30182C'), 174)
    bloco(img, 32, 16, 16, 16, _hs('#C01230 #E8243E #FF5468 #FFB0B4'), 175)
    # osso com as marcas vermelhas
    bloco(img, 48, 16, 16, 16, osso, 176)
    for y in range(16):
        for x in range(16):
            if (y + (x // 4)) % 8 in (2, 3):
                img.set(48 + x, 16 + y, list(_h('#B0142C' if (x + y) % 5 else '#D42840')) + [255])
    tira(img, 0, 32, 16, 32, [(0, '#1A0410'), (0.3, '#6A0A20'), (0.62, '#E0243E'), (0.85, '#FF8A92'), (1, '#FFF0EC')], 177, relevo=0.03)
    tira(img, 16, 32, 16, 32, [(0, '#FFFFFF'), (0.5, '#F2ECE2'), (0.8, '#D2C6B8'), (0.94, '#8A7468'), (1, '#4A2A2C')], 178, relevo=0.13)
    # o buraco: vazio com a borda de osso e um fio vermelho
    r = Ruido(179)
    for y in range(32):
        for x in range(32):
            d = math.hypot(x - 15.5, y - 15.5) + (r.valor(x * 0.4, y * 0.4) - 0.5) * 1.4
            if d < 10.2:
                cor = lerp_cor(_h('#020103'), _h('#12060C'), clamp(d / 10.0))
            elif d < 11.4:
                cor = _h('#D42840')
            elif d < 15.2:
                cor = osso[min(4, int(r.aleat(x, y) * 5))]
            else:
                continue
            img.set(32 + x, 32 + y, list(cor) + [255])
    return img


def tornado():
    img = nova(64, 64)
    import vento
    recolorido(img, vento.atlas(), [(0, '#51677C'), (0.3, '#8CA6BB'), (0.6, '#CFE0EB'), (0.82, '#F2F7FA'), (1, '#FFFFFF')], 0.85)
    bloco(img, 32, 0, 16, 16, _hs('#B9C9D6 #CFDCE6 #E3EBF1 #F5F8FA #FFFFFF'), 181, estica=(0.35, 1.3))
    bloco(img, 48, 0, 16, 16, _hs('#8398AC #9DB1C3 #B7C8D6 #D2DEE8 #EDF3F7'), 182, estica=(0.35, 1.3))
    bloco(img, 32, 16, 16, 16, _hs('#5FB8E6 #8FD8FA #C2EEFF #FFFFFF'), 183, estica=(0.4, 1.2))
    bloco(img, 48, 16, 16, 16, _hs('#5A6F84 #6F869B #879DB1 #A1B4C5'), 184, estica=(0.35, 1.3))
    # fita de vento: branca, azulando para a ponta
    tira(img, 0, 32, 16, 32, [(0, '#8FD8FA'), (0.25, '#CDEBFA'), (0.6, '#F4F8FB'), (1, '#C9D6E1')], 185, relevo=0.05)
    # pluma: ponta rosada, raque clara no meio de cada coluna
    tira(img, 16, 32, 16, 32, [(0, '#F3C3C8'), (0.18, '#FBE9EA'), (0.5, '#FFFFFF'), (0.85, '#D5E1EA'), (1, '#A9BCCD')], 186, relevo=0.10)
    bloco(img, 32, 32, 32, 32, _hs('#CFDCE6 #E3EBF1 #F5F8FA #FFFFFF'), 187, estica=(0.35, 1.3))
    return img


def vazio():
    img = nova(64, 64)
    import fim
    recolorido(img, fim.atlas(), [(0, '#030306'), (0.3, '#0E0E15'), (0.55, '#2A2C3A'), (0.78, '#8E93A6'), (0.92, '#E6EAF4'), (1, '#FFFFFF')], 1.0)
    casca = _hs('#BDBBBC #D2D0CE #E2E0DB #ECE9E2 #F8F6F0')
    negro = _hs('#040407 #08080D #0D0D14 #14151E')
    bloco(img, 32, 0, 16, 16, casca, 191)
    rachas(img, 32, 0, 16, 16, _h('#1A1A24'), 192, 0.016, 0.28, _h('#8E8D94'))
    bloco(img, 48, 0, 16, 16, negro, 193, _h('#2A2C3A'), 0.05)
    bloco(img, 32, 16, 16, 16, _hs('#E8EEFA #F6F9FF #FFFFFF'), 194)
    bloco(img, 48, 16, 16, 16, _hs('#1A1B26 #242632 #30333F #3E4150'), 195, _h('#8E93A6'), 0.05)
    # tentáculo: negro, com um fio de luz fria numa das quinas e a ponta esfumada
    tira(img, 0, 32, 16, 32, [(0, '#2E3140'), (0.25, '#12131B'), (0.7, '#08080D'), (1, '#050509')], 196, relevo=0.02, ruido=0.2)
    for y in range(32, 64):
        for x in (0, 4, 8, 12):
            if (y * 5 + x) % 11 < 8:
                img.set(x, y, list(_h('#3A3E50' if y % 7 else '#6A7088')) + [255])
    tira(img, 16, 32, 16, 32, [(0, '#F8F6F0'), (0.5, '#E6E3DC'), (0.85, '#B9B7B8'), (0.95, '#4A4A56'), (1, '#0D0D14')], 197, relevo=0.10)
    # a máscara: casca lisa, dois olhos vazados e a rachadura que desce da testa
    bloco(img, 32, 32, 32, 32, casca[1:], 198)
    r = Ruido(199)
    for y in range(32):
        for x in range(32):
            olho = ((abs(x - 15.5) - 8.0) / 3.4) ** 2 + ((y - 17.0) / 5.6) ** 2
            fenda = abs(x - (18.5 + 2.6 * math.sin(y * 0.55) + (r.aleat(3, y) - 0.5) * 1.6))
            if olho < 1:
                img.set(32 + x, 32 + y, list(_h('#040407')) + [255])
            elif y > 12 and fenda < 0.4 + (y - 12) * 0.05:
                img.set(32 + x, 32 + y, list(_h('#08080D')) + [255])
            elif olho < 1.35 or (y > 12 and fenda < 1.4 + (y - 12) * 0.05):
                img.set(32 + x, 32 + y, list(_h('#A9A8AE')) + [255])
    return img


FOLHAS = {'magma': magma, 'permafrost': permafrost, 'storm': storm, 'decay': decay, 'ether': ether, 'abyssal': abyssal,
          'phyrexian': phyrexian, 'hollow': hollow, 'tornado': tornado, 'void': vazio}


# ============================================================================ tiro carregado (16x16)

TIROS = {
    'magma': ('#3A2420 #8E1C08 #FF5E12 #FFB43A #FFF0A0', 0.30),
    'permafrost': ('#5C9FCB #8ECBEB #BCE6F8 #E4F8FF #FFFFFF', 0.30),
    'storm': ('#464D74 #6A749E #8A95BE #A8B2D6 #CDD4EC', 0.24),
    'decay': ('#2A241C #4C4630 #6E6A3A #94904E #C2BE80', 0.32),
    'ether': ('#050409 #0A0810 #13101C #1E1A2C #2C2640', 0.40),
    'abyssal': ('#081028 #123066 #1B4F9C #3F9AE0 #A8F0FF', 0.26),
    'phyrexian': ('#0A060A #160C12 #2A1018 #4A1824 #7A2A38', 0.30),
    'hollow': ('#FFD8D8 #FFE8E6 #FFF4F2 #FFFFFF #FFFFFF', 0.34),
    'tornado': ('#A9BCCD #C6D5E0 #E0EAF1 #F6FAFC #FFFFFF', 0.24),
    'void': ('#030305 #06060A #0B0B11 #14151E #232532', 0.30),
}


def tiro(forma):
    img = nova(16, 16)
    cores, escala = TIROS[forma]
    cores = _hs(cores)
    r = Ruido(300 + FORMAS.index(forma))
    for y in range(16):
        for x in range(16):
            k = r.fbm(x * escala, y * escala, 3)
            k = clamp((k - 0.5) * 2.4 + 0.5 + (r.aleat(x, y) - 0.5) * 0.18)
            cor = cores[min(4, int(k * 5))]
            img.set(x, y, list(cor) + [255])
    if forma == 'magma':
        rachas(img, 0, 0, 16, 16, _h('#FFE27A'), 311, 0.03, 0.3)
    elif forma == 'ether':
        rachas(img, 0, 0, 16, 16, _h('#46F0C8'), 312, 0.022, 0.26)
    elif forma == 'phyrexian':
        for i in range(5):
            img.set(3 + i % 3, 2 + i, list(_h('#8C7C8C')) + [255])
    elif forma == 'storm':
        rachas(img, 0, 0, 16, 16, _h('#EEF3FF'), 313, 0.012, 0.2)
    return img


# ============================================================================ resíduos no chão

def cristal():
    """Folha 16x16 do cristal de Ether: três prismas lado a lado, da ponta acesa à base negra."""
    img = nova(16, 16)
    r = Ruido(331)
    deg = Degrade([(0.0, _h('#E4FFF4')), (0.18, _h('#6CFFC0')), (0.45, _h('#22A8A4')), (0.75, _h('#1C1E34')), (1.0, _h('#0A080F'))])
    for y in range(16):
        for x in range(16):
            cor = deg(clamp((y + 0.5) / 16 + (r.aleat(x, y) - 0.5) * 0.14))
            if x % 4 == 0:
                cor = arte.clarear(cor, 0.22)
            elif x % 4 == 3:
                cor = arte.escurecer(cor, 0.72)
            img.set(x, y, list(cor) + [255])
    return img


def oleo():
    """Poça de óleo reluzente (16x16): preta, com o brilho furta-cor e a borda recortada."""
    img = nova(16, 16)
    r = Ruido(341)
    for y in range(16):
        for x in range(16):
            d = max(abs(x - 7.5), abs(y - 7.5)) + (r.valor(x * 0.5, y * 0.5) - 0.5) * 5
            if d > 8.4:
                continue
            k = r.fbm(x * 0.24, y * 0.24, 3)
            cor = lerp_cor(_h('#0A070B'), _h('#241A26'), clamp((k - 0.3) * 1.6))
            faixa = abs(k - 0.52)
            if faixa < 0.02:
                cor = _h('#8A7690')
            elif faixa < 0.05:
                cor = _h('#4A2E4A') if x > y else _h('#2C4450')
            img.set(x, y, list(cor) + [255])
    return img


def modelos(g):
    # aglomerado de cristais: cinco prismas inclinados
    prismas = [([6, 0, 6], [10, 12, 10], None), ([2.5, 0, 7], [5.5, 8, 10], ('z', 22.5)), ([10.5, 0, 6], [13.5, 9, 9], ('z', -22.5)),
               ([7, 0, 2.5], [9.5, 7, 5], ('x', -22.5)), ([6.5, 0, 10.8], [9, 6, 13.3], ('x', 22.5))]
    e = []
    for i, (de, ate, giro) in enumerate(prismas):
        w = min(4, round(ate[0] - de[0]))
        h = ate[1]
        lado = [i % 3 * 4, 0, i % 3 * 4 + w, 16]
        caixa = {'from': de, 'to': ate, 'faces': {f: {'uv': lado, 'texture': '#crystal'} for f in ('north', 'south', 'east', 'west')}}
        caixa['faces']['up'] = {'uv': [0, 0, w, 2], 'texture': '#crystal'}
        if giro:
            caixa['rotation'] = {'origin': [(de[0] + ate[0]) / 2, 0, (de[2] + ate[2]) / 2], 'axis': giro[0], 'angle': giro[1]}
        e.append(caixa)
        # ponta mais fina
        q = 0.8
        ponta = {'from': [de[0] + q, h, de[2] + q], 'to': [ate[0] - q, h + 2, ate[2] - q],
                 'faces': {f: {'uv': [lado[0], 0, lado[0] + 2, 2], 'texture': '#crystal'} for f in ('north', 'south', 'east', 'west', 'up')}}
        if giro:
            ponta['rotation'] = dict(caixa['rotation'])
        e.append(ponta)
    g.gravar_json({'parent': 'minecraft:block/block', 'ambientocclusion': False, 'textures': {
        'particle': MOD + ':block/ether_crystal', 'crystal': MOD + ':block/ether_crystal'}, 'elements': e}, 'models/block/ether_crystal.json')
    g.gravar_json({'variants': {'': [{'model': MOD + ':block/ether_crystal', **({'y': y} if y else {})} for y in (0, 90, 180, 270)]}},
                  'blockstates/ether_crystal.json')
    g.gravar_json({'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout', 'textures': {
        'particle': MOD + ':block/oil_slick', 'oil': MOD + ':block/oil_slick'}, 'elements': [
        {'from': [0, 0.35, 0], 'to': [16, 0.35, 16], 'faces': {'up': {'uv': [0, 0, 16, 16], 'texture': '#oil'}, 'down': {'uv': [0, 16, 16, 0], 'texture': '#oil'}}}]},
        'models/block/oil_slick.json')
    g.gravar_json({'variants': {'': [{'model': MOD + ':block/oil_slick', **({'y': y} if y else {})} for y in (0, 90, 180, 270)]}},
                  'blockstates/oil_slick.json')


# ============================================================================ ícones dos efeitos (18x18)

def _contorno(img, cor):
    pintados = {(x, y) for y in range(18) for x in range(18) if img.get(x, y)[3] > 0}
    for (x, y) in pintados:
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            q = (x + dx, y + dy)
            if q not in pintados and 0 <= q[0] < 18 and 0 <= q[1] < 18:
                img.set(q[0], q[1], list(cor) + [255])


def _desenho(linhas, cores, contorno):
    """Ícone a partir de letras (16 linhas de 16, centrado em 18x18)."""
    img = nova(18, 18)
    for y, linha in enumerate(linhas):
        for x, c in enumerate(linha):
            if c != '.':
                img.set(x + 1, y + 1, list(_h(cores[c])) + [255])
    _contorno(img, _h(contorno))
    return img


def icones():
    fogo = {'a': '#8E1C08', 'b': '#FF5E12', 'c': '#FFB43A', 'd': '#FFF0A0', 'e': '#8C8C98', 'f': '#C0C0CC'}
    molten = _desenho(['................', '..eeeeffffee....', '..effffffffe....', '..efffffffbb....', '..effffffbbcb...', '..eeffffbbccb...', '...efffbbcddb...',
                       '...eeffbcddcb...', '....eefbbccbb...', '.....eeebbbb....', '........bcb.....', '........bcb.....', '........bb......', '.......abba.....',
                       '......abccba....', '.......abba.....'], fogo, '#3A1410')
    podre = {'a': '#37332A', 'b': '#5E5A38', 'c': '#8A8650', 'd': '#CFC4A2', 'e': '#EDE6CC', 'f': '#5A1A18'}
    decay = _desenho(['................', '....ddeeedd.....', '...deeeeeeed....', '..deeeeeeeedd...', '..deeeeeeeddc...', '..deaaeeaadcb...', '..deaaeeaadbb...',
                      '..deeeaeeedbb...', '...deeeeedbb....', '....dedededb....', '....dadadabb....', '......b..cbb....', '.....cb...bc....', '......b....b....',
                      '.....fb....c....', '................'], podre, '#1E1A14')
    eter = {'a': '#0C0A12', 'b': '#1D1928', 'c': '#2FE8D8', 'd': '#7CFFB0', 'e': '#EAFFF8', 'f': '#A86BFF'}
    ether = _desenho(['.......d........', '......dd........', '..c...bdc....d..', '..cc..bdc...dd..', '..bcc.bbcc..dc..', '...bc.abcc.bdc..', '...bbcabbcbbc...',
                      '....bbaabbbbc...', '....babccbabb...', '...ab.cddc.ba...', '...a.cdeedc.a...', '...a.cdeedc.a...', '...ab.cddc.ba...', '....bbafffabb...',
                      '.....aabbbaa....', '.......aa.......'], eter, '#07060B')
    abismo = {'a': '#0A1230', 'b': '#1B4F9C', 'c': '#3F9AE0', 'd': '#8CF0FF', 'e': '#E8FFFF'}
    pressao = _desenho(['....bccccccb....', '..bcdd....ddcb..', '.bc....bb....cb.', '......bccb......', '......bccb......', '...b..bccb..b...', '...cb.bddb.bc...',
                        '...bccbddbccb...', '....bcdeedcb....', '.....bdeedb.....', '......bddb......', '.......bb.......', '................', '..acccccccccca..',
                        '..abbbbbbbbbba..', '................'], abismo, '#060A1A')
    oleo_ = {'a': '#0C070B', 'b': '#241A26', 'c': '#7E1428', 'd': '#F5EFE7', 'e': '#8A7690'}
    phy = _desenho(['.......dd.......', '.......dd.......', '....dddddddd....', '...ddd.dd.ddd...', '..dd...dd...dd..', '..dd...dd...dd..', '..dd...dd...dd..',
                    '..dd...dd...dd..', '...ddd.dd.ddd...', '....dddddddd....', '.b.....dd.....b.', '.bb....dd..b..b.', '.beb.bbaabbbbbb.', '.bbbbbbaabbeebb.',
                    '..bbeebbbbbbbb..', '................'], oleo_, '#0C070B')
    vazio_ = {'a': '#06060A', 'b': '#14151E', 'c': '#2E3140', 'd': '#FFFFFF', 'e': '#C4CCE0'}
    oco = _desenho(['..a..........a..', '.ab..........ba.', '.ab..........ba.', '.abb........bba.', '..abb.aaaa.bba..', '..aabbbbbbbbaa..', '...abbbbbbbba...',
                    '...abddbbddba...', '...abddbbddba...', '...abedbbdeba...', '...aabbbbbbaa...', '....aabbbbaa....', '...a.abbbba.a...', '..ab..abba..ba..',
                    '..a..ab.ba...a..', '.....a...a......'], vazio_, '#8E93A6')
    return {'hollowed': oco, 'molten': molten, 'decay': decay, 'ether_corruption': ether, 'abyssal_pressure': pressao, 'phyresis': phy}


def gerar_todos(gravar):
    for forma in FORMAS:
        gravar(FOLHAS[forma](), 'models/ascended/' + forma)
        gravar(tiro(forma), 'entity/ascended_shot/' + forma)
    gravar(cristal(), 'block/ether_crystal')
    gravar(oleo(), 'block/oil_slick')
    for nome, img in icones().items():
        gravar(img, 'mob_effect/' + nome)


def _conferencia():
    """Tudo numa imagem só, ampliado."""
    folha = nova(5 * 260 + 8, 2 * 260 + 180, (60, 60, 66, 255))
    for i, forma in enumerate(FORMAS):
        arte.colar(folha, arte.escalar(FOLHAS[forma](), 4), 4 + (i % 5) * 260, 4 + (i // 5) * 260)
        arte.colar(folha, arte.escalar(tiro(forma), 4), 4 + i * 70, 526)
    for i, img in enumerate(list(icones().values())):
        arte.colar(folha, arte.escalar(img, 4), 4 + i * 80, 600)
    arte.colar(folha, arte.escalar(cristal(), 4), 440, 600)
    arte.colar(folha, arte.escalar(oleo(), 4), 520, 600)
    from pngio import write_png
    destino = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'build', 'assets-preview')
    os.makedirs(destino, exist_ok=True)
    write_png(folha, os.path.join(destino, 'transcendidos.png'))


if __name__ == '__main__':
    gerar_todos(lambda img, rel: arte.salvar(arte.quantizar(img), rel))
    _conferencia()
    print('%d texturas' % len(arte.GERADOS))
