package pl.sepaok.luckvisuals.world;

/** Dodatkowa informacja w stanie renderowania leżącego przedmiotu. */
public interface GroundItem {
    boolean luck$onGround();
    void luck$setOnGround(boolean value);
}
