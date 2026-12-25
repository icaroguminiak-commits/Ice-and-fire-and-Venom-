"""Gera os capítulos do mod no bestiário do Ice and Fire.

    python tools/bestiario.py

Os textos estão em tools/bestiario_textos.py; aqui ficam a paginação e o desenho. O livro lê um arquivo por página dupla,
assets/iceandfire/lang/bestiary/<idioma>_0/<capítulo>_<n>.txt: cada linha de texto ocupa uma linha da folha (20 na esquerda, o
resto na direita) e linhas como <item><...> desenham por cima. As receitas saem dos JSON do mod, para nunca divergirem.

Também grava a lista de capítulos em PDBestiary.java e os títulos em tools/lang/bestiario.json.
"""
import glob
import json
import math
import os
import re
import zipfile

RAIZ = os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'))
RES = os.path.join(RAIZ, 'src/main/resources')
SAIDA = os.path.join(RES, 'assets/iceandfire/lang/bestiary')
RECEITAS = os.path.join(RES, 'data/poisondragons/recipes')
ENUM = os.path.join(RAIZ, 'src/main/java/com/glitchcat/poisondragons/registry/PDBestiary.java')
IDIOMAS = ('en_us', 'pt_br')

LARGURA = 180        # largura útil de uma linha, em pontos da fonte do jogo
ESCALA = 0.945       # o livro encolhe a fonte do jogo
LINHA = 10 * ESCALA  # altura de uma linha, na tela
COLUNAS = ((14.5, 24.0, 20), (208.0, 14.6, 21))  # x, y da primeira linha e número de linhas de cada folha
FOLHA = 170          # largura da folha, na tela

ESTREITAS = {' ': 4, 'i': 2, 'l': 3, 't': 4, 'I': 4, 'f': 5, 'k': 5, '!': 2, '"': 4, "'": 2, '(': 4, ')': 4, '*': 4, ',': 2,
             '.': 2, ':': 2, ';': 2, '[': 4, ']': 4, '|': 2, 'í': 3, 'Í': 4}

VAZIO = '\u200c'  # caractere de largura zero: o livro apara os espaços do começo da linha, mas não depois dele

TAGS = {'forge:nuggets/iron': 'minecraft:iron_nugget', 'forge:nuggets/gold': 'minecraft:gold_nugget', 'forge:ingots/iron': 'minecraft:iron_ingot',
        'forge:ingots/gold': 'minecraft:gold_ingot', 'forge:ingots/netherite': 'minecraft:netherite_ingot', 'forge:gems/emerald': 'minecraft:emerald',
        'forge:gems/diamond': 'minecraft:diamond', 'forge:string': 'minecraft:string', 'forge:glass': 'minecraft:glass',
        'minecraft:planks': 'minecraft:oak_planks', 'forge:bones/wither': 'iceandfire:witherbone', 'forge:rods/wooden': 'minecraft:stick',
        'forge:storage_blocks/scales/dragon/poison': 'poisondragons:dragonscale_jade'}


def largura(s):
    return sum(0 if c == VAZIO else ESTREITAS.get(c, 6) for c in s)


def quebra(texto):
    linhas, atual = [], ''
    for palavra in texto.split():
        junto = (atual + ' ' + palavra).strip()
        if largura(junto) > LARGURA and atual:
            linhas.append(atual)
            atual = palavra
        else:
            atual = junto
    return linhas + [atual]


class Livro:
    """Um capítulo num idioma: enche as folhas em ordem."""

    def __init__(self, nomes, itens):
        self.paginas = [[[], []]]
        self.desenhos = [[]]
        self.folha = 0
        self.nomes = nomes
        self.itens = itens

    def coluna(self):
        return self.paginas[-1][self.folha]

    def livre(self):
        return COLUNAS[self.folha][2] - len(self.coluna())

    def proxima(self):
        if self.folha == 0:
            self.folha = 1
        else:
            self.pagina()

    def pagina(self):
        if self.paginas[-1] != [[], []]:
            self.paginas.append([[], []])
            self.desenhos.append([])
        self.folha = 0

    def cabe(self, n):
        if self.livre() < n:
            self.proxima()
        assert self.livre() >= n, 'bloco de %d linhas não cabe numa folha' % n

    def texto(self, t):
        if self.coluna() and self.coluna()[-1] != '':
            if self.livre() < 4:  # o espaço e pelo menos duas linhas do parágrafo
                self.proxima()
            else:
                self.coluna().append('')
        linhas = quebra(t)
        assert '<' not in t and '>' not in t, t
        if self.livre() == 2 and len(linhas) > 1:
            self.proxima()
        while linhas:
            if self.livre() == 0:
                self.proxima()
            # não deixa uma linha sozinha no pé da folha
            if self.livre() == 1 and len(linhas) > 1:
                self.proxima()
            self.coluna().append(linhas.pop(0))

    def titulo(self, t, resto=3):
        if self.coluna():
            if self.livre() < resto + 2:
                self.proxima()
            elif self.coluna()[-1] != '':
                self.coluna().append('')
        self.coluna().append(t)

    def lista(self, linhas):
        """Linhas soltas, sem espaço entre elas."""
        for t in linhas:
            q = quebra(t)
            self.cabe(len(q))
            self.coluna().extend(q)

    def reserva(self, altura):
        """Guarda linhas em branco para um desenho e devolve o canto dele (x, y) na tela."""
        n = int(math.ceil((altura + 3) / LINHA))
        self.cabe(n)
        x, y, _ = COLUNAS[self.folha]
        topo = y + len(self.coluna()) * LINHA + (n * LINHA - altura) / 2 - 1
        self.coluna().extend([''] * n)
        return x, topo

    def cmd(self, s):
        self.desenhos[-1].append(s)

    def item(self, id, x, y, tam=16):
        id = id if ':' in id else 'poisondragons:' + id
        self.itens.add(id)
        e = tam / 16.0
        self.cmd('<item><%s 0 %d %d %.4g>' % (id, round(x / e), round(y / e), e / 2))

    def imagem(self, arquivo, x, y, u, v, w, h, escala=1.0):
        self.cmd('<image><%s %d %d %d %d %d %d %.4g>' % (arquivo, round(x / escala), round(y / escala), u, v, w, h, escala))

    def figura(self, nome, escala=1.0, legenda=None):
        import bestiario_arte
        arquivo, u, v, w, h = bestiario_arte.figura(nome)
        altura = h * escala + (LINHA if legenda else 0)
        x, y = self.reserva(altura)
        self.imagem(arquivo, x + (FOLHA - w * escala) / 2, y, u, v, w, h, escala)
        if legenda:
            self.coluna()[-1] = self.centro(legenda)

    @staticmethod
    def centro(t):
        return VAZIO + ' ' * max(0, int((FOLHA / ESCALA - largura(t)) / 8)) + t

    def fila(self, ids, tam=20):
        passo = min(tam + 5, FOLHA / len(ids))
        x, y = self.reserva(tam)
        x += (FOLHA - passo * len(ids) + passo - tam) / 2
        for i, id in enumerate(ids):
            self.item(id, x + i * passo, y, tam)

    def formula(self, ids, resultado):
        """Fila com os sinais de soma e igual entre os itens."""
        tam, passo = 20, 34
        x, y = self.reserva(24)
        todos = ids + [resultado]
        for i, id in enumerate(todos):
            self.item(id, x + 6 + i * passo, y + 2, tam)
        linha = ''
        for i in range(len(ids)):
            alvo = (6 + (i + 1) * passo - 10) / ESCALA
            sinal = '=' if i == len(ids) - 1 else '+'
            linha = linha + ' ' * max(1, int(round((alvo - largura(linha)) / 4.0))) + sinal
        self.coluna()[-2] = VAZIO + linha

    def nome(self, id):
        # nomes curtos: cabem em meia folha
        return self.nomes[id.split(':')[-1]].replace('Transcendence Alloy', 'Alloy').replace('Liga da Transcendência', 'Liga')

    def receitas(self, nomes):
        """Uma ou duas receitas lado a lado, com o nome em cima."""
        for i in range(0, len(nomes), 2):
            par = nomes[i:i + 2]
            dados = [ler_receita(n) for n in par]
            legendas = [duas(self.nome(d[0])) for d in dados]
            n = max(len(q) for q in legendas)
            e = 1.1
            grade = 50 * e
            if self.coluna() and self.coluna()[-1] != '':
                self.cabe(n + 8)
                if self.coluna():
                    self.coluna().append('')
            self.cabe(n + int(math.ceil((grade + 3) / LINHA)))
            for k in range(n):
                linha = legendas[0][k] if k < len(legendas[0]) else ''
                if len(par) == 2 and k < len(legendas[1]):
                    if not linha:
                        linha = VAZIO
                    linha += ' ' * max(1, int(round((92 - largura(linha)) / 4.0))) + legendas[1][k]
                self.coluna().append(linha)
            x, y = self.reserva(grade)
            for k, (saida, ingredientes) in enumerate(dados):
                gx = x + k * 87
                self.imagem('drawings_0.png', gx, y, 389, 1, 50, 50, e)
                for c, ing in enumerate(ingredientes):
                    if ing:
                        self.item(ing, gx + 3.2 * e + (c % 3) * 16 * e, y + 3.2 * e + (c // 3) * 16 * e, 12.8)
                self.item(saida, gx + grade + 4, y + grade / 2 - 9, 18)

    def forja(self, tipo):
        """As três camadas da forja, como nas páginas do Ice and Fire."""
        def bloco(n):
            return 'iceandfire:dragon_bone_block' if n == 'O' else 'dragonforge_%s_%s' % (tipo, {'T': 'brick', 'N': 'core_disabled', 'E': 'input'}[n])
        lugares = ((16, 0), (24, 4), (32, 8), (8, 4), (16, 8), (24, 12), (0, 8), (8, 12), (16, 16))
        for camada in ('OTOTTTOTO', 'TTTTNTTET', 'OTOTTTOTO'):
            x, y = self.reserva(44)
            for (bx, by), n in zip(lugares, camada):
                id = bloco(n)
                id = id if ':' in id else 'poisondragons:' + id
                self.itens.add(id)
                self.cmd('<block><%s 0 %d %d 0.65>' % (id, round((x + 55) / 1.3 + bx), round(y / 1.3 + by)))

    def grava(self, n):
        out = []
        for i in range(n):
            if i >= len(self.paginas):
                out.append('\n')
                continue
            esq, dir = self.paginas[i]
            linhas = esq + ([''] * (COLUNAS[0][2] - len(esq)) + dir if dir else [])
            out.append('\n'.join(self.desenhos[i] + linhas) + '\n')
        return out


def duas(nome):
    """O nome de um item em até duas linhas de meia folha."""
    linhas, atual = [], ''
    for p in nome.split():
        junto = (atual + ' ' + p).strip()
        if largura(junto) > 86 and atual:
            linhas.append(atual)
            atual = p
        else:
            atual = junto
    return linhas + [atual]


def ingrediente(i):
    if isinstance(i, list):
        i = i[0]
    return i['item'] if 'item' in i else TAGS[i['tag']]


def ler_receita(nome):
    with open(os.path.join(RECEITAS, nome + '.json'), encoding='utf-8') as f:
        d = json.load(f)
    grade = [None] * 9
    if 'pattern' in d:
        p = d['pattern']
        dx = 1 if len(p[0]) == 1 else 0
        for y, linha in enumerate(p):
            for x, c in enumerate(linha):
                if c != ' ':
                    grade[y * 3 + x + dx] = ingrediente(d['key'][c])
    else:
        ings = [ingrediente(i) for i in d['ingredients']]
        ordem = {1: [4], 2: [3, 4], 3: [3, 4, 5], 4: [0, 1, 3, 4], 5: [0, 1, 2, 3, 4]}[len(ings)]
        for c, ing in zip(ordem, ings):
            grade[c] = ing
    return d['result']['item'], grade


def existe(id):
    ns, nome = id.split(':')
    if ns == 'poisondragons':
        return os.path.isfile(os.path.join(RES, 'assets/poisondragons/models/item', nome + '.json'))
    if ns == 'iceandfire':
        with zipfile.ZipFile(glob.glob(os.path.join(RAIZ, 'libs/iceandfire-*.jar'))[0]) as z:
            return 'assets/iceandfire/models/item/%s.json' % nome in z.namelist()
    return True


def main():
    import bestiario_textos
    for velho in glob.glob(os.path.join(SAIDA, '*', 'venom_*.txt')):
        os.remove(velho)
    itens, constantes, titulos = set(), [], {}
    total = 0
    for cap, titulo, conteudo in bestiario_textos.CAPITULOS:
        largo = [t for t in titulo if largura(t) > 88]
        assert not largo, 'título largo demais para a folha: %s' % largo
        livros = []
        for i, idioma in enumerate(IDIOMAS):
            with open(os.path.join(RES, 'assets/poisondragons/lang', idioma + '.json'), encoding='utf-8') as f:
                lang = json.load(f)
            nomes = {k.split('.')[2]: v for k, v in lang.items() if k.count('.') == 2 and k.startswith(('item.', 'block.'))}
            livro = Livro(nomes, itens)
            for bloco in conteudo:
                bloco[0](livro, i)
            while livro.paginas[-1] == [[], []]:
                livro.paginas.pop()
                livro.desenhos.pop()
            livros.append(livro)
        n = max(len(l.paginas) for l in livros)
        if len({len(l.paginas) for l in livros}) > 1:
            print('aviso: %s tem %s páginas (en, pt); a mais curta ganha uma folha em branco' % (cap, [len(l.paginas) for l in livros]))
        for idioma, livro in zip(IDIOMAS, livros):
            pasta = os.path.join(SAIDA, idioma + '_0')
            os.makedirs(pasta, exist_ok=True)
            for k, corpo in enumerate(livro.grava(n)):
                with open(os.path.join(pasta, 'venom_%s_%d.txt' % (cap.lower(), k)), 'w', encoding='utf-8', newline='\n') as f:
                    f.write(corpo)
        constantes.append('%s(%d)' % (cap, n))
        titulos['bestiary.venom_' + cap.lower()] = list(titulo)
        total += n
    faltam = sorted(i for i in itens if not existe(i))
    if faltam:
        raise SystemExit('itens que não existem: %s' % faltam)
    with open(ENUM, encoding='utf-8') as f:
        s = f.read()
    s = re.sub(r'(public enum PDBestiary \{\n)(.*?;)', lambda m: m.group(1) + '    ' + ',\n    '.join(constantes) + ';', s, count=1, flags=re.S)
    with open(ENUM, 'w', encoding='utf-8', newline='\n') as f:
        f.write(s)
    with open(os.path.join(RAIZ, 'tools/lang/bestiario.json'), 'w', encoding='utf-8', newline='\n') as f:
        json.dump(dict(titulos, **{'commands.poisondragons.bestiary': ['The bestiary now has all %s chapters.', 'O bestiário agora tem os %s capítulos.']}),
                  f, ensure_ascii=False, indent=2)
        f.write('\n')
    print('bestiário: %d capítulos, %d páginas duplas por idioma, %d itens desenhados' % (len(constantes), total, len(itens)))


if __name__ == '__main__':
    main()
