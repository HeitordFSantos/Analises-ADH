/** Uma linha de analysis/adh_analysis.csv. */
public class IndicatorRow {
    public final String categoria;
    public final String indicador;
    public final String unidade;
    public final String y1991;
    public final String y2000;
    public final String y2010;
    public final String variacaoPct;

    public IndicatorRow(String categoria, String indicador, String unidade,
                         String y1991, String y2000, String y2010, String variacaoPct) {
        this.categoria = categoria;
        this.indicador = indicador;
        this.unidade = unidade;
        this.y1991 = y1991;
        this.y2000 = y2000;
        this.y2010 = y2010;
        this.variacaoPct = variacaoPct;
    }
}
