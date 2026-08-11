#!/usr/bin/env python3
"""Analisa mundo_onu_adh_brasil.csv.gz e gera analysis/adh_analysis.csv
para ser lido pela interface Java (java/AdhViewer.java)."""

from pathlib import Path
import pandas as pd

BASE = Path(__file__).resolve().parent
DATA_FILE = BASE.parent / "mundo_onu_adh_brasil.csv.gz"
OUTPUT_FILE = BASE / "adh_analysis.csv"
YEARS = [1991, 2000, 2010]

# (categoria, coluna no csv, rotulo, unidade, casas decimais)
INDICATORS = [
    ("IDHM", "idhm", "IDHM geral", "indice 0-1", 3),
    ("IDHM", "idhm_e", "IDHM - Educacao", "indice 0-1", 3),
    ("IDHM", "idhm_l", "IDHM - Longevidade", "indice 0-1", 3),
    ("IDHM", "idhm_r", "IDHM - Renda", "indice 0-1", 3),
    ("IDHM", "expectativa_vida", "Expectativa de vida", "anos", 1),
    ("IDHM", "expectativa_anos_estudo", "Expectativa de anos de estudo", "anos", 1),
    ("Demografia", "populacao", "Populacao total", "habitantes", 0),
    ("Demografia", "populacao_urbana", "Populacao urbana", "habitantes", 0),
    ("Demografia", "populacao_rural", "Populacao rural", "habitantes", 0),
    ("Demografia", "populacao_65_mais", "Populacao 65+", "habitantes", 0),
    ("Educacao", "taxa_analfabetismo_15_mais", "Analfabetismo 15+", "%", 1),
    ("Educacao", "taxa_criancas_fora_escola_6_14", "Fora da escola 6-14", "%", 1),
    ("Educacao", "taxa_freq_liquida_fundamental", "Freq. liquida fundamental", "%", 1),
    ("Educacao", "taxa_freq_liquida_medio", "Freq. liquida medio", "%", 1),
    ("Educacao", "taxa_freq_liquida_superior", "Freq. liquida superior", "%", 1),
    ("Renda e desigualdade", "renda_pc", "Renda per capita", "R$", 0),
    ("Renda e desigualdade", "indice_gini", "Indice de Gini", "indice 0-1", 3),
    ("Renda e desigualdade", "indice_theil", "Indice de Theil", "indice 0-1", 3),
    ("Renda e desigualdade", "prop_pobreza_extrema", "Pobreza extrema", "%", 1),
    ("Renda e desigualdade", "prop_pobreza", "Pobreza", "%", 1),
    ("Renda e desigualdade", "prop_vulner_pobreza", "Vulnerabilidade a pobreza", "%", 1),
    ("Trabalho", "taxa_atividade", "Taxa de atividade", "%", 1),
    ("Trabalho", "taxa_desocupacao", "Taxa de desocupacao", "%", 1),
    ("Trabalho", "taxa_ocupados_carteira", "Ocupados com carteira", "%", 1),
    ("Trabalho", "taxa_ocupados_sem_carteira", "Ocupados sem carteira", "%", 1),
    ("Saneamento", "taxa_agua_encanada", "Agua encanada", "%", 1),
    ("Saneamento", "taxa_energia_eletrica", "Energia eletrica", "%", 1),
    ("Saneamento", "taxa_coleta_lixo", "Coleta de lixo", "%", 1),
    ("Saneamento", "taxa_agua_esgoto_inadequados", "Agua/esgoto inadequados", "%", 1),
]


def fmt(value, decimals):
    if value is None or pd.isna(value):
        return ""
    return f"{value:.{decimals}f}"


def main():
    df = pd.read_csv(DATA_FILE).set_index("ano")

    rows = []
    for categoria, col, label, unidade, dec in INDICATORS:
        vals = {y: (df.at[y, col] if y in df.index and col in df.columns else None) for y in YEARS}

        v1991, v2010 = vals.get(1991), vals.get(2010)
        variacao = ""
        if v1991 is not None and v2010 is not None and not pd.isna(v1991) and not pd.isna(v2010) and v1991 != 0:
            variacao = fmt((v2010 / v1991 - 1) * 100, 1)

        rows.append({
            "categoria": categoria,
            "indicador": label,
            "unidade": unidade,
            "y1991": fmt(vals.get(1991), dec),
            "y2000": fmt(vals.get(2000), dec),
            "y2010": fmt(vals.get(2010), dec),
            "variacao_pct": variacao,
        })

    out = pd.DataFrame(rows)
    out.to_csv(OUTPUT_FILE, index=False)

    print(f"Analise concluida: {len(out)} indicadores em {out['categoria'].nunique()} categorias.")
    print(f"Arquivo gerado: {OUTPUT_FILE}")
    print()
    print("Resumo (variacao 1991 -> 2010):")
    for _, r in out.iterrows():
        if r["variacao_pct"]:
            print(f"  - {r['indicador']}: {r['y1991']} -> {r['y2010']} ({r['variacao_pct']}%)")


if __name__ == "__main__":
    main()
