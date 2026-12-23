"""Gera TODAS as texturas do Poison Dragons a partir dos assets de RAIO do Ice and Fire (libs/iceandfire-2.1.13.jar).

Uso (na raiz do projeto): python tools/gerar_texturas.py

Saída: src/main/resources/assets/poisondragons/textures/{item,block,models,particle,mob_effect,gui}/...
Determinístico: rodar de novo produz os mesmos arquivos.

Ideia geral: as texturas do raio são recoloridas por um "mapa de degradê" que preserva a luminância relativa de cada
pixel (escuro → cor do desenho, meio → dorso, claro → ventre) e mantém alfa. Pixels que não são escama/metal/brilho
(alças de madeira, rolhas, vidro, ossos, molduras cinza) são filtrados por matiz/saturação e ficam como estão.
A arte nova (ovo cruzado, partículas, ícone do efeito) fica em desenhos.py; os itens de genética, em dna.py.
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import arte  # noqa: E402
from arte import (Degrade, Image, clamp, lerp, lum, rgb_hsv, hsv_rgb, mapear, tex_iaf, salvar, quantizar,  # noqa: E402
                  variante, NOMES_VARIANTES, FONTE_RAIO, faixa_lum, nova, colar, Ruido, misturar_px)
import desenhos  # noqa: E402
import carinho  # noqa: E402
import dna  # noqa: E402
import esmeralda  # noqa: E402
import sculk  # noqa: E402

# ============================================================================ paletas

# aço dracônico de veneno: metal claro esverdeado-amarelado (o do raio é lilás, o de fogo rosado, o de gelo azul)
PAL_ACO = Degrade([
    (0.00, (22, 34, 10)),
    (0.20, (58, 84, 24)),
    (0.42, (110, 146, 46)),
    (0.62, (164, 196, 80)),
    (0.80, (208, 230, 130)),
    (1.00, (246, 255, 210)),
])


def _dessaturar(deg, f):
    """Envolve um degradê puxando cada cor em direção ao cinza de mesma luminância (fração f)."""
    def g(t):
        c = deg(t)
        l = lum(*c)
        return tuple(ch + (l - ch) * f for ch in c)
    return g


# o aço precisa parecer metal: um pouco menos saturado que as escamas
PAL_ACO = _dessaturar(PAL_ACO, 0.25)
# tecido/correias escuras da armadura do dragão (magenta-escuro no raio)
PAL_TECIDO = Degrade([(0.0, (14, 26, 6)), (0.5, (38, 66, 12)), (1.0, (74, 112, 22))])
# brilho/líquido tóxico (sopro, núcleo da forja, carga, gemas)
PAL_BRILHO = Degrade([
    (0.00, (34, 62, 8)),
    (0.25, (84, 140, 16)),
    (0.52, (152, 206, 30)),
    (0.76, (214, 240, 72)),
    (1.00, (252, 255, 196)),
])
# sangue de dragão de veneno: líquido verde-amarelado claro
PAL_SANGUE = Degrade([
    (0.00, (98, 158, 18)),
    (0.40, (156, 210, 34)),
    (0.75, (206, 236, 70)),
    (1.00, (244, 252, 160)),
])
# coração: verde vivo com realces amarelos
PAL_CORACAO = Degrade([
    (0.00, (24, 40, 10)),
    (0.25, (58, 100, 18)),
    (0.55, (118, 170, 30)),
    (0.80, (186, 220, 60)),
    (1.00, (240, 248, 150)),
])
# carne: rosada-amarelada doentia (carne crua com veios verde-amarelos)
PAL_CARNE = Degrade([
    (0.00, (36, 46, 12)),
    (0.25, (98, 118, 34)),
    (0.52, (168, 182, 74)),
    (0.78, (214, 218, 130)),
    (1.00, (242, 240, 188)),
])
# ensopado: caldo verde-amarelado
PAL_ENSOPADO = Degrade([
    (0.00, (76, 116, 20)),
    (0.45, (136, 182, 36)),
    (0.80, (192, 222, 66)),
    (1.00, (228, 244, 132)),
])
# cristal de invocação: gema verde-amarela
PAL_CRISTAL = Degrade([
    (0.00, (18, 36, 8)),
    (0.22, (46, 90, 14)),
    (0.50, (116, 180, 22)),
    (0.78, (196, 236, 58)),
    (1.00, (250, 255, 188)),
])
# tijolos da forja de veneno: pedra escura esverdeada (musgo/oliva)
PAL_TIJOLO = Degrade([
    (0.00, (22, 28, 16)),
    (0.30, (44, 56, 30)),
    (0.60, (70, 86, 44)),
    (0.85, (98, 114, 62)),
    (1.00, (124, 140, 82)),
])
# osso do crânio: osso pálido levemente esverdeado
PAL_OSSO = Degrade([
    (0.00, (30, 32, 20)),
    (0.30, (86, 90, 62)),
    (0.60, (150, 156, 114)),
    (0.85, (204, 210, 166)),
    (1.00, (234, 238, 206)),
])
# blocos contaminados (blighted)
PAL_TERRA = Degrade([(0.0, (20, 18, 12)), (0.35, (46, 42, 28)), (0.70, (76, 70, 48)), (1.0, (108, 102, 72))])
PAL_GRAMA = Degrade([(0.0, (42, 44, 22)), (0.35, (80, 86, 40)), (0.70, (118, 124, 60)), (1.0, (156, 158, 88))])
PAL_PEDRA = Degrade([(0.0, (32, 34, 28)), (0.35, (66, 70, 58)), (0.70, (104, 108, 92)), (1.0, (144, 148, 126))])
PAL_CAMINHO = Degrade([(0.0, (46, 44, 22)), (0.40, (90, 86, 44)), (0.75, (130, 126, 68)), (1.0, (166, 162, 98))])
# pétalas do lírio venenoso: amarelo-enxofre com base verde
PAL_PETALA = Degrade([
    (0.00, (64, 96, 10)),
    (0.30, (168, 176, 20)),
    (0.62, (232, 214, 40)),
    (0.85, (252, 236, 92)),
    (1.00, (255, 250, 184)),
])

MATIZ_ALVO = 78  # matiz (graus) do verde-amarelo usado para tingir brancos rosados/lilases


# ============================================================================ filtros

def f_matiz(hmin, hmax, smin=0.0, smax=1.01, vmin=0.0, vmax=1.01):
    """Filtro por faixa de matiz (graus; aceita faixa que passa por 0), saturação e valor."""
    def f(p):
        h, s, v = rgb_hsv(p[0], p[1], p[2])
        if s < smin or s >= smax or v < vmin or v >= vmax:
            return False
        if hmin <= hmax:
            return hmin <= h < hmax
        return h >= hmin or h < hmax
    return f


def f_ou(*fs):
    return lambda p: any(f(p) for f in fs)


def f_e(*fs):
    return lambda p: all(f(p) for f in fs)


def f_nao(f):
    return lambda p: not f(p)


# metal/escama do raio: roxos e azuis (as alças cinza-azuladas de baixa saturação ficam de fora)
F_ROXO = f_ou(f_matiz(235, 330, smin=0.04), f_matiz(200, 235, smin=0.3))


def trocar_matiz(img, filtro, h_novo, fator_s=1.0, fator_v=1.0):
    """Troca só a matiz (mantém saturação/valor) dos pixels filtrados — para brancos tingidos de lilás/rosa."""
    out = img.copy()
    for i, p in enumerate(img.px):
        if p[3] == 0 or not filtro(p):
            continue
        h, s, v = rgb_hsv(p[0], p[1], p[2])
        r, g, b = hsv_rgb(h_novo, clamp(s * fator_s), clamp(v * fator_v))
        out.px[i] = [r, g, b, p[3]]
    return out


def faixa_familia(caminhos, filtro):
    """Faixa de luminância comum a uma família de texturas (para sombreamento consistente entre itens)."""
    vals = []
    for c in caminhos:
        im = tex_iaf(c)
        for p in im.px:
            if p[3] > 8 and filtro(p):
                vals.append(lum(p[0], p[1], p[2]))
    vals.sort()
    return vals[int(len(vals) * 0.02)], vals[int(len(vals) * 0.98)]


def frames(img):
    """Divide uma faixa vertical animada (16x64) em quadros 16x16."""
    n = img.h // img.w
    return [Image(img.w, img.w, [list(p) for p in img.px[i * img.w * img.w:(i + 1) * img.w * img.w]]) for i in range(n)]


def juntar_frames(fs):
    w = fs[0].w
    px = []
    for f in fs:
        px.extend([list(p) for p in f.px])
    return Image(w, w * len(fs), px)


def copiar_mcmeta(iaf_rel, nosso_rel):
    """Copia o .mcmeta de animação do Ice and Fire (textures/<iaf_rel>.png.mcmeta)."""
    conteudo = arte.bytes_iaf('textures/' + iaf_rel + '.png.mcmeta')
    dados = json.loads(conteudo.decode('utf-8'))
    arte.salvar_bytes((json.dumps(dados, indent=2) + '\n').encode('utf-8'), 'textures/' + nosso_rel + '.png.mcmeta')


def gravar(img, rel):
    return salvar(quantizar(img), rel)


# ============================================================================ escamas, ovos, armadura de escamas

# fonte escolhida por família (a de melhor sombreamento depois da recoloração)
FONTE_ESCAMAS_ITEM = 'copper'
FONTE_OVO_ITEM = 'copper'
FONTE_ESCAMAS_BLOCO = 'copper'
FONTE_OVO_ENTIDADE = 'copper'


def escamas_e_ovos():
    for v in NOMES_VARIANTES:
        var = variante(v)
        deg = arte.degrade_variante(var)
        gravar(mapear(tex_iaf('item/scales_' + FONTE_ESCAMAS_ITEM), deg), 'item/dragonscales_' + v)
        gravar(mapear(tex_iaf('item/dragonegg_' + FONTE_OVO_ITEM), deg, gama=0.9), 'item/dragonegg_' + v)
        gravar(mapear(tex_iaf('block/dragonscale_' + FONTE_ESCAMAS_BLOCO), deg), 'block/dragonscale_' + v)
        # ovo como entidade (modelo 64x32): ventre um pouco mais claro e manchas no tom do desenho
        gravar(mapear(tex_iaf('models/lightningdragon/egg_' + FONTE_OVO_ENTIDADE), deg, gama=0.9),
               'models/poisondragon/egg_' + v)


# armadura de escamas: a fonte "electric" tem as escamas azuis bem separadas das peças cinza (chifres/moldura)
F_ESCAMA_AZUL = f_matiz(200, 270, smin=0.25)


def armadura_escamas():
    pecas = ['helmet', 'chestplate', 'leggings', 'boots']
    # faixas comuns por família (itens / armadura vestida) para que as peças combinem entre si;
    # gama < 1 clareia: as escamas azuis da fonte são escuras e queremos a cor do dorso dominando
    lo_i, hi_i = faixa_familia(['item/armor_electric_' + p for p in pecas], F_ESCAMA_AZUL)
    lo_m, hi_m = faixa_familia(['models/armor/armor_electric', 'models/armor/armor_electric_legs'], F_ESCAMA_AZUL)
    for v in NOMES_VARIANTES:
        var = variante(v)
        deg = arte.degrade_variante(var)
        for peca in pecas:
            src = tex_iaf('item/armor_electric_' + peca)
            gravar(mapear(src, deg, filtro=F_ESCAMA_AZUL, lo=lo_i, hi=hi_i, gama=0.55), 'item/armor_%s_%s' % (v, peca))
        for sufixo in ['', '_legs']:
            src = tex_iaf('models/armor/armor_electric' + sufixo)
            gravar(mapear(src, deg, filtro=F_ESCAMA_AZUL, lo=lo_m, hi=hi_m, gama=0.55),
                   'models/armor/armor_%s%s' % (v, sufixo))


# ============================================================================ partes do dragão

def partes_dragao():
    # sangue: só o líquido roxo; vidro azulado e rolha ficam
    src = tex_iaf('item/lightning_dragon_blood')
    gravar(mapear(src, PAL_SANGUE, filtro=f_matiz(250, 310, smin=0.5)), 'item/poison_dragon_blood')

    # coração: tudo que é roxo/azul
    src = tex_iaf('item/lightning_dragon_heart')
    gravar(mapear(src, PAL_CORACAO, filtro=f_matiz(200, 330, smin=0.1)), 'item/poison_dragon_heart')

    # carne: lilás → carne pálida doentia; o osso branco fica
    src = tex_iaf('item/lightning_dragon_meat')
    gravar(mapear(src, PAL_CARNE, filtro=f_matiz(200, 300, smin=0.1)), 'item/poison_dragon_flesh')

    # crânio: osso inteiro levemente esverdeado
    src = tex_iaf('item/dragon_skull_lightning')
    gravar(mapear(src, PAL_OSSO, mistura=0.85), 'item/dragon_skull_poison')

    # ensopado: caldo roxo → verde-amarelo; tigela marrom fica
    src = tex_iaf('item/lightning_stew')
    gravar(mapear(src, PAL_ENSOPADO, filtro=f_matiz(230, 300, smin=0.2)), 'item/poison_stew')

    # cristal de invocação (vazio e com dragão)
    for suf in ['', '_active']:
        src = tex_iaf('item/summon_crystal_lightning' + suf)
        gravar(mapear(src, PAL_CRISTAL, filtro=f_matiz(230, 345, smin=0.15)), 'item/summoning_crystal_poison' + suf)


# ============================================================================ armas e aço dracônico

def espada_osso():
    src = tex_iaf('item/dragon_sword_lightning')
    # gume roxo saturado → brilho tóxico
    img = mapear(src, PAL_BRILHO, filtro=f_e(f_matiz(250, 330, smin=0.5), lambda p: p[3] > 200), lo=40, hi=110)
    # brancos rosados/lilases do centro da lâmina → brancos verde-amarelados
    img = trocar_matiz(img, f_e(f_matiz(270, 360, smin=0.03, smax=0.5, vmin=0.7), lambda p: p[3] > 200),
                       MATIZ_ALVO, fator_s=1.3)
    # aura translúcida → verde-amarelo pálido
    out = img.copy()
    for i, p in enumerate(img.px):
        if 0 < p[3] < 200:
            out.px[i] = [226, 246, 170, p[3]]
    gravar(out, 'item/dragonbone_sword_poison')


ACO_ITENS = ['ingot', 'sword', 'pickaxe', 'axe', 'shovel', 'hoe', 'helmet', 'chestplate', 'leggings', 'boots']
ACO_DRAGAO = ['head', 'neck', 'body', 'tail']
# gemas magenta da armadura de aço do raio → gemas tóxicas
F_GEMA = f_matiz(280, 345, smin=0.6)
F_METAL = f_e(F_ROXO, f_nao(F_GEMA))


def aco_draconico():
    fam = ['item/dragonsteel_lightning_' + n for n in ACO_ITENS] + \
          ['item/dragonarmor_dragonsteel_lightning_' + n for n in ACO_DRAGAO] + ['block/dragonsteel_lightning_block']
    lo, hi = faixa_familia(fam, F_METAL)

    def recolor(src):
        img = mapear(src, PAL_ACO, filtro=F_METAL, lo=lo, hi=hi, gama=0.85)
        return mapear(img, PAL_TECIDO, filtro=F_GEMA, lo=10, hi=50)

    for n in ACO_ITENS:
        gravar(recolor(tex_iaf('item/dragonsteel_lightning_' + n)), 'item/dragonsteel_poison_' + n)
    for n in ACO_DRAGAO:
        gravar(recolor(tex_iaf('item/dragonarmor_dragonsteel_lightning_' + n)), 'item/dragonarmor_dragonsteel_poison_' + n)
    gravar(recolor(tex_iaf('block/dragonsteel_lightning_block')), 'block/dragonsteel_poison_block')

    # armadura vestida (jogador) — couro marrom fica
    for suf in ['', '_legs']:
        gravar(recolor(tex_iaf('models/armor/armor_dragonsteel_lightning' + suf)),
               'models/armor/armor_dragonsteel_poison' + suf)

    # armadura de aço vestida pelo dragão (512x256)
    fam_d = ['models/lightningdragon/armor_%s_8' % n for n in ACO_DRAGAO]
    lo_d, hi_d = faixa_familia(fam_d, F_METAL)
    for n in ACO_DRAGAO:
        src = tex_iaf('models/lightningdragon/armor_%s_8' % n)
        img = mapear(src, PAL_ACO, filtro=F_METAL, lo=lo_d, hi=hi_d, gama=0.85)
        img = mapear(img, PAL_TECIDO, filtro=F_GEMA, lo=10, hi=50)
        gravar(img, 'models/poisondragon/armor_%s_poison' % n)


# ============================================================================ forja dracônica

def forja():
    tijolo_src = tex_iaf('block/dragonforge_lightning_brick')
    lo_t, hi_t = faixa_lum(tijolo_src)

    def recolor(src, brilho_ativo=True):
        """Pixels iguais ao tijolo → paleta de tijolo; demais saturados → brilho; demais (moldura) → cinza."""
        out = src.copy()
        for i, p in enumerate(src.px):
            t = tijolo_src.px[i % 256]
            h, s, v = rgb_hsv(p[0], p[1], p[2])
            if p[:3] == t[:3] or (s < 0.62 and s >= 0.12 and v < 0.62 and abs(lum(*p[:3]) - lum(*t[:3])) < 40):
                c = PAL_TIJOLO(clamp((lum(*p[:3]) - lo_t) / (hi_t - lo_t)))
            elif s >= 0.3:
                u = clamp((lum(*p[:3]) - 20) / 110.0)
                if not brilho_ativo:
                    u = u * 0.55
                c = PAL_BRILHO(u)
            else:
                # moldura clara lilás/cinza → cinza levemente esverdeado
                l = lum(*p[:3])
                c = (l * 0.97, l * 1.02, l * 0.92)
            out.px[i] = [c[0], c[1], c[2], p[3]]
        return out

    gravar(recolor(tijolo_src), 'block/dragonforge_poison_brick')
    for nome in ['brick_grill', 'core']:
        src = tex_iaf('block/dragonforge_lightning_' + nome)
        gravar(juntar_frames([recolor(f) for f in frames(src)]), 'block/dragonforge_poison_' + nome)
        copiar_mcmeta('block/dragonforge_lightning_' + nome, 'block/dragonforge_poison_' + nome)
    gravar(recolor(tex_iaf('block/dragonforge_lightning_core_disabled')), 'block/dragonforge_poison_core_disabled')
    gravar(recolor(tex_iaf('block/dragonforge_lightning_input'), brilho_ativo=False), 'block/dragonforge_poison_input')
    gravar(recolor(tex_iaf('block/dragonforge_lightning_input_active')), 'block/dragonforge_poison_input_active')

    # GUI da forja: dragão azul → dragão jade; sopro roxo → gás tóxico
    gui = tex_iaf('gui/dragonforge_lightning')
    jade = arte.degrade_variante(variante('jade'))
    out = gui.copy()
    regiao = [i for i in range(len(gui.px)) if (i // gui.w) >= 160]
    dragao = [gui.px[i] for i in regiao if f_matiz(200, 245, smin=0.15)(gui.px[i])]
    lo_d, hi_d = faixa_lum(Image(len(dragao), 1, dragao)) if dragao else (0, 255)
    for i in regiao:
        p = gui.px[i]
        if p[3] == 0:
            continue
        h, s, v = rgb_hsv(p[0], p[1], p[2])
        if 200 <= h < 245 and s >= 0.15:
            c = jade(clamp((lum(*p[:3]) - lo_d) / (hi_d - lo_d)))
        elif 245 <= h < 320 and s >= 0.25:
            c = PAL_BRILHO(clamp((lum(*p[:3]) - 40) / 120.0) * 0.9 + 0.05)
        elif 245 <= h < 320 and s >= 0.06 and v > 0.8:
            c = hsv_rgb(MATIZ_ALVO, clamp(s * 1.4), v)
        else:
            continue
        out.px[i] = [c[0], c[1], c[2], p[3]]
    gravar(out, 'gui/dragonforge_poison')


# ============================================================================ blocos contaminados e lírio

def contaminados():
    veios = tex_iaf('block/crackled_overlay')
    terra_src = tex_iaf('block/crackled_dirt')

    def com_veios(img, forca, semente):
        """Veios de peçonha (forma da rachadura do raio) em verde-amarelo, translúcidos."""
        out = img.copy()
        rn = Ruido(semente)
        for y in range(16):
            for x in range(16):
                o = veios.get((x + semente * 5) % 16, (y + semente * 3) % 16)
                # só o miolo claro das rachaduras: veios finos
                if o[3] < 180 or lum(*o[:3]) < 120 or out.get(x, y)[3] == 0:
                    continue
                l = lum(*o[:3]) / 255.0
                a = forca * (o[3] / 255.0) * (0.75 + 0.25 * rn.aleat(x, y))
                # veio: mais claro onde a rachadura original é mais clara; base mantém a sombra do bloco
                base_l = lum(*out.get(x, y)[:3]) / 255.0
                c = PAL_BRILHO(clamp(0.3 + 0.5 * l + 0.4 * base_l))
                misturar_px(out, x, y, c, clamp(a))
        return out

    def mapa_relativo(img, deg, alvo_lo, alvo_hi):
        return mapear(img, deg, lo=alvo_lo, hi=alvo_hi)

    lo_t, hi_t = faixa_lum(terra_src)
    terra = mapa_relativo(terra_src, PAL_TERRA, lo_t, hi_t)
    gravar(com_veios(terra, 0.6, 1), 'block/blighted_dirt')

    grama_top = tex_iaf('block/crackled_grass_top')
    gravar(com_veios(mapear(grama_top, PAL_GRAMA), 0.45, 2), 'block/blighted_grass_top')

    # laterais: pixels iguais à terra usam a paleta de terra; o resto (faixa de grama/caminho) a outra
    def lateral(src, deg_topo, semente):
        out = src.copy()
        lo_s, hi_s = faixa_lum(src, lambda p: True)
        for i, p in enumerate(src.px):
            if p[3] == 0:
                continue
            t = terra_src.px[i]
            if p[:3] == t[:3]:
                c = PAL_TERRA(clamp((lum(*p[:3]) - lo_t) / (hi_t - lo_t)))
            else:
                c = deg_topo(clamp((lum(*p[:3]) - lo_s) / (hi_s - lo_s)))
            out.px[i] = [c[0], c[1], c[2], p[3]]
        return com_veios(out, 0.5, semente)

    gravar(lateral(tex_iaf('block/crackled_grass_side'), PAL_GRAMA, 3), 'block/blighted_grass_side')
    gravar(lateral(tex_iaf('block/crackled_dirt_path_side'), PAL_CAMINHO, 4), 'block/blighted_dirt_path_side')
    gravar(com_veios(mapear(tex_iaf('block/crackled_dirt_path_top'), PAL_CAMINHO), 0.45, 5),
           'block/blighted_dirt_path_top')
    gravar(com_veios(mapear(tex_iaf('block/crackled_stone'), PAL_PEDRA), 0.55, 6), 'block/blighted_stone')
    gravar(com_veios(mapear(tex_iaf('block/crackled_cobblestone'), PAL_PEDRA), 0.55, 7), 'block/blighted_cobblestone')
    gravar(com_veios(mapear(tex_iaf('block/crackled_gravel'), PAL_PEDRA), 0.45, 8), 'block/blighted_gravel')

    # lírio venenoso: pétalas roxas → amarelo-enxofre; caule oliva → verde
    src = tex_iaf('block/lightning_lily')
    # pétalas usam só a metade clara da paleta (amarelo), o miolo magenta escuro vira verde
    # (o caule é trocado antes, para o filtro de matiz não pegar as pétalas já amarelas)
    img = trocar_matiz(src, f_matiz(20, 80, smin=0.1), 92, fator_s=1.1, fator_v=0.85)
    img = mapear(img, lambda t: PAL_PETALA(0.3 + 0.7 * t), filtro=f_matiz(240, 300, smin=0.2))
    img = mapear(img, PAL_PETALA, filtro=f_matiz(300, 345, smin=0.2), lo=20, hi=200)
    gravar(img, 'block/poison_lily')


# ============================================================================ entidade: carga e esqueletos

def carga_e_esqueletos():
    # carga: faíscas lilases → glóbulos de peçonha
    src = tex_iaf('models/lightningdragon/charge')
    gravar(mapear(src, PAL_BRILHO, lo=60, hi=250), 'models/poisondragon/charge')
    src = tex_iaf('models/lightningdragon/charge_core')
    img = trocar_matiz(src, f_matiz(0, 360, smin=0.02), MATIZ_ALVO, fator_s=2.2)
    gravar(img, 'models/poisondragon/charge_core')

    # esqueletos: osso com manchas fracas de peçonha verde
    for n in range(1, 6):
        src = tex_iaf('models/lightningdragon/lightning_skeleton_%d' % n)
        rn = Ruido(100 + n)
        out = src.copy()
        for y in range(src.h):
            for x in range(src.w):
                p = src.get(x, y)
                if p[3] == 0:
                    continue
                m = rn.fbm(x / 9.0, y / 9.0, 3)
                m2 = rn.fbm(x / 3.0 + 50, y / 3.0, 2)
                a = clamp((m - 0.56) * 3.2) * (0.55 + 0.45 * m2)
                if a <= 0:
                    continue
                l = lum(*p[:3]) / 255.0
                # mancha: multiplica para verde-oliva mantendo a luminância aproximada
                c = (p[0] * 0.78, min(255, p[1] * 1.02 + 6), p[2] * 0.52)
                c = (c[0] + (150 * l - c[0]) * 0.1, c[1], c[2])
                k = 0.55 * a
                out.set(x, y, [lerp(p[0], c[0], k), lerp(p[1], c[1], k), lerp(p[2], c[2], k), p[3]])
        gravar(out, 'models/poisondragon/skeleton_%d' % n)


# ============================================================================ principal

def main():
    escamas_e_ovos()
    armadura_escamas()
    partes_dragao()
    espada_osso()
    aco_draconico()
    forja()
    contaminados()
    carga_e_esqueletos()
    desenhos.gerar_todos(gravar)
    esmeralda.gerar_todos(gravar)
    dna.gerar_todos(gravar)
    carinho.gerar_todos(gravar)
    sculk.gerar_todos(gravar)
    import agua  # noqa: E402
    agua.gerar_todos(gravar)
    import bacteria  # noqa: E402
    bacteria.gerar_todos(gravar)
    import vento  # noqa: E402
    vento.gerar_todos(gravar)
    import extras  # noqa: E402  (tools/extras/*.json)
    extras.texturas(gravar)
    import acos  # noqa: E402
    acos.texturas(gravar)
    import bancada  # noqa: E402
    bancada.gerar_todos(gravar)
    import colares  # noqa: E402
    colares.gerar_todos(gravar)
    import fim  # noqa: E402
    fim.gerar_todos(gravar)
    import adocao  # noqa: E402
    adocao.gerar_todos(gravar)
    import ligas  # noqa: E402
    ligas.gerar_todos(gravar)
    import transcendidos  # noqa: E402
    transcendidos.gerar_todos(gravar)
    import laminas  # noqa: E402  (por último: anima as espadas já prontas)
    laminas.gerar_todos()
    import auras  # noqa: E402
    auras.gerar_todos()

    contagem = {}
    for rel in arte.GERADOS:
        pasta = rel.rsplit('/', 1)[0]
        contagem[pasta] = contagem.get(pasta, 0) + 1
    for pasta in sorted(contagem):
        print('%-28s %3d' % (pasta, contagem[pasta]))
    print('total: %d texturas' % len(arte.GERADOS))


if __name__ == '__main__':
    main()
