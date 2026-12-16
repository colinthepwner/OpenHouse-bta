package openhouse.mod.beta.ml;

public class DimensionNether extends DimensionBase {
    public DimensionNether() { super(-1, openhouse.mod.beta.game.WorldProviderHell.class, openhouse.mod.beta.game.Teleporter.class); name = "Nether"; }
    @Override public Loc getDistanceScale(Loc l, boolean leaving) { double d = leaving ? 8 : 0.125; return l.multiply(d, 1, d); }
}
