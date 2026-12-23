"""Junta os fragmentos de tradução e gera en_us.json e pt_br.json.

Cada área do mod escreve suas chaves em tools/lang/<area>.json no formato
    {"chave.de.traducao": ["English text", "Texto em português"], ...}

    python tools/lang.py          # gera os arquivos e confere o código
    python tools/lang.py --check  # só confere (sai com erro se faltar chave)

A conferência procura chaves literais usadas no Java (Component.translatable("..."), "item.poisondragons...",
etc.) e nomes de registro (itens, blocos, entidades, efeitos) que estejam sem texto.
"""
import glob
import json
import os
import re
import sys

ROOT = os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'))
FRAG_DIR = os.path.join(ROOT, 'tools', 'lang')
OUT_DIR = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'poisondragons', 'lang')
JAVA_DIR = os.path.join(ROOT, 'src', 'main', 'java')


def load_fragments():
    entries = {}
    origin = {}
    for path in sorted(glob.glob(os.path.join(FRAG_DIR, '*.json'))):
        with open(path, encoding='utf-8') as f:
            data = json.load(f)
        name = os.path.basename(path)
        for key, value in data.items():
            if not (isinstance(value, list) and len(value) == 2):
                raise SystemExit('%s: valor de %r deve ser ["en", "pt"]' % (name, key))
            if key in entries and entries[key] != value:
                print('aviso: %s redefine %s (antes em %s)' % (name, key, origin[key]))
            entries[key] = value
            origin[key] = name
    import acos  # noqa: E402
    import ligas  # noqa: E402
    for key, value in list(acos.textos().items()) + list(ligas.textos().items()):
        entries.setdefault(key, value)
    return entries


def used_keys():
    """Chaves literais no código Java que parecem chaves de tradução do mod."""
    keys = set()
    pattern = re.compile(r'translatable\(\s*"([^"]+)"')
    for path in glob.glob(os.path.join(JAVA_DIR, '**', '*.java'), recursive=True):
        with open(path, encoding='utf-8') as f:
            src = f.read()
        for k in pattern.findall(src):
            if 'poisondragons' in k:
                keys.add(k)
    return keys


def registry_keys():
    """item.poisondragons.X / block.poisondragons.X / entity.poisondragons.X / effect.poisondragons.X a partir do código."""
    keys = set()
    reg = re.compile(r'register\(\s*"([a-z0-9_]+)"')
    loops = {
        'dragonscales_': 'item', 'dragonegg_': 'item', 'dragonscale_': 'block',
    }
    import extras  # noqa: E402  (tools/extras/*.json)
    variants = ['jade', 'peridot', 'chartreuse', 'sulfur', 'sculk', 'warden', 'echo', 'deepslate'] + extras.variantes()
    for path in glob.glob(os.path.join(JAVA_DIR, 'com', 'glitchcat', 'poisondragons', 'registry', '*.java')):
        name = os.path.basename(path)
        with open(path, encoding='utf-8') as f:
            src = f.read()
        kind = {'PDItems.java': 'item', 'PDBlocks.java': 'block', 'PDEntities.java': 'entity',
                'PDEffects.java': 'effect'}.get(name)
        if not kind:
            continue
        for n in reg.findall(src):
            keys.add('%s.poisondragons.%s' % (kind, n))
        if kind == 'item':
            for v in variants:
                keys.add('item.poisondragons.dragonscales_' + v)
                keys.add('item.poisondragons.dragonegg_' + v)
                for piece in ('helmet', 'chestplate', 'leggings', 'boots'):
                    keys.add('item.poisondragons.armor_%s_%s' % (v, piece))
            import acos  # noqa: E402
            keys.update('item.poisondragons.' + n for n in acos.itens())
            keys.update('block.poisondragons.' + n for n in acos.blocos())
        if kind == 'block':
            for v in variants:
                keys.add('block.poisondragons.dragonscale_' + v)
    return keys


def main():
    entries = load_fragments()
    # chaves montadas por concatenação no código ("poisondragons.variant." + id) não contam
    missing = sorted(k for k in (used_keys() | registry_keys()) if k not in entries and not k.endswith(('_', '.')))
    if '--check' not in sys.argv:
        os.makedirs(OUT_DIR, exist_ok=True)
        for idx, lang in ((0, 'en_us'), (1, 'pt_br')):
            data = {k: v[idx] for k, v in sorted(entries.items())}
            with open(os.path.join(OUT_DIR, lang + '.json'), 'w', encoding='utf-8', newline='\n') as f:
                json.dump(data, f, ensure_ascii=False, indent=2)
                f.write('\n')
        print('%d chaves -> en_us.json e pt_br.json' % len(entries))
    if missing:
        print('FALTANDO texto para %d chaves:' % len(missing))
        for k in missing:
            print('  ' + k)
        if '--check' in sys.argv:
            sys.exit(1)


if __name__ == '__main__':
    main()
