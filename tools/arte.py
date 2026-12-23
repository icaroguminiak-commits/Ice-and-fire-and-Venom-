"""Utilitários de arte compartilhados pelos scripts de assets (Python puro, sem PIL).

- leitura das texturas do Ice and Fire direto do jar (com suporte extra a PNG de paleta com 1/2/4 bits,
  que o pngio.py não decodifica);
- matemática de cor (RGB <-> HSV, luminância, interpolação, mapa de degradê);
- operações simples de imagem (escala por vizinho mais próximo, colagem, desenho de primitivas);
- caminhos do projeto.
"""
import math
import os
import struct
import sys
import zipfile
import zlib

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from pngio import Image, read_png, write_png  # noqa: E402

RAIZ = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
JAR_IAF = os.path.join(RAIZ, 'libs', 'iceandfire-2.1.13.jar')
ASSETS = os.path.join(RAIZ, 'src', 'main', 'resources', 'assets', 'poisondragons')
PREFIXO_IAF = 'assets/iceandfire/'

# Variantes de veneno (cópia de PoisonVariant.java): dorso, ventre, desenho, olhos
VARIANTES = [
    ('jade', 0x9BE06A, 0xC9EE7E, 0x3E7A2C, 0xE6FF5A),
    ('peridot', 0xB8E255, 0xDDF07A, 0x4E7F25, 0xF4FF66),
    ('chartreuse', 0xD5E048, 0xEEF08A, 0x66802A, 0xFFF46A),
    ('sulfur', 0xEFD93C, 0xFFF0A0, 0x8A7A22, 0xB8FF4A),
]
NOMES_VARIANTES = [v[0] for v in VARIANTES]
# Variante do raio usada como fonte para cada variante de veneno (mesma ordem)
FONTE_RAIO = {'jade': 'electric', 'peridot': 'amythest', 'chartreuse': 'copper', 'sulfur': 'black'}


def rgb(hexa):
    return ((hexa >> 16) & 255, (hexa >> 8) & 255, hexa & 255)


def variante(nome):
    for v in VARIANTES:
        if v[0] == nome:
            return {'id': v[0], 'primary': rgb(v[1]), 'secondary': rgb(v[2]), 'pattern': rgb(v[3]), 'eye': rgb(v[4])}
    raise KeyError(nome)


# ---------------------------------------------------------------- leitura do jar

_zip = None


def _jar():
    global _zip
    if _zip is None:
        _zip = zipfile.ZipFile(JAR_IAF)
    return _zip


def bytes_iaf(caminho):
    """Lê um arquivo do jar do Ice and Fire; caminho relativo a assets/iceandfire/."""
    return _jar().read(PREFIXO_IAF + caminho)


def existe_iaf(caminho):
    try:
        _jar().getinfo(PREFIXO_IAF + caminho)
        return True
    except KeyError:
        return False


def _ler_png_paleta_baixa(data):
    """Decodificador mínimo para PNG de paleta (tipo 3) com 1, 2 ou 4 bits, sem entrelaçamento."""
    pos = 8
    idat = b''
    paleta, trns = None, None
    w = h = prof = tipo = 0
    while pos < len(data):
        n, = struct.unpack('>I', data[pos:pos + 4])
        tipo_chunk = data[pos + 4:pos + 8]
        corpo = data[pos + 8:pos + 8 + n]
        pos += 12 + n
        if tipo_chunk == b'IHDR':
            w, h, prof, tipo, _, _, _ = struct.unpack('>IIBBBBB', corpo)
        elif tipo_chunk == b'PLTE':
            paleta = [tuple(corpo[i:i + 3]) for i in range(0, len(corpo), 3)]
        elif tipo_chunk == b'tRNS':
            trns = corpo
        elif tipo_chunk == b'IDAT':
            idat += corpo
    if tipo != 3 or prof not in (1, 2, 4):
        raise ValueError('formato inesperado')
    passo = (w * prof + 7) // 8
    bruto = zlib.decompress(idat)
    anterior = bytearray(passo)
    px = []
    i = 0
    for _ in range(h):
        filtro = bruto[i]
        linha = bytearray(bruto[i + 1:i + 1 + passo])
        i += 1 + passo
        for x in range(passo):
            a = linha[x - 1] if x >= 1 else 0
            b = anterior[x]
            c = anterior[x - 1] if x >= 1 else 0
            if filtro == 1:
                linha[x] = (linha[x] + a) & 255
            elif filtro == 2:
                linha[x] = (linha[x] + b) & 255
            elif filtro == 3:
                linha[x] = (linha[x] + ((a + b) >> 1)) & 255
            elif filtro == 4:
                p = a + b - c
                pa, pb, pc = abs(p - a), abs(p - b), abs(p - c)
                linha[x] = (linha[x] + (a if pa <= pb and pa <= pc else (b if pb <= pc else c))) & 255
        anterior = linha
        mascara = (1 << prof) - 1
        for x in range(w):
            bit = x * prof
            idx = (linha[bit // 8] >> (8 - prof - bit % 8)) & mascara
            r, g, b = paleta[idx]
            al = trns[idx] if trns is not None and idx < len(trns) else 255
            px.append([r, g, b, al])
    return Image(w, h, px)


def decodificar(data):
    try:
        return read_png(data)
    except ValueError:
        return _ler_png_paleta_baixa(data)


def iaf(caminho):
    """Imagem do Ice and Fire; caminho como 'textures/item/scales_electric.png'."""
    return decodificar(bytes_iaf(caminho))


def tex_iaf(caminho):
    """Atalho: caminho relativo a textures/ sem extensão, ex. 'item/scales_electric'."""
    return iaf('textures/' + caminho + '.png')


# ---------------------------------------------------------------- gravação

GERADOS = []


def salvar(img, relativo):
    """Grava em assets/poisondragons/textures/<relativo>.png e registra na lista de gerados."""
    caminho = os.path.join(ASSETS, 'textures', *(relativo + '.png').split('/'))
    write_png(img, caminho)
    GERADOS.append(relativo)
    return caminho


def salvar_bytes(conteudo, relativo_assets):
    caminho = os.path.join(ASSETS, *relativo_assets.split('/'))
    os.makedirs(os.path.dirname(caminho), exist_ok=True)
    with open(caminho, 'wb') as f:
        f.write(conteudo)
    return caminho


# ---------------------------------------------------------------- cor

def clamp(v, lo=0.0, hi=1.0):
    return lo if v < lo else hi if v > hi else v


def lerp(a, b, t):
    return a + (b - a) * t


def lerp_cor(c1, c2, t):
    return tuple(lerp(c1[i], c2[i], t) for i in range(3))


def lum(r, g, b):
    """Luminância perceptual simples (0..255)."""
    return 0.299 * r + 0.587 * g + 0.114 * b


def rgb_hsv(r, g, b):
    r, g, b = r / 255.0, g / 255.0, b / 255.0
    mx, mn = max(r, g, b), min(r, g, b)
    d = mx - mn
    if d == 0:
        h = 0.0
    elif mx == r:
        h = ((g - b) / d) % 6
    elif mx == g:
        h = (b - r) / d + 2
    else:
        h = (r - g) / d + 4
    h *= 60
    s = 0.0 if mx == 0 else d / mx
    return h, s, mx


def hsv_rgb(h, s, v):
    h = h % 360
    c = v * s
    x = c * (1 - abs((h / 60) % 2 - 1))
    m = v - c
    if h < 60:
        r, g, b = c, x, 0
    elif h < 120:
        r, g, b = x, c, 0
    elif h < 180:
        r, g, b = 0, c, x
    elif h < 240:
        r, g, b = 0, x, c
    elif h < 300:
        r, g, b = x, 0, c
    else:
        r, g, b = c, 0, x
    return ((r + m) * 255, (g + m) * 255, (b + m) * 255)


def escurecer(c, f):
    return tuple(v * f for v in c)


def clarear(c, t):
    """Mistura com branco (t=0 nada, t=1 branco)."""
    return tuple(v + (255 - v) * t for v in c)


class Degrade:
    """Mapa de degradê: lista de (posição 0..1, cor RGB). Avalia por interpolação linear."""

    def __init__(self, paradas):
        self.p = sorted(paradas)

    def __call__(self, t):
        t = clamp(t)
        p = self.p
        if t <= p[0][0]:
            return p[0][1]
        for i in range(1, len(p)):
            if t <= p[i][0]:
                a, b = p[i - 1], p[i]
                u = (t - a[0]) / (b[0] - a[0]) if b[0] > a[0] else 0
                # suavização leve para transições menos lineares
                u = u * u * (3 - 2 * u) * 0.5 + u * 0.5
                return lerp_cor(a[1], b[1], u)
        return p[-1][1]


def degrade_variante(v, escuro=None, claro=None):
    """Degradê padrão de uma variante: quase preto esverdeado → desenho → dorso → ventre → realce."""
    pat, pri, sec = v['pattern'], v['primary'], v['secondary']
    escuro = escuro or escurecer(pat, 0.32)
    claro = claro or clarear(sec, 0.55)
    return Degrade([(0.0, escuro), (0.30, pat), (0.62, pri), (0.84, sec), (1.0, claro)])


# ---------------------------------------------------------------- análise e recoloração

def faixa_lum(img, filtro=None):
    """Luminância mínima e máxima (percentis 2 e 98) dos pixels opacos (filtro opcional por pixel)."""
    vals = []
    for p in img.px:
        if p[3] < 8:
            continue
        if filtro and not filtro(p):
            continue
        vals.append(lum(p[0], p[1], p[2]))
    if not vals:
        return 0, 255
    vals.sort()
    lo = vals[int(len(vals) * 0.02)]
    hi = vals[min(len(vals) - 1, int(len(vals) * 0.98))]
    if hi - lo < 1:
        hi = lo + 1
    return lo, hi


def mapear(img, deg, lo=None, hi=None, gama=1.0, filtro=None, manter=None, mistura=1.0):
    """Recolore img com o degradê deg preservando luminância relativa e alfa.

    filtro(p) -> True para pixels que devem ser recoloridos (os demais ficam como estão).
    manter(p) -> fração 0..1 da cor original a preservar (ex.: realces metálicos).
    """
    if lo is None or hi is None:
        lo2, hi2 = faixa_lum(img, filtro)
        lo = lo2 if lo is None else lo
        hi = hi2 if hi is None else hi
    out = img.copy()
    for i, p in enumerate(img.px):
        if p[3] == 0:
            continue
        if filtro and not filtro(p):
            continue
        t = clamp((lum(p[0], p[1], p[2]) - lo) / (hi - lo))
        if gama != 1.0:
            t = t ** gama
        c = deg(t)
        k = manter(p) if manter else 0.0
        k = clamp(k)
        m = mistura * (1 - k)
        out.px[i] = [p[0] + (c[0] - p[0]) * m, p[1] + (c[1] - p[1]) * m, p[2] + (c[2] - p[2]) * m, p[3]]
    return out


def saturacao(p):
    return rgb_hsv(p[0], p[1], p[2])[1]


def matiz(p):
    return rgb_hsv(p[0], p[1], p[2])[0]


def eh_cinza(p, lim=0.12):
    return saturacao(p) < lim


def dist_matiz(a, b):
    d = abs(a - b) % 360
    return min(d, 360 - d)


def girar_matiz(img, graus, filtro=None, sat=1.0, val=1.0):
    out = img.copy()
    for i, p in enumerate(img.px):
        if p[3] == 0 or (filtro and not filtro(p)):
            continue
        h, s, v = rgb_hsv(p[0], p[1], p[2])
        r, g, b = hsv_rgb(h + graus, clamp(s * sat), clamp(v * val))
        out.px[i] = [r, g, b, p[3]]
    return out


def tingir(img, cor, forca=1.0, filtro=None, preservar_lum=True):
    """Tinge img mantendo a luminância (modo 'cor' simplificado)."""
    out = img.copy()
    lc = max(1.0, lum(*cor))
    for i, p in enumerate(img.px):
        if p[3] == 0 or (filtro and not filtro(p)):
            continue
        l = lum(p[0], p[1], p[2])
        if preservar_lum:
            alvo = tuple(clamp(c * l / lc, 0, 255) for c in cor)
            # quando a cor estoura, mistura com branco para manter a luminância
            falta = l - lum(*alvo)
            if falta > 0:
                alvo = tuple(clamp(v + falta, 0, 255) for v in alvo)
        else:
            alvo = cor
        out.px[i] = [lerp(p[0], alvo[0], forca), lerp(p[1], alvo[1], forca), lerp(p[2], alvo[2], forca), p[3]]
    return out


# ---------------------------------------------------------------- imagem

def nova(w, h, cor=(0, 0, 0, 0)):
    return Image(w, h, [list(cor) for _ in range(w * h)])


def escalar(img, k):
    out = nova(img.w * k, img.h * k)
    for y in range(out.h):
        sy = y // k
        for x in range(out.w):
            out.px[y * out.w + x] = list(img.px[sy * img.w + x // k])
    return out


def colar(dest, src, ox, oy, fundo_alfa=True):
    """Cola src em dest com composição alfa simples."""
    for y in range(src.h):
        dy = oy + y
        if dy < 0 or dy >= dest.h:
            continue
        for x in range(src.w):
            dx = ox + x
            if dx < 0 or dx >= dest.w:
                continue
            s = src.px[y * src.w + x]
            if s[3] == 0:
                continue
            d = dest.px[dy * dest.w + dx]
            a = s[3] / 255.0
            if not fundo_alfa or a >= 1:
                dest.px[dy * dest.w + dx] = list(s)
            else:
                oa = d[3] / 255.0
                na = a + oa * (1 - a)
                if na <= 0:
                    continue
                dest.px[dy * dest.w + dx] = [
                    (s[0] * a + d[0] * oa * (1 - a)) / na,
                    (s[1] * a + d[1] * oa * (1 - a)) / na,
                    (s[2] * a + d[2] * oa * (1 - a)) / na,
                    na * 255]


def misturar_px(img, x, y, cor, a):
    """Pinta (x, y) com cor RGB e opacidade a (0..1) sobre o que já existe."""
    if x < 0 or y < 0 or x >= img.w or y >= img.h or a <= 0:
        return
    d = img.px[y * img.w + x]
    oa = d[3] / 255.0
    na = a + oa * (1 - a)
    if na <= 0:
        return
    img.px[y * img.w + x] = [
        (cor[0] * a + d[0] * oa * (1 - a)) / na,
        (cor[1] * a + d[1] * oa * (1 - a)) / na,
        (cor[2] * a + d[2] * oa * (1 - a)) / na,
        na * 255]


def ret(img, x0, y0, x1, y1, cor):
    for y in range(max(0, y0), min(img.h, y1)):
        for x in range(max(0, x0), min(img.w, x1)):
            img.px[y * img.w + x] = list(cor) if len(cor) == 4 else [cor[0], cor[1], cor[2], 255]


def quantizar(img, passos=1):
    """Arredonda canais para inteiros (e opcionalmente para múltiplos de passos)."""
    for p in img.px:
        for i in range(4):
            v = int(round(clamp(p[i], 0, 255)))
            if passos > 1 and i < 3:
                v = int(round(v / passos) * passos)
            p[i] = max(0, min(255, v))
    return img


class Ruido:
    """Ruído de valor 2D determinístico (sem random global), com oitavas."""

    def __init__(self, semente=1):
        self.s = semente

    def _h(self, x, y):
        n = (x * 374761393 + y * 668265263 + self.s * 2147483647) & 0xffffffff
        n = ((n ^ (n >> 13)) * 1274126177) & 0xffffffff
        return ((n ^ (n >> 16)) & 0xffff) / 65535.0

    def valor(self, x, y):
        x0, y0 = math.floor(x), math.floor(y)
        fx, fy = x - x0, y - y0
        fx = fx * fx * (3 - 2 * fx)
        fy = fy * fy * (3 - 2 * fy)
        a = self._h(x0, y0)
        b = self._h(x0 + 1, y0)
        c = self._h(x0, y0 + 1)
        d = self._h(x0 + 1, y0 + 1)
        return lerp(lerp(a, b, fx), lerp(c, d, fx), fy)

    def fbm(self, x, y, oitavas=4):
        tot, amp, freq, norm = 0.0, 1.0, 1.0, 0.0
        for _ in range(oitavas):
            tot += self.valor(x * freq, y * freq) * amp
            norm += amp
            amp *= 0.5
            freq *= 2.0
        return tot / norm

    def aleat(self, i, j=0):
        return self._h(i * 7 + 13, j * 11 + 5)
