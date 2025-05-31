package it.polito.extgol;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import jakarta.persistence.AttributeOverride;
import jakarta.persistence.AttributeOverrides;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Transient;

/**
 * Entity representing a cell in the Extended Game of Life.
 *
 * Serves as the base class for all cell types, embedding its board coordinates,
 * alive/dead state, energy budget (lifePoints), and interaction mood.
 * Each Cell is linked to a Board, Game, Tile, and a history of Generations.
 * Implements Evolvable to apply Conway’s rules plus energy checks each
 * generation,
 * and Interactable to model cell–cell energy exchanges.
 */
@Entity
public class Cell implements Evolvable, Interactable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    
    /**
     * In-memory coordinates, persisted as two columns cell_x and cell_y.
     */
    @Embedded
    @AttributeOverrides({
            @AttributeOverride(name = "x", column = @Column(name = "cell_x", nullable = false)),
            @AttributeOverride(name = "y", column = @Column(name = "cell_y", nullable = false))
    })
    private Coord cellCoord;

    /** Persisted alive/dead state */
    @Column(name = "is_alive", nullable = false)
    protected Boolean isAlive = false;

    /** Persisted lifepoints (default 0) */
    @Column(name = "lifepoints", nullable = false)
    protected Integer lifepoints = 0;

    /** Persisted cell type (default BASIC) */
    @Enumerated(EnumType.STRING)
    @Column(name = "cell_type", nullable = false)
    protected CellType cellType = CellType.BASIC;

    /** Persisted cell mood (default NAIVE) */
    @Enumerated(EnumType.STRING)
    @Column(name = "cell_mood", nullable = false)
    protected CellMood cellMood = CellMood.NAIVE;

    /** Reference to the parent board (read-only). */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "board_id", nullable = false, updatable = false)
    protected Board board;

    /** Reference to the owning game (read-only). */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "game_id", nullable = false, updatable = false)
    protected Game game;

    /** Transient list tracking generations this cell belongs to. */
    @Transient
    protected List<Generation> generations = new ArrayList<>();

    /** Back-reference: Tile owns the foreign key mapping. */
    @OneToOne(mappedBy = "cell", fetch = FetchType.LAZY)
    protected Tile tile;
    @Enumerated(EnumType.STRING)
    @Column(name = "cell_type", nullable = false)
    private CellType type = CellType.BASIC;

    @Enumerated(EnumType.STRING)
    @Column(name = "cell_mood", nullable = false)
    private CellMood mood = CellMood.NAIVE;
    // 1
    @Transient
    protected boolean willBeVampire = false;

    @Transient
    protected boolean bite = false;
    //1

    @Column
    protected boolean willBeVampire = false;

    @Column
    protected boolean inBloodMoon = false;

    /** Default constructor for JPA compliance. */
    public Cell() {
    }

    /**
     * Constructs a new Cell at given coordinates, defaulting to dead.
     * 
     * @param coord the cell's coordinates
     */
    public Cell(Coord tileCoord) {
        this.cellCoord = tileCoord;
        this.isAlive = false;
    }

    /**
     * Constructs a new Cell with its tile, board, and game context.
     * 
     * @param coord the cell's coordinates
     * @param tile  the owning Tile
     * @param board the Board context
     * @param game  the owning Game
     */
    public Cell(Coord tileCoord, Tile t, Board b, Game g) {
        this.cellCoord = tileCoord;
        this.isAlive = false;
        this.tile = t;
        this.board = b;
        this.game = g;
    }

    /**
     * Applies the classic Conway’s Game of Life rules to calculate the cell’s next
     * alive/dead state.
     *
     * Rules:
     * - Underpopulation: A live cell with fewer than 2 neighbors dies.
     * - Overpopulation: A live cell with more than 3 neighbors dies.
     * - Respawn: A dead cell with exactly 3 neighbors becomes alive.
     * - Survival: A live cell with 2 or 3 neighbors stays alive.
     *
     * @param aliveNeighbors the count of alive neighboring cells
     * @return true if the cell will live, false otherwise
     */
    @Override
    public Boolean evolve(int aliveNeighbors) {
        // Change Mood 
        if (willBeVampire) {
            this.setMood(CellMood.VAMPIRE);
            willBeVampire = false;
        }
        // Tile effect 
        int modifier = tile.getLifePointModifier();
        this.lifepoints += modifier;

        // Start by assuming the cell retains its current state
        Boolean willLive = this.isAlive;

        // Overpopulation: more than 3 neighbors kills a live cell
        if (aliveNeighbors > 3) {
            willLive = false;
        }
        // Underpopulation: fewer than 2 neighbors kills a live cell
        else if (aliveNeighbors < 2) {
            willLive = false;
        }
        // Respawn: exactly 3 neighbors brings a dead cell to life
        else if (!this.isAlive && aliveNeighbors == 3) {
            willLive = true;
        }
        // Otherwise (2 or 3 neighbors on a live cell) nothing changes and willLive
        // remains true

        // Update lifepoints conditions

        // Only live cells
        if (this.isAlive()){ 
            // life situation
            if (willLive){
                this.lifepoints+=1;
            // death situation
            } else {
                this.lifepoints-=1;
            }
            // rebirth situation
        } else if (willLive){
            this.lifepoints=0;
        } 
        // new life condition
         if (this.lifepoints < 0) {
            willLive = false;
        }
        return willLive;
    }
    
    // Determina lo stato finale: sopravvive per Conway E ha energia sufficiente
    boolean willBeAlive;
    if (willSurviveByConway) {
        // Se Conway dice che dovrebbe vivere, controlla anche l'energia
        willBeAlive = (this.getLifePoints() >= 0);
    } else {
        // Se Conway dice che dovrebbe morire, muore indipendentemente dall'energia
        willBeAlive = false;
    }
    
    // Non aggiornare lo stato qui - viene fatto dal simulatore
    return willBeAlive;
}

/**
 * Determina se la cella sopravvive secondo le regole classiche di Conway
 */
private boolean determineConwaySurvival(int aliveNeighbors) {
    if (this.isAlive()) {
        // Cella viva: sopravvive con 2 o 3 vicini vivi
        return aliveNeighbors == 2 || aliveNeighbors == 3;
    } else {
        // Cella morta: rinasce con esattamente 3 vicini vivi
        return aliveNeighbors == 3;
    }
}

/**
 * Aggiorna i lifePoints secondo le regole specificate
 */
private void updateLifePoints(boolean willSurviveByConway) {
    if (this.isAlive()) {
        // Cella attualmente viva
        if (willSurviveByConway) {
            // Sopravvive: incrementa lifePoints di 1
            this.lifepoints += 1;
        } else {
            // Muore secondo Conway: decrementa lifePoints di 1
            this.lifepoints -= 1;
        }
    } else {
        // Cella attualmente morta
        if (willSurviveByConway) {
            // Rinasce: resetta lifePoints a 0
            this.lifepoints = 0;
        }
        // Se rimane morta, non aggiorna i lifePoints
    }
}
    /**
     * Retrieves all tiles adjacent to this cell's tile.
     *
     * This method returns a copy of the underlying neighbor list to ensure
     * external code cannot modify the board topology.
     *
     * @return an immutable List of neighboring Tile instances
     */
    public List<Tile> getNeighbors() {
        return List.copyOf(tile.getNeighbors());
    }

    public boolean getInBloodMoon(){
        return this.inBloodMoon;
    }

    public void setInBloodMoon(boolean flag){
        this.inBloodMoon=flag;
    }
    /**
     * Counts the number of live cells adjacent to this cell’s tile.
     *
     * Iterates over all neighboring tiles and increments the count for each
     * tile that hosts an alive Cell.
     *
     * @return the total number of alive neighboring cells
     */
    public int countAliveNeighbors() {
        int count = 0;
        for (Tile t : tile.getNeighbors()) {
            if (t.getCell() != null && t.getCell().isAlive())
                count++;
        }
        return count;
    }

    /**
     * Registers this cell in the specified generation’s back-reference list.
     *
     * Used internally by the ORM to maintain the relationship between
     * cells and the generations they belong to. Adds the given generation
     * to the cell’s internal history.
     *
     * @param gen the Generation instance to associate with this cell
     */
    void addGeneration(Generation gen) {
        generations.add(gen);
    }

    /**
     * Provides an unmodifiable history of all generations in which this cell has
     * appeared.
     *
     * Returns a copy of the internal list to prevent external modification
     * of the cell’s generation history.
     *
     * @return an immutable List of Generation instances tracking this cell’s
     *         lineage
     */
    public List<Generation> getGenerations() {
        return List.copyOf(generations);
    }

    /**
     * Returns the X coordinate of this cell on the board.
     *
     * @return the cell’s X position
     */
    public int getX() {
        return this.cellCoord.getX();
    }

    /**
     * Returns the Y coordinate of this cell on the board.
     *
     * @return the cell’s Y position
     */
    public int getY() {
        return this.cellCoord.getY();
    }

    /**
     * Retrieves the full coordinate object for this cell.
     *
     * @return a Coord instance representing this cell’s position
     */
    public Coord getCoordinates() {
        return this.cellCoord;
    }

    /**
     * Checks whether this cell is currently alive.
     *
     * @return true if the cell is alive; false if it is dead
     */
    public boolean isAlive() {
        return isAlive;
    }

    /**
     * Updates the alive/dead state of this cell.
     *
     * @param isAlive true to mark the cell as alive; false to mark it as dead
     */
    public void setAlive(boolean isAlive) {
        this.isAlive = isAlive;
    }

    /**
     * Returns a string representation of this cell’s position in the format "x,y".
     *
     * Overrides Object.toString() to provide a concise coordinate-based
     * representation.
     * 
     * @return a comma-separated string of the cell’s X and Y coordinates
     */
    @Override
    public String toString() {
        return getX() + "," + getY();
    }

    // EXTENDED BEHAVIORS

    /**
     * Retrieves the current energy level of this cell.
     *
     * @return the number of life points the cell currently has
     */
    
    public int getLifePoints() {
        return this.lifepoints;
    }

// Update the updateLifePoints method:
    /**
     * Updates the energy level of this cell.
     *
     * @param lifePoints the new number of life points to assign to the cell
     */
    public void setLifePoints(int lifePoints) {
        this.lifepoints=lifePoints;
    }

    /**
     * Implements the interact() method of Interactable to
     * define the interaction between this cell and another cell.
     * Implementations will adjust life points, mood, or other state based on the
     * interaction rules.
     *
     * @param cell the Cell object to interact with
     */
    @Override
    public void interact(Cell otherCell) {
        // Works if both cells are alive
        if (!(this.isAlive() && otherCell.isAlive()))
            return;
        CellMood thisMood = this.getMood();
        CellMood otherMood = otherCell.getMood();
        // caso 1 : HEALER_NAIVE
        if (thisMood==CellMood.HEALER && otherMood==CellMood.NAIVE){
            otherCell.setLifePoints(otherCell.getLifePoints() + 1); // cure
        } 
        // caso 2 : HEALER_HEALER -> NO-EFFECT
        else if (thisMood==CellMood.HEALER && otherMood==CellMood.HEALER){}
        // caso 3 : HEALER_VAMPIRE
        else if (thisMood==CellMood.HEALER && otherMood==CellMood.VAMPIRE){
            if (this.getLifePoints()>=0){ // abilitate bite
                otherCell.setLifePoints(otherCell.getLifePoints() + 1); 
                this.setLifePoints(this.getLifePoints() - 1);
                if (inBloodMoon){
                    this.willBeVampire=true;
                }
            }
        // caso 4 : VAMPIRE_NAIVE
        }else if (thisMood==CellMood.VAMPIRE && otherMood==CellMood.NAIVE){
            if (otherCell.getLifePoints()>=0){ // abilitate bite
                this.setLifePoints(this.getLifePoints() + 1);
                otherCell.setLifePoints(otherCell.getLifePoints() - 1);
                otherCell.willBeVampire=true;
            }
        // caso 5 : VAMPIRE_HEALER (3)
        } else if (thisMood==CellMood.VAMPIRE && otherMood==CellMood.HEALER){
            if (otherCell.getLifePoints()>=0){ // abilitate bite
                this.setLifePoints(this.getLifePoints() + 1);
                otherCell.setLifePoints(otherCell.getLifePoints() - 1);
                if (inBloodMoon){
                    otherCell.willBeVampire=true;
                }
            }
        // caso 6 : VAMPIRE_VAMPIRE -> NO-EFFECT
        } else if (thisMood==CellMood.VAMPIRE && otherMood==CellMood.VAMPIRE){}
        // caso 7 : NAIVE_NAIVE -> NO-EFFECT
        else if (thisMood==CellMood.NAIVE && otherMood==CellMood.NAIVE){}
        // caso 8 : NAIVE_HEALER (1)
        else if (thisMood==CellMood.NAIVE && otherMood==CellMood.HEALER){
            this.setLifePoints(this.getLifePoints() + 1); //cure 
        // caso 9 : NAIVE_VAMPIRE (4)
        } else if (thisMood==CellMood.NAIVE && otherMood==CellMood.VAMPIRE){
            if (this.getLifePoints()>=0){ // abilitate bite
                otherCell.setLifePoints(otherCell.getLifePoints() + 1);
                this.setLifePoints(this.getLifePoints() - 1);
                this.willBeVampire=true;
            }
        }
    }


    /**
     * Assigns a specific cell type to this cell, influencing its behavior.
     *
     * @param t the CellType to set (e.g., BASIC, HIGHLANDER, LONER, SOCIAL)
     */
    //private CellType type;
    public void setType(CellType t) {
        this.cellType=t;
    }

    // added later
    public CellType getType(){
        return this.cellType;
    }

    /**
     * Sets the current mood of this cell, impacting how it interacts with others.
     *
     * @param mood the CellMood to assign (NAIVE, HEALER, or VAMPIRE)
     */
    public void setMood(CellMood mood) {
        this.cellMood=mood;
    }

    /**
     * Retrieves the current mood of this cell.
     *
     * @return the CellMood representing the cell’s interaction style
     */
    public CellMood getMood() {
        return this.cellMood;
    }
    public Tile getTile(){
        return tile;
    }
    public void setTile(Tile tile){
        this.tile=tile;
    }
    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        Cell cell = (Cell) obj;
        return Objects.equals(cellCoord, cell.cellCoord) && 
               Objects.equals(board, cell.board);
    }

    @Override
    public int hashCode() {
        return Objects.hash(cellCoord, board);
    }
    
}
