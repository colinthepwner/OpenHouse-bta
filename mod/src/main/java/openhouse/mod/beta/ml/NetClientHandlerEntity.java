package openhouse.mod.beta.ml;

public class NetClientHandlerEntity {
    public Class<?> entityClass;
    public boolean entityHasOwner;
    public NetClientHandlerEntity(Class<?> c, boolean owner) { entityClass = c; entityHasOwner = owner; }
}
