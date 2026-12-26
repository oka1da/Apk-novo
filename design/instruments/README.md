# Instrumentos do reader

13 SVGs originais monocromáticos inspirados na referência visual do seletor.
ViewBox de 32 × 32, cor `currentColor` e recortes transparentes (`evenodd`),
compatíveis com fundo claro, escuro e o destaque laranja da seleção.

Os instrumentos de cordas têm proporções próprias de corpo, braço e tarraxas.
Traços arredondados e detalhes simplificados preservam a leitura em 24 dp no
menu e 18 dp no botão do reader.

Os SVGs são a fonte dos vetores nativos do Compose; não há rasterização nem
carregamento de SVG em tempo de execução. Após editar um SVG, execute:

```sh
python scripts/generate_instrument_icons.py
python scripts/generate_instrument_icons.py --check
```

O gerador usa apenas a biblioteca padrão do Python. Ele aceita caminhos sólidos
com preenchimento par/ímpar, traços arredondados e rotação em torno do centro.
